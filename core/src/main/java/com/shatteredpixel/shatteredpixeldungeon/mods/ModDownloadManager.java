package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.*;

/**
 * Manages downloads for the mod marketplace with resumable support and integrity verification.
 * Features:
 * - Resumable downloads (partial file support)
 * - SHA-256 hash verification
 * - Concurrent download management
 * - Automatic retry with exponential backoff
 * - Download progress tracking
 *
 * PHASE 1.5: Download infrastructure and file validation
 */
public class ModDownloadManager {

    // Download configuration
    private static final int BUFFER_SIZE = 8192;
    private static final int MAX_RETRIES = 3;
    private static final int CONNECT_TIMEOUT_MS = 30000;
    private static final int READ_TIMEOUT_MS = 60000;

    // Singleton instance
    private static ModDownloadManager instance;

    // Thread pool for concurrent downloads
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    // Active downloads tracking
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
     * Download error information
     */
    public static class DownloadError {
        public enum Type {
            NETWORK_ERROR,
            INVALID_URL,
            FILE_NOT_FOUND,
            STORAGE_ERROR,
            HASH_MISMATCH,
            TIMEOUT,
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

    /**
     * Active download tracking
     */
    private static class ActiveDownload {
        String downloadId;
        String modId;
        String downloadUrl;
        String expectedHash;
        DownloadProgressListener progressListener;
        DownloadCompleteListener completeListener;
        volatile boolean cancelled = false;
        long startTime;

        ActiveDownload(String downloadId, String modId, String downloadUrl, String expectedHash,
                      DownloadProgressListener progressListener, DownloadCompleteListener completeListener) {
            this.downloadId = downloadId;
            this.modId = modId;
            this.downloadUrl = downloadUrl;
            this.expectedHash = expectedHash;
            this.progressListener = progressListener;
            this.completeListener = completeListener;
            this.startTime = System.currentTimeMillis();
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
     * Start downloading a mod
     *
     * @param modId         Unique mod identifier
     * @param downloadUrl   URL to download from
     * @param expectedHash  Expected SHA-256 hash (for validation)
     * @param progress      Optional progress listener
     * @param complete      Completion listener (required)
     * @return Download ID for cancellation/tracking
     */
    public String downloadMod(String modId, String downloadUrl, String expectedHash,
                             DownloadProgressListener progress, DownloadCompleteListener complete) {

        String downloadId = UUID.randomUUID().toString();

        ActiveDownload download = new ActiveDownload(downloadId, modId, downloadUrl, expectedHash, progress, complete);
        activeDownloads.put(downloadId, download);

        executor.submit(() -> {
            try {
                performDownload(download);
            } finally {
                activeDownloads.remove(downloadId);
            }
        });

        return downloadId;
    }

    /**
     * Cancel an ongoing download
     */
    public void cancelDownload(String downloadId) {
        ActiveDownload download = activeDownloads.get(downloadId);
        if (download != null) {
            download.cancelled = true;
        }
    }

    /**
     * Get download progress (0-100)
     */
    public float getDownloadProgress(String downloadId) {
        ActiveDownload download = activeDownloads.get(downloadId);
        if (download != null) {
            File partialFile = ModStorageManager.getInstance().getPartialDownloadFile(download.modId);
            if (partialFile.exists()) {
                // Would need total size to calculate percentage
                // For now, return -1 to indicate unknown
                return -1;
            }
        }
        return 0;
    }

    /**
     * Check if download is active
     */
    public boolean isDownloading(String modId) {
        return activeDownloads.values().stream().anyMatch(d -> d.modId.equals(modId));
    }

    /**
     * Get active download count
     */
    public int getActiveDownloadCount() {
        return activeDownloads.size();
    }

    // === INTERNAL DOWNLOAD LOGIC ===

    /**
     * Perform the actual download with retry logic
     */
    private void performDownload(ActiveDownload download) {
        ModStorageManager storageManager = ModStorageManager.getInstance();
        int retryCount = 0;

        while (retryCount < MAX_RETRIES && !download.cancelled) {
            HttpURLConnection connection = null;
            InputStream inputStream = null;
            RandomAccessFile outputFile = null;

            try {
                // Create URL connection
                URL url = new URL(download.downloadUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("User-Agent", "ShatteredPD-ModClient/2.0");

                // Check for resumable download support
                long resumeFromByte = storageManager.getPartialDownloadSize(download.modId);
                if (resumeFromByte > 0) {
                    connection.setRequestProperty("Range", "bytes=" + resumeFromByte + "-");
                }

                int responseCode = connection.getResponseCode();

                // Handle HTTP response codes
                if (responseCode == HttpURLConnection.HTTP_OK ||
                    responseCode == HttpURLConnection.HTTP_PARTIAL) {

                    long totalBytes = connection.getContentLengthLong();
                    if (totalBytes <= 0 && connection.getHeaderField("Content-Length") != null) {
                        totalBytes = Long.parseLong(connection.getHeaderField("Content-Length"));
                    }

                    inputStream = connection.getInputStream();

                    // Open/create output file for writing
                    File partialFile = storageManager.getPartialDownloadFile(download.modId);
                    outputFile = new RandomAccessFile(partialFile, "rw");

                    // If resuming, seek to end
                    if (resumeFromByte > 0) {
                        outputFile.seek(resumeFromByte);
                    }

                    // Download loop
                    byte[] buffer = new byte[BUFFER_SIZE];
                    int bytesRead;
                    long totalDownloaded = resumeFromByte;
                    MessageDigest digest = MessageDigest.getInstance("SHA-256");

                    while ((bytesRead = inputStream.read(buffer)) != -1 && !download.cancelled) {
                        outputFile.write(buffer, 0, bytesRead);
                        totalDownloaded += bytesRead;

                        // Update hash
                        if (download.expectedHash != null) {
                            digest.update(buffer, 0, bytesRead);
                        }

                        // Report progress
                        if (download.progressListener != null && totalBytes > 0) {
                            float percent = (totalDownloaded * 100.0f) / totalBytes;
                            download.progressListener.onProgress(totalDownloaded, totalBytes, percent);
                        }
                    }

                    outputFile.close();
                    inputStream.close();

                    if (download.cancelled) {
                        storageManager.cancelPartialDownload(download.modId);
                        download.completeListener.onFailure(new DownloadError(
                                DownloadError.Type.UNKNOWN, "Download cancelled by user"));
                        return;
                    }

                    // Verify hash if provided
                    if (download.expectedHash != null && !download.expectedHash.isEmpty()) {
                        String actualHash = bytesToHex(digest.digest());
                        if (!actualHash.equalsIgnoreCase(download.expectedHash)) {
                            storageManager.cancelPartialDownload(download.modId);
                            download.completeListener.onFailure(new DownloadError(
                                    DownloadError.Type.HASH_MISMATCH,
                                    "File hash mismatch. Expected: " + download.expectedHash +
                                    ", got: " + actualHash));
                            return;
                        }
                    }

                    // Complete download
                    File finalFile = storageManager.completePartialDownload(download.modId);

                    // Move to downloaded directory
                    File downloadedFile = storageManager.moveModToDownloaded(finalFile, download.modId);

                    download.completeListener.onSuccess(downloadedFile);
                    return;

                } else if (responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.FILE_NOT_FOUND,
                            "File not found on server (404)"));
                    return;

                } else if (responseCode >= 400 && responseCode < 500) {
                    // Client error - don't retry
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.NETWORK_ERROR,
                            "HTTP " + responseCode + ": " + connection.getResponseMessage()));
                    return;

                } else {
                    // Server error or other - retry
                    retryCount++;
                    if (retryCount >= MAX_RETRIES) {
                        download.completeListener.onFailure(new DownloadError(
                                DownloadError.Type.NETWORK_ERROR,
                                "HTTP " + responseCode + " after " + MAX_RETRIES + " retries"));
                        return;
                    }

                    // Exponential backoff
                    Thread.sleep(1000 * (long) Math.pow(2, retryCount - 1));
                }

            } catch (MalformedURLException e) {
                download.completeListener.onFailure(new DownloadError(
                        DownloadError.Type.INVALID_URL,
                        "Invalid download URL: " + download.downloadUrl, e));
                return;

            } catch (java.net.SocketTimeoutException e) {
                retryCount++;
                if (retryCount >= MAX_RETRIES) {
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.TIMEOUT,
                            "Connection timeout after " + MAX_RETRIES + " retries", e));
                    return;
                }

                try {
                    Thread.sleep(1000 * (long) Math.pow(2, retryCount - 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.UNKNOWN, "Download interrupted", ie));
                    return;
                }

            } catch (IOException e) {
                retryCount++;
                if (retryCount >= MAX_RETRIES) {
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.NETWORK_ERROR,
                            "Network error: " + e.getMessage(), e));
                    return;
                }

                try {
                    Thread.sleep(1000 * (long) Math.pow(2, retryCount - 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    download.completeListener.onFailure(new DownloadError(
                            DownloadError.Type.UNKNOWN, "Download interrupted", ie));
                    return;
                }

            } catch (Exception e) {
                download.completeListener.onFailure(new DownloadError(
                        DownloadError.Type.UNKNOWN,
                        "Unexpected error: " + e.getMessage(), e));
                return;

            } finally {
                // Cleanup resources
                try {
                    if (outputFile != null) outputFile.close();
                    if (inputStream != null) inputStream.close();
                    if (connection != null) connection.disconnect();
                } catch (IOException e) {
                    // Ignore cleanup errors
                }
            }
        }
    }

    // === UTILITY METHODS ===

    /**
     * Convert byte array to hexadecimal string
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * Calculate SHA-256 hash of a file
     */
    public static String calculateFileHash(File file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        FileInputStream fis = new FileInputStream(file);

        byte[] buffer = new byte[BUFFER_SIZE];
        int bytesRead;
        while ((bytesRead = fis.read(buffer)) != -1) {
            digest.update(buffer, 0, bytesRead);
        }
        fis.close();

        return bytesToHex(digest.digest());
    }

    /**
     * Verify file hash
     */
    public static boolean verifyFileHash(File file, String expectedHash) throws IOException, NoSuchAlgorithmException {
        String actualHash = calculateFileHash(file);
        return actualHash.equalsIgnoreCase(expectedHash);
    }

    /**
     * Shutdown manager and cleanup resources
     */
    public void shutdown() {
        // Cancel all active downloads
        for (String downloadId : new ArrayList<>(activeDownloads.keySet())) {
            cancelDownload(downloadId);
        }

        // Shutdown executor
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        activeDownloads.clear();
    }
}
