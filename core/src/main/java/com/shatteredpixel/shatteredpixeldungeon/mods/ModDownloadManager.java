package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Manages free community mod downloads using platform-safe storage
 * ({@link ModStorageManager}) with HTTP redirect support, optional resume,
 * full-file SHA-256 verification, bundled offline asset fallback, and 1-click
 * package validation + install.
 */
public class ModDownloadManager {

    public static final String ASSET_URL_PREFIX = "asset://";

    private static final int BUFFER_SIZE = 8192;
    private static final int MAX_RETRIES = 3;
    private static final int MAX_REDIRECTS = 5;
    private static final int CONNECT_TIMEOUT_MS = 20000;
    private static final int READ_TIMEOUT_MS = 60000;
    private static final String USER_AGENT = "CustomPD2-ModClient/3.0";

    private static ModDownloadManager instance;

    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Map<String, ActiveDownload> activeDownloads = new ConcurrentHashMap<>();

    // === CALLBACK INTERFACES ===

    public interface DownloadProgressListener {
        void onProgress(long bytesDownloaded, long totalBytes, float percentComplete);
    }

    public interface DownloadCompleteListener {
        void onSuccess(File downloadedFile);
        void onFailure(DownloadError error);
    }

    /**
     * Combined callback for download-validate-install operations.
     */
    public interface DownloadCallback {
        void onProgress(long bytesDownloaded, long totalBytes, float percentComplete);
        void onSuccess(Mod installedMod, String actualSha256);
        void onError(String message);
    }

    public static class DownloadError {
        public enum Type {
            NETWORK_ERROR,
            INVALID_URL,
            FILE_NOT_FOUND,
            STORAGE_ERROR,
            HASH_MISMATCH,
            TIMEOUT,
            VALIDATION_ERROR,
            UNKNOWN
        }

        public final Type type;
        public final String message;
        public final Throwable cause;

        public DownloadError(Type type, String message) {
            this(type, message, null);
        }

        public DownloadError(Type type, String message, Throwable cause) {
            this.type = type;
            this.message = message;
            this.cause = cause;
        }

        @Override
        public String toString() {
            return String.format("DownloadError{%s: %s}", type, message);
        }
    }

    private static class ActiveDownload {
        final String downloadId;
        final String modId;
        final String downloadUrl;
        final String expectedHash;
        final String fallbackAssetPath;
        final int maxRetries;
        final DownloadProgressListener progressListener;
        final DownloadCompleteListener completeListener;
        volatile boolean cancelled = false;

        ActiveDownload(String downloadId, String modId, String downloadUrl, String expectedHash,
                       String fallbackAssetPath, int maxRetries,
                       DownloadProgressListener progressListener, DownloadCompleteListener completeListener) {
            this.downloadId = downloadId;
            this.modId = modId;
            this.downloadUrl = downloadUrl;
            this.expectedHash = expectedHash;
            this.fallbackAssetPath = fallbackAssetPath;
            this.maxRetries = Math.max(1, maxRetries);
            this.progressListener = progressListener;
            this.completeListener = completeListener;
        }
    }

    // === SINGLETON ===

    public static synchronized ModDownloadManager getInstance() {
        if (instance == null) {
            instance = new ModDownloadManager();
        }
        return instance;
    }

    private ModDownloadManager() {
    }

    // === PUBLIC API ===

    /**
     * Start downloading a mod archive into {@link ModStorageManager#getDownloadsDir()}.
     *
     * @param modId        Safe identifier used for temp/destination filenames
     * @param downloadUrl  Direct HTTP(S) URL (redirects supported) or {@code asset://} path
     * @param expectedHash Optional expected SHA-256 hex hash (null/empty skips comparison)
     * @param progress     Optional progress listener
     * @param complete     Required completion listener
     * @return download ID for cancellation
     */
    public String downloadMod(String modId, String downloadUrl, String expectedHash,
                              DownloadProgressListener progress, DownloadCompleteListener complete) {
        return downloadMod(modId, downloadUrl, expectedHash, null, progress, complete);
    }

    /**
     * Start downloading a mod archive with an optional bundled asset fallback path
     * (e.g. {@code "mods/EndlessMode-1.0.0.zip"}) used if the remote URL cannot be reached.
     */
    public String downloadMod(String modId, String downloadUrl, String expectedHash,
                              String fallbackAssetPath,
                              DownloadProgressListener progress, DownloadCompleteListener complete) {
        String safeId = sanitizeId(modId);
        String downloadId = UUID.randomUUID().toString();
        String cleanFallback = normalizeAssetPath(fallbackAssetPath);
        int retries = (cleanFallback != null && hasBundledAsset(cleanFallback)) ? 1 : MAX_RETRIES;

        ActiveDownload download = new ActiveDownload(
                downloadId, safeId, downloadUrl, expectedHash, cleanFallback, retries, progress, complete);
        activeDownloads.put(downloadId, download);

        executor.submit(() -> {
            try {
                if (downloadUrl != null && downloadUrl.trim().startsWith(ASSET_URL_PREFIX)) {
                    String assetPath = normalizeAssetPath(
                            downloadUrl.trim().substring(ASSET_URL_PREFIX.length()));
                    installFromBundledAsset(download, assetPath, null);
                } else {
                    performDownload(download);
                }
            } finally {
                activeDownloads.remove(downloadId);
            }
        });

        return downloadId;
    }

    /**
     * Downloads a mod `.zip` / `.c2mod` from any direct URL, verifies optional SHA-256,
     * validates the package with {@link ModPackageValidator}, and installs it via
     * {@link ModRegistry#installModFromFile(File)}.
     */
    public String downloadAndInstallFromUrl(String downloadUrl, String expectedSha256,
                                            DownloadCallback callback) {
        String tempId = "url_" + Math.abs(downloadUrl != null ? downloadUrl.hashCode() : 0)
                + "_" + System.currentTimeMillis();
        return downloadAndInstallFromUrl(tempId, downloadUrl, expectedSha256, null, callback);
    }

    /**
     * Downloads a mod archive using a specific mod ID hint, verifies optional SHA-256,
     * validates the package, and installs it into {@link ModRegistry}.
     */
    public String downloadAndInstallFromUrl(String modId, String downloadUrl, String expectedSha256,
                                            DownloadCallback callback) {
        return downloadAndInstallFromUrl(modId, downloadUrl, expectedSha256, null, callback);
    }

    /**
     * Downloads a mod archive from HTTPS/HTTP or {@code asset://}, falling back to a bundled
     * asset copy if offline or unavailable remotely (verified against {@code expectedSha256}
     * when provided), then validates and installs it into {@link ModRegistry}.
     */
    public String downloadAndInstallFromUrl(String modId, String downloadUrl, String expectedSha256,
                                            String fallbackAssetPath, DownloadCallback callback) {
        if (downloadUrl == null || downloadUrl.trim().isEmpty()) {
            if (callback != null) callback.onError("Please enter a valid download URL.");
            return null;
        }
        String trimmedUrl = downloadUrl.trim();
        if (!trimmedUrl.startsWith("https://")
                && !trimmedUrl.startsWith("http://")
                && !trimmedUrl.startsWith(ASSET_URL_PREFIX)) {
            if (callback != null) {
                callback.onError("URL must start with https://, http://, or asset://");
            }
            return null;
        }

        return downloadMod(
                modId,
                trimmedUrl,
                expectedSha256,
                fallbackAssetPath,
                (bytes, total, pct) -> {
                    if (callback != null) callback.onProgress(bytes, total, pct);
                },
                new DownloadCompleteListener() {
                    @Override
                    public void onSuccess(File downloadedFile) {
                        try {
                            String actualHash = calculateFileHash(downloadedFile);
                            ModPackageValidator validator = new ModPackageValidator();
                            validator.validateAndLoadMetadata(downloadedFile.getAbsolutePath());

                            Mod installed = ModRegistry.getInstance().installModFromFile(downloadedFile);
                            if (callback != null) {
                                callback.onSuccess(installed, actualHash);
                            }
                        } catch (Exception e) {
                            // Clean up invalid downloaded package
                            try {
                                if (downloadedFile != null && downloadedFile.exists()) {
                                    downloadedFile.delete();
                                }
                            } catch (Exception ignored) {
                            }
                            if (callback != null) {
                                String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                                callback.onError("Mod validation/install failed: " + msg);
                            }
                        }
                    }

                    @Override
                    public void onFailure(DownloadError error) {
                        if (callback != null) {
                            callback.onError(error.message);
                        }
                    }
                }
        );
    }

    /**
     * Returns true if a bundled mod archive exists at the given asset path.
     */
    public static boolean hasBundledAsset(String assetPath) {
        String clean = normalizeAssetPath(assetPath);
        if (clean == null) return false;
        try {
            if (Gdx.files != null) {
                FileHandle fh = Gdx.files.internal(clean);
                if (fh != null && fh.exists()) return true;
            }
        } catch (Throwable ignored) {
        }
        File direct = new File("core/src/main/assets/" + clean);
        if (direct.exists() && direct.isFile()) return true;
        File parent = new File("../core/src/main/assets/" + clean);
        if (parent.exists() && parent.isFile()) return true;
        try {
            return ModDownloadManager.class.getClassLoader().getResource(clean) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static InputStream openBundledAsset(String cleanPath) throws IOException {
        try {
            if (Gdx.files != null) {
                FileHandle fh = Gdx.files.internal(cleanPath);
                if (fh != null && fh.exists()) {
                    return fh.read();
                }
            }
        } catch (Throwable ignored) {
        }
        File direct = new File("core/src/main/assets/" + cleanPath);
        if (direct.exists() && direct.isFile()) {
            return new FileInputStream(direct);
        }
        File parent = new File("../core/src/main/assets/" + cleanPath);
        if (parent.exists() && parent.isFile()) {
            return new FileInputStream(parent);
        }
        InputStream resource = ModDownloadManager.class.getClassLoader().getResourceAsStream(cleanPath);
        if (resource != null) {
            return resource;
        }
        throw new IOException("Bundled mod asset not found: " + cleanPath);
    }

    private static String normalizeAssetPath(String raw) {
        if (raw == null) return null;
        String clean = raw.trim().replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        if (clean.isEmpty() || clean.contains("..")) {
            return null;
        }
        return clean;
    }

    public void cancelDownload(String downloadId) {
        if (downloadId == null) return;
        ActiveDownload download = activeDownloads.get(downloadId);
        if (download != null) {
            download.cancelled = true;
        }
    }

    public boolean isDownloading(String modId) {
        if (modId == null) return false;
        String safe = sanitizeId(modId);
        for (ActiveDownload d : activeDownloads.values()) {
            if (safe.equals(d.modId)) return true;
        }
        return false;
    }

    public int getActiveDownloadCount() {
        return activeDownloads.size();
    }

    // === INTERNAL DOWNLOAD LOGIC ===

    private void installFromBundledAsset(ActiveDownload download, String assetPath, DownloadError remoteError) {
        if (assetPath == null || !hasBundledAsset(assetPath)) {
            DownloadError err = remoteError != null ? remoteError
                    : new DownloadError(DownloadError.Type.FILE_NOT_FOUND,
                    "Bundled mod package not found: " + assetPath);
            download.completeListener.onFailure(err);
            return;
        }

        ModStorageManager storage = ModStorageManager.getInstance();
        File finalFile = getFinalDownloadFile(storage, download.modId, assetPath);
        ensureParentDir(finalFile);

        try {
            long totalCopied = 0L;
            try (InputStream in = openBundledAsset(assetPath);
                 OutputStream out = new FileOutputStream(finalFile)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = in.read(buffer)) != -1 && !download.cancelled) {
                    out.write(buffer, 0, read);
                    totalCopied += read;
                }
            }

            if (download.cancelled) {
                deleteQuietly(finalFile);
                download.completeListener.onFailure(new DownloadError(
                        DownloadError.Type.UNKNOWN, "Download cancelled."));
                return;
            }

            if (download.expectedHash != null && !download.expectedHash.trim().isEmpty()) {
                String expected = download.expectedHash.trim();
                String actualHash = calculateFileHash(finalFile);
                if (!actualHash.equalsIgnoreCase(expected)) {
                    deleteQuietly(finalFile);
                    String reason = remoteError != null
                            ? remoteError.message + " (bundled copy hash mismatch: expected " + expected + ", got " + actualHash + ")"
                            : "SHA-256 mismatch on bundled package! Expected: " + expected + ", got: " + actualHash;
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.HASH_MISMATCH, reason));
                    return;
                }
            }

            if (download.progressListener != null && totalCopied > 0) {
                download.progressListener.onProgress(totalCopied, totalCopied, 100f);
            }
            download.completeListener.onSuccess(finalFile);
        } catch (Exception e) {
            deleteQuietly(finalFile);
            DownloadError err = remoteError != null ? remoteError
                    : new DownloadError(DownloadError.Type.STORAGE_ERROR,
                    "Failed to extract bundled mod package: " + e.getMessage(), e);
            download.completeListener.onFailure(err);
        }
    }

    private void failOrFallback(ActiveDownload download, DownloadError error) {
        if (!download.cancelled
                && download.fallbackAssetPath != null
                && hasBundledAsset(download.fallbackAssetPath)) {
            installFromBundledAsset(download, download.fallbackAssetPath, error);
            return;
        }
        download.completeListener.onFailure(error);
    }

    private void performDownload(ActiveDownload download) {
        ModStorageManager storage = ModStorageManager.getInstance();
        int retryCount = 0;

        while (retryCount < download.maxRetries && !download.cancelled) {
            HttpURLConnection connection = null;
            InputStream inputStream = null;
            RandomAccessFile outputFile = null;

            try {
                File partialFile = getPartialFile(storage, download.modId);
                ensureParentDir(partialFile);

                long resumeFromByte = partialFile.exists() ? partialFile.length() : 0L;
                connection = openConnectionFollowingRedirects(download.downloadUrl, resumeFromByte);

                int responseCode = connection.getResponseCode();

                if (responseCode == HttpURLConnection.HTTP_OK
                        || responseCode == HttpURLConnection.HTTP_PARTIAL) {

                    // If server ignored Range and sent 200 OK, overwrite from byte 0
                    boolean appending = (responseCode == HttpURLConnection.HTTP_PARTIAL && resumeFromByte > 0);
                    if (!appending) {
                        resumeFromByte = 0L;
                    }

                    long contentLength = connection.getContentLengthLong();
                    if (contentLength <= 0) {
                        String header = connection.getHeaderField("Content-Length");
                        if (header != null) {
                            try {
                                contentLength = Long.parseLong(header.trim());
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    }
                    long totalBytes = (contentLength > 0) ? (resumeFromByte + contentLength) : -1L;

                    inputStream = connection.getInputStream();
                    outputFile = new RandomAccessFile(partialFile, "rw");
                    if (appending) {
                        outputFile.seek(resumeFromByte);
                    } else {
                        outputFile.setLength(0L);
                    }

                    byte[] buffer = new byte[BUFFER_SIZE];
                    int bytesRead;
                    long totalDownloaded = resumeFromByte;

                    while ((bytesRead = inputStream.read(buffer)) != -1 && !download.cancelled) {
                        outputFile.write(buffer, 0, bytesRead);
                        totalDownloaded += bytesRead;

                        if (download.progressListener != null && totalBytes > 0) {
                            float pct = Math.min(100f, (totalDownloaded * 100.0f) / totalBytes);
                            download.progressListener.onProgress(totalDownloaded, totalBytes, pct);
                        }
                    }

                    outputFile.close();
                    outputFile = null;
                    inputStream.close();
                    inputStream = null;

                    if (download.cancelled) {
                        deleteQuietly(partialFile);
                        download.completeListener.onFailure(new DownloadError(
                                DownloadError.Type.UNKNOWN, "Download cancelled."));
                        return;
                    }

                    // Always verify SHA-256 over the COMPLETE file on disk (fixes resume hash bug!)
                    if (download.expectedHash != null && !download.expectedHash.trim().isEmpty()) {
                        String expected = download.expectedHash.trim();
                        String actualHash = calculateFileHash(partialFile);
                        if (!actualHash.equalsIgnoreCase(expected)) {
                            deleteQuietly(partialFile);
                            download.completeListener.onFailure(new DownloadError(
                                    DownloadError.Type.HASH_MISMATCH,
                                    "SHA-256 mismatch! Expected: " + expected + ", got: " + actualHash));
                            return;
                        }
                    }

                    File finalFile = getFinalDownloadFile(storage, download.modId, download.downloadUrl);
                    ensureParentDir(finalFile);
                    if (finalFile.exists()) {
                        finalFile.delete();
                    }
                    if (!partialFile.renameTo(finalFile)) {
                        ModStorageManager.copyFile(partialFile, finalFile);
                        deleteQuietly(partialFile);
                    }

                    download.completeListener.onSuccess(finalFile);
                    return;

                } else if (responseCode == 416 /* Range Not Satisfiable */) {
                    // Partial file is stale/corrupt; wipe and retry cleanly
                    deleteQuietly(partialFile);
                    retryCount++;
                    if (retryCount >= download.maxRetries) {
                        failOrFallback(download, new DownloadError(
                                DownloadError.Type.NETWORK_ERROR,
                                "HTTP 416: Range Not Satisfiable"));
                        return;
                    }

                } else if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                    failOrFallback(download, new DownloadError(
                            DownloadError.Type.FILE_NOT_FOUND,
                            "File not found (HTTP 404). Check the download URL."));
                    return;

                } else if (responseCode >= 400 && responseCode < 500) {
                    failOrFallback(download, new DownloadError(
                            DownloadError.Type.NETWORK_ERROR,
                            "HTTP " + responseCode + ": " + safeMessage(connection)));
                    return;

                } else {
                    retryCount++;
                    if (retryCount >= download.maxRetries) {
                        failOrFallback(download, new DownloadError(
                                DownloadError.Type.NETWORK_ERROR,
                                "HTTP " + responseCode + " after " + download.maxRetries + " retries."));
                        return;
                    }
                    sleepBackoff(retryCount);
                }

            } catch (MalformedURLException e) {
                failOrFallback(download, new DownloadError(
                        DownloadError.Type.INVALID_URL,
                        "Invalid download URL: " + download.downloadUrl, e));
                return;

            } catch (java.net.SocketTimeoutException e) {
                retryCount++;
                if (retryCount >= download.maxRetries) {
                    failOrFallback(download, new DownloadError(
                            DownloadError.Type.TIMEOUT,
                            "Connection timed out after " + download.maxRetries + " retries.", e));
                    return;
                }
                if (!sleepBackoff(retryCount)) {
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.UNKNOWN, "Download interrupted.", e));
                    return;
                }

            } catch (IOException e) {
                retryCount++;
                if (retryCount >= download.maxRetries) {
                    failOrFallback(download, new DownloadError(
                            DownloadError.Type.NETWORK_ERROR,
                            "Network error: " + e.getMessage(), e));
                    return;
                }
                if (!sleepBackoff(retryCount)) {
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.UNKNOWN, "Download interrupted.", e));
                    return;
                }

            } catch (Exception e) {
                failOrFallback(download, new DownloadError(
                        DownloadError.Type.UNKNOWN,
                        "Unexpected error: " + e.getMessage(), e));
                return;

            } finally {
                try {
                    if (outputFile != null) outputFile.close();
                    if (inputStream != null) inputStream.close();
                    if (connection != null) connection.disconnect();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /**
     * Opens an HTTP(S) connection following up to {@link #MAX_REDIRECTS} redirects
     * (including cross-host/protocol redirects used by GitHub Releases and CDNs).
     */
    public static HttpURLConnection openConnectionFollowingRedirects(String urlString, long rangeStart)
            throws IOException {
        URL currentUrl = new URL(urlString);
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpURLConnection conn = (HttpURLConnection) currentUrl.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            if (rangeStart > 0) {
                conn.setRequestProperty("Range", "bytes=" + rangeStart + "-");
            }

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.trim().isEmpty()) {
                    throw new IOException("Redirect (HTTP " + code + ") missing Location header.");
                }
                // Resolve relative redirect URLs against current URL
                currentUrl = new URL(currentUrl, location.trim());
                continue;
            }
            return conn;
        }
        throw new IOException("Too many redirects (>" + MAX_REDIRECTS + ") for URL: " + urlString);
    }

    private File getPartialFile(ModStorageManager storage, String safeId) {
        return new File(storage.getDownloadsDir(), safeId + ".partial");
    }

    private File getFinalDownloadFile(ModStorageManager storage, String safeId, String url) {
        String ext = ".zip";
        if (url != null) {
            String lower = url.toLowerCase();
            int q = lower.indexOf('?');
            if (q >= 0) lower = lower.substring(0, q);
            if (lower.endsWith(".c2mod")) ext = ".c2mod";
        }
        return new File(storage.getDownloadsDir(), safeId + ext);
    }

    private static void ensureParentDir(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }

    private static void deleteQuietly(File file) {
        try {
            if (file != null && file.exists()) file.delete();
        } catch (Exception ignored) {
        }
    }

    private static boolean sleepBackoff(int retryCount) {
        try {
            Thread.sleep(1000L * (1L << Math.max(0, retryCount - 1)));
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static String safeMessage(HttpURLConnection conn) {
        try {
            String msg = conn.getResponseMessage();
            return msg != null ? msg : "Request failed";
        } catch (IOException e) {
            return "Request failed";
        }
    }

    private static String sanitizeId(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "mod_" + System.currentTimeMillis();
        }
        return raw.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    // === HASHING & UTILITY ===

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Calculate lowercase hex SHA-256 hash of a file.
     */
    public static String calculateFileHash(File file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
        return bytesToHex(digest.digest());
    }

    /**
     * Verify a file against an expected SHA-256 hex hash.
     */
    public static boolean verifyFileHash(File file, String expectedHash)
            throws IOException, NoSuchAlgorithmException {
        if (expectedHash == null || expectedHash.trim().isEmpty()) return true;
        return calculateFileHash(file).equalsIgnoreCase(expectedHash.trim());
    }

    public void shutdown() {
        List<String> ids = new ArrayList<>(activeDownloads.keySet());
        for (String id : ids) {
            cancelDownload(id);
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        activeDownloads.clear();
    }
}
