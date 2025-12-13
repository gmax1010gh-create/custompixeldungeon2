package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Client for interacting with the mod marketplace.
 * Handles downloading, uploading, and searching for mods.
 *
 * NOTE: This is a framework implementation. Full networking requires HTTP
 * library integration.
 */
public class MarketplaceClient {
    private static final String BASE_URL = "https://us-central1-custom-pixel-dungeon-2.cloudfunctions.net";
    private static final int CONNECT_TIMEOUT = 30000; // 30 seconds
    private static final int READ_TIMEOUT = 60000; // 60 seconds
    private static final int MAX_RETRIES = 3;
    private static final int THREAD_POOL_SIZE = 4;

    private static MarketplaceClient instance;

    // Thread pool for async downloads
    private final ExecutorService downloadPool = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

    // Active downloads: downloadId → DownloadTask
    private final Map<String, DownloadTask> activeDownloads = new ConcurrentHashMap<>();

    // Cache for marketplace data (5 minute TTL)
    private final Map<String, CachedResponse> cache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL = 5 * 60 * 1000; // 5 minutes

    /**
     * Singleton instance
     */
    public static synchronized MarketplaceClient getInstance() {
        if (instance == null) {
            instance = new MarketplaceClient();
        }
        return instance;
    }

    /**
     * Search parameters for mod search
     */
    public static class SearchParams {
        public String query = "";
        public String category = "";
        public String sortBy = "downloads";
        public int page = 1;
        public int limit = 20;
        public String minGameVersion = "";

        @Override
        public String toString() {
            return String.format("SearchParams{query=%s, category=%s, sort=%s, page=%d, limit=%d}",
                    query, category, sortBy, page, limit);
        }
    }

    /**
     * Callback for search results
     */
    public interface SearchCallback {
        void onSuccess(List<ModMetadata> mods, int totalPages);

        void onError(MarketplaceError error);
    }

    /**
     * Callback for download progress
     */
    public interface DownloadCallback {
        void onProgress(int bytesDownloaded, int totalBytes, float percentComplete);

        void onSuccess(File modFile);

        void onError(MarketplaceError error);
    }

    /**
     * Callback for general operations
     */
    public interface Callback<T> {
        void onSuccess(T result);

        void onError(MarketplaceError error);
    }

    /**
     * Marketplace error details
     */
    public static class MarketplaceError {
        public enum Type {
            NETWORK_ERROR, // Connection failed, timeout
            SERVER_ERROR, // 500 errors
            NOT_FOUND, // 404
            UNAUTHORIZED, // 401
            VALIDATION_ERROR, // 400
            CONFLICT, // 409
            RATE_LIMITED, // 429
            UNKNOWN // Other errors
        }

        public final Type type;
        public final String message;
        public final Throwable cause;
        public final int httpCode;

        public MarketplaceError(Type type, String message) {
            this(type, message, null, -1);
        }

        public MarketplaceError(Type type, String message, Throwable cause) {
            this(type, message, cause, -1);
        }

        public MarketplaceError(Type type, String message, Throwable cause, int httpCode) {
            this.type = type;
            this.message = message;
            this.cause = cause;
            this.httpCode = httpCode;
        }

        @Override
        public String toString() {
            return String.format("MarketplaceError{%s: %s (code %d)}", type, message, httpCode);
        }
    }

    /**
     * Cached response with TTL
     */
    private static class CachedResponse {
        final Object data;
        final long timestamp;

        CachedResponse(Object data) {
            this.data = data;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_TTL;
        }
    }

    /**
     * Download task (runs in thread pool)
     */
    private static class DownloadTask implements Runnable {
        private volatile boolean cancelled = false;
        private final String downloadId;
        private final String modId;
        private final DownloadCallback callback;

        DownloadTask(String downloadId, String modId, DownloadCallback callback) {
            this.downloadId = downloadId;
            this.modId = modId;
            this.callback = callback;
        }

        @Override
        public void run() {
            int retries = 0;
            while (retries < MAX_RETRIES && !cancelled) {
                HttpURLConnection conn = null;
                InputStream inputStream = null;
                FileOutputStream fileOutputStream = null;

                try {
                    // Create mods directory if needed
                    File modsDir = new File("mods");
                    if (!modsDir.exists()) {
                        modsDir.mkdirs();
                    }

                    File modFile = new File(modsDir, modId + ".zip");

                    // Make HTTP GET request to download endpoint
                    URL url = new URL(BASE_URL + "/mods/" + modId + "/download");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(READ_TIMEOUT);
                    conn.setRequestProperty("User-Agent", "ShatteredPD-ModClient/1.0");

                    int responseCode = conn.getResponseCode();

                    // Handle different response codes
                    if (responseCode == 200) {
                        int contentLength = conn.getContentLength();
                        inputStream = conn.getInputStream();
                        fileOutputStream = new FileOutputStream(modFile);

                        byte[] buffer = new byte[8192];
                        int bytesRead;
                        int totalBytesRead = 0;

                        while ((bytesRead = inputStream.read(buffer)) != -1 && !cancelled) {
                            fileOutputStream.write(buffer, 0, bytesRead);
                            totalBytesRead += bytesRead;

                            // Report progress
                            float percentComplete = contentLength > 0
                                    ? (totalBytesRead * 100.0f) / contentLength
                                    : 0;
                            callback.onProgress(totalBytesRead, contentLength, percentComplete);
                        }

                        fileOutputStream.flush();

                        if (!cancelled) {
                            callback.onSuccess(modFile);
                            return;
                        }
                    } else {
                        // Convert HTTP error to MarketplaceError
                        String errorMessage = readErrorResponse(conn);
                        MarketplaceError error = httpCodeToError(responseCode, errorMessage);

                        // Don't retry on certain errors
                        if (responseCode == 404 || responseCode == 401 || responseCode == 400) {
                            callback.onError(error);
                            return;
                        }

                        // Retry on server errors or rate limiting
                        retries++;
                        if (retries >= MAX_RETRIES) {
                            callback.onError(error);
                            return;
                        }

                        // Exponential backoff
                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    }

                } catch (MalformedURLException e) {
                    MarketplaceError error = new MarketplaceError(
                            MarketplaceError.Type.NETWORK_ERROR,
                            "Invalid URL: " + e.getMessage(),
                            e);
                    callback.onError(error);
                    return;
                } catch (SocketTimeoutException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        MarketplaceError error = new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Connection timeout after " + MAX_RETRIES + " retries",
                                e);
                        callback.onError(error);
                        return;
                    }
                } catch (IOException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        MarketplaceError error = new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Download failed: " + e.getMessage(),
                                e);
                        callback.onError(error);
                        return;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    // Clean up resources
                    try {
                        if (fileOutputStream != null)
                            fileOutputStream.close();
                        if (inputStream != null)
                            inputStream.close();
                        if (conn != null)
                            conn.disconnect();
                    } catch (IOException e) {
                        // Ignore cleanup errors
                    }
                }
            }
        }
    }

    /**
     * Search mods (async, cached)
     */
    public void searchMods(SearchParams params, SearchCallback callback) {
        // Check cache
        String cacheKey = "search:" + params.toString();
        CachedResponse cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            @SuppressWarnings("unchecked")
            SearchResult result = (SearchResult) cached.data;
            callback.onSuccess(result.mods, result.totalPages);
            return;
        }

        // Execute search in thread pool
        downloadPool.submit(() -> {
            int retries = 0;
            while (retries < MAX_RETRIES) {
                HttpURLConnection conn = null;
                try {
                    // Build URL with query parameters
                    String urlString = BASE_URL + "/mods?" +
                            "query=" + URLEncoder.encode(params.query, "UTF-8") +
                            "&category=" + URLEncoder.encode(params.category, "UTF-8") +
                            "&sortBy=" + URLEncoder.encode(params.sortBy, "UTF-8") +
                            "&page=" + params.page +
                            "&limit=" + params.limit;

                    if (!params.minGameVersion.isEmpty()) {
                        urlString += "&minGameVersion=" + URLEncoder.encode(params.minGameVersion, "UTF-8");
                    }

                    URL url = new URL(urlString);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(READ_TIMEOUT);
                    conn.setRequestProperty("User-Agent", "ShatteredPD-ModClient/1.0");
                    conn.setRequestProperty("Accept", "application/json");

                    int responseCode = conn.getResponseCode();

                    if (responseCode == 200) {
                        String responseBody = readResponse(conn);
                        SearchResult result = parseSearchResponse(responseBody);

                        // Cache result
                        cache.put(cacheKey, new CachedResponse(result));

                        callback.onSuccess(result.mods, result.totalPages);
                        return;
                    } else {
                        String errorMessage = readErrorResponse(conn);
                        MarketplaceError error = httpCodeToError(responseCode, errorMessage);

                        // Don't retry on client errors
                        if (responseCode == 400 || responseCode == 401 || responseCode == 404) {
                            callback.onError(error);
                            return;
                        }

                        // Retry on server errors
                        retries++;
                        if (retries >= MAX_RETRIES) {
                            callback.onError(error);
                            return;
                        }

                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    }

                } catch (MalformedURLException e) {
                    callback.onError(new MarketplaceError(
                            MarketplaceError.Type.NETWORK_ERROR,
                            "Invalid URL: " + e.getMessage(),
                            e));
                    return;
                } catch (SocketTimeoutException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Connection timeout",
                                e));
                        return;
                    }
                } catch (IOException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Search failed: " + e.getMessage(),
                                e));
                        return;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    if (conn != null)
                        conn.disconnect();
                }
            }
        });
    }

    /**
     * Get detailed mod information (async, cached)
     */
    public void getModDetails(String modId, Callback<ModMetadata> callback) {
        // Check cache
        String cacheKey = "details:" + modId;
        CachedResponse cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            callback.onSuccess((ModMetadata) cached.data);
            return;
        }

        // Execute in thread pool
        downloadPool.submit(() -> {
            int retries = 0;
            while (retries < MAX_RETRIES) {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(BASE_URL + "/mods/" + URLEncoder.encode(modId, "UTF-8"));
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(READ_TIMEOUT);
                    conn.setRequestProperty("User-Agent", "ShatteredPD-ModClient/1.0");
                    conn.setRequestProperty("Accept", "application/json");

                    int responseCode = conn.getResponseCode();

                    if (responseCode == 200) {
                        String responseBody = readResponse(conn);
                        ModMetadata metadata = parseModDetailsResponse(responseBody);

                        // Cache result
                        cache.put(cacheKey, new CachedResponse(metadata));

                        callback.onSuccess(metadata);
                        return;
                    } else {
                        String errorMessage = readErrorResponse(conn);
                        MarketplaceError error = httpCodeToError(responseCode, errorMessage);

                        // Don't retry on client errors
                        if (responseCode == 400 || responseCode == 401 || responseCode == 404) {
                            callback.onError(error);
                            return;
                        }

                        // Retry on server errors
                        retries++;
                        if (retries >= MAX_RETRIES) {
                            callback.onError(error);
                            return;
                        }

                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    }

                } catch (MalformedURLException e) {
                    callback.onError(new MarketplaceError(
                            MarketplaceError.Type.NETWORK_ERROR,
                            "Invalid URL: " + e.getMessage(),
                            e));
                    return;
                } catch (SocketTimeoutException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Connection timeout",
                                e));
                        return;
                    }
                } catch (IOException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Failed to get mod details: " + e.getMessage(),
                                e));
                        return;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    if (conn != null)
                        conn.disconnect();
                }
            }
        });
    }

    /**
     * Download mod (async, with progress tracking)
     * 
     * @return download ID for cancellation
     */
    public String downloadMod(String modId, DownloadCallback callback) {
        String downloadId = UUID.randomUUID().toString();

        DownloadTask task = new DownloadTask(downloadId, modId, callback);
        activeDownloads.put(downloadId, task);

        downloadPool.submit(() -> {
            try {
                task.run();
            } finally {
                activeDownloads.remove(downloadId);
            }
        });

        return downloadId;
    }

    /**
     * Cancel ongoing download
     */
    public void cancelDownload(String downloadId) {
        DownloadTask task = activeDownloads.get(downloadId);
        if (task != null) {
            task.cancelled = true;
        }
    }

    /**
     * Upload mod (async, requires API key)
     */
    public void uploadMod(File modZip, ModMetadata metadata, String apiKey, Callback<String> callback) {
        downloadPool.submit(() -> {
            int retries = 0;
            while (retries < MAX_RETRIES) {
                HttpURLConnection conn = null;
                OutputStream outputStream = null;
                FileInputStream fileInputStream = null;

                try {
                    URL url = new URL(BASE_URL + "/mods");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(READ_TIMEOUT * 2); // Longer timeout for uploads
                    conn.setDoOutput(true);

                    // Set headers
                    String boundary = "----WebKitFormBoundary" + System.currentTimeMillis();
                    conn.setRequestProperty("User-Agent", "ShatteredPD-ModClient/1.0");
                    conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                    conn.setRequestProperty("Authorization", "Bearer " + apiKey);

                    outputStream = conn.getOutputStream();
                    PrintWriter writer = new PrintWriter(new OutputStreamWriter(outputStream, "UTF-8"), true);

                    // Write metadata fields
                    writeFormField(writer, boundary, "id", metadata.id);
                    writeFormField(writer, boundary, "name", metadata.name);
                    writeFormField(writer, boundary, "author", metadata.author);
                    writeFormField(writer, boundary, "version", metadata.version);
                    writeFormField(writer, boundary, "description", metadata.description);
                    if (metadata.minGameVersion != null && !metadata.minGameVersion.isEmpty()) {
                        writeFormField(writer, boundary, "minGameVersion", metadata.minGameVersion);
                    }

                    // Write file
                    writer.append("--" + boundary).append("\r\n");
                    writer.append(
                            "Content-Disposition: form-data; name=\"file\"; filename=\"" + modZip.getName() + "\"")
                            .append("\r\n");
                    writer.append("Content-Type: application/zip").append("\r\n");
                    writer.append("\r\n");
                    writer.flush();

                    // Copy file bytes
                    fileInputStream = new FileInputStream(modZip);
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                    outputStream.flush();

                    // End of multipart
                    writer.append("\r\n");
                    writer.append("--" + boundary + "--").append("\r\n");
                    writer.flush();

                    int responseCode = conn.getResponseCode();

                    if (responseCode == 200 || responseCode == 201) {
                        String responseBody = readResponse(conn);
                        String modId = parseUploadResponse(responseBody);
                        callback.onSuccess(modId);
                        return;
                    } else {
                        String errorMessage = readErrorResponse(conn);
                        MarketplaceError error = httpCodeToError(responseCode, errorMessage);

                        // Don't retry on client errors
                        if (responseCode == 400 || responseCode == 401 || responseCode == 409) {
                            callback.onError(error);
                            return;
                        }

                        // Retry on server errors
                        retries++;
                        if (retries >= MAX_RETRIES) {
                            callback.onError(error);
                            return;
                        }

                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    }

                } catch (MalformedURLException e) {
                    callback.onError(new MarketplaceError(
                            MarketplaceError.Type.NETWORK_ERROR,
                            "Invalid URL: " + e.getMessage(),
                            e));
                    return;
                } catch (SocketTimeoutException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Upload timeout",
                                e));
                        return;
                    }
                } catch (IOException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Upload failed: " + e.getMessage(),
                                e));
                        return;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    try {
                        if (fileInputStream != null)
                            fileInputStream.close();
                        if (outputStream != null)
                            outputStream.close();
                        if (conn != null)
                            conn.disconnect();
                    } catch (IOException e) {
                        // Ignore cleanup errors
                    }
                }
            }
        });
    }

    /**
     * Rate mod (requires API key)
     */
    public void rateMod(String modId, int rating, String review, String apiKey,
            Callback<String> callback) {
        downloadPool.submit(() -> {
            int retries = 0;
            while (retries < MAX_RETRIES) {
                HttpURLConnection conn = null;
                OutputStream outputStream = null;

                try {
                    URL url = new URL(BASE_URL + "/mods/" + URLEncoder.encode(modId, "UTF-8") + "/rate");
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setConnectTimeout(CONNECT_TIMEOUT);
                    conn.setReadTimeout(READ_TIMEOUT);
                    conn.setDoOutput(true);

                    // Set headers
                    conn.setRequestProperty("User-Agent", "ShatteredPD-ModClient/1.0");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Authorization", "Bearer " + apiKey);

                    // Build JSON request body (simple string construction)
                    String jsonBody = "{\"rating\":" + rating + ",\"review\":\"" + escapeJson(review) + "\"}";

                    // Write request body
                    outputStream = conn.getOutputStream();
                    outputStream.write(jsonBody.getBytes("UTF-8"));
                    outputStream.flush();

                    int responseCode = conn.getResponseCode();

                    if (responseCode == 200 || responseCode == 201) {
                        String responseBody = readResponse(conn);
                        String message = parseRatingResponse(responseBody);
                        callback.onSuccess(message);
                        return;
                    } else {
                        String errorMessage = readErrorResponse(conn);
                        MarketplaceError error = httpCodeToError(responseCode, errorMessage);

                        // Don't retry on client errors
                        if (responseCode == 400 || responseCode == 401 || responseCode == 404) {
                            callback.onError(error);
                            return;
                        }

                        // Retry on server errors
                        retries++;
                        if (retries >= MAX_RETRIES) {
                            callback.onError(error);
                            return;
                        }

                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    }

                } catch (MalformedURLException e) {
                    callback.onError(new MarketplaceError(
                            MarketplaceError.Type.NETWORK_ERROR,
                            "Invalid URL: " + e.getMessage(),
                            e));
                    return;
                } catch (SocketTimeoutException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Connection timeout",
                                e));
                        return;
                    }
                } catch (IOException e) {
                    retries++;
                    if (retries >= MAX_RETRIES) {
                        callback.onError(new MarketplaceError(
                                MarketplaceError.Type.NETWORK_ERROR,
                                "Failed to submit rating: " + e.getMessage(),
                                e));
                        return;
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } finally {
                    try {
                        if (outputStream != null)
                            outputStream.close();
                        if (conn != null)
                            conn.disconnect();
                    } catch (IOException e) {
                        // Ignore cleanup errors
                    }
                }
            }
        });
    }

    // ==================== HELPER METHODS ====================

    /**
     * Read successful HTTP response body
     */
    private static String readResponse(HttpURLConnection conn) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();
        return response.toString();
    }

    /**
     * Read error HTTP response body
     */
    private static String readErrorResponse(HttpURLConnection conn) {
        try {
            InputStream errorStream = conn.getErrorStream();
            if (errorStream == null)
                return "Unknown error";

            BufferedReader reader = new BufferedReader(new InputStreamReader(errorStream, "UTF-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            // Try to extract message from JSON error response
            String body = response.toString();
            String message = extractJsonString(body, "message");
            return message != null ? message : body;
        } catch (IOException e) {
            return "Failed to read error response";
        }
    }

    /**
     * Convert HTTP response code to MarketplaceError
     */
    private static MarketplaceError httpCodeToError(int code, String message) {
        MarketplaceError.Type type;
        switch (code) {
            case 400:
                type = MarketplaceError.Type.VALIDATION_ERROR;
                break;
            case 401:
                type = MarketplaceError.Type.UNAUTHORIZED;
                break;
            case 404:
                type = MarketplaceError.Type.NOT_FOUND;
                break;
            case 409:
                type = MarketplaceError.Type.CONFLICT;
                break;
            case 429:
                type = MarketplaceError.Type.RATE_LIMITED;
                break;
            case 500:
            case 502:
            case 503:
            case 504:
                type = MarketplaceError.Type.SERVER_ERROR;
                break;
            default:
                type = MarketplaceError.Type.UNKNOWN;
        }
        return new MarketplaceError(type, message, null, code);
    }

    /**
     * Write a form field for multipart/form-data
     */
    private static void writeFormField(PrintWriter writer, String boundary, String name, String value) {
        writer.append("--" + boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"" + name + "\"").append("\r\n");
        writer.append("\r\n");
        writer.append(value).append("\r\n");
        writer.flush();
    }

    /**
     * Escape string for JSON (basic escaping)
     */
    private static String escapeJson(String str) {
        if (str == null)
            return "";
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Extract a string value from JSON by key (simple parser)
     */
    private static String extractJsonString(String json, String key) {
        String searchKey = "\"" + key + "\":\"";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return null;

        startIndex += searchKey.length();
        int endIndex = json.indexOf("\"", startIndex);
        if (endIndex == -1)
            return null;

        return json.substring(startIndex, endIndex);
    }

    /**
     * Extract an integer value from JSON by key
     */
    private static int extractJsonInt(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return 0;

        startIndex += searchKey.length();
        int endIndex = json.indexOf(",", startIndex);
        if (endIndex == -1) {
            endIndex = json.indexOf("}", startIndex);
        }
        if (endIndex == -1)
            return 0;

        try {
            return Integer.parseInt(json.substring(startIndex, endIndex).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Extract a long value from JSON by key
     */
    private static long extractJsonLong(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return 0L;

        startIndex += searchKey.length();
        int endIndex = json.indexOf(",", startIndex);
        if (endIndex == -1) {
            endIndex = json.indexOf("}", startIndex);
        }
        if (endIndex == -1)
            return 0L;

        try {
            return Long.parseLong(json.substring(startIndex, endIndex).trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Parse search response JSON
     * Expected format: {"success":true,"data":{"mods":[...],"totalPages":5}}
     */
    private static SearchResult parseSearchResponse(String json) {
        SearchResult result = new SearchResult();
        result.mods = new ArrayList<>();
        result.totalPages = extractJsonInt(json, "totalPages");

        // Find the mods array
        int modsArrayStart = json.indexOf("\"mods\":[");
        if (modsArrayStart == -1)
            return result;

        modsArrayStart += 8; // Skip "mods":[
        int modsArrayEnd = findMatchingBracket(json, modsArrayStart - 1);
        if (modsArrayEnd == -1)
            return result;

        String modsArray = json.substring(modsArrayStart, modsArrayEnd);

        // Split individual mod objects (simple approach)
        int currentPos = 0;
        while (currentPos < modsArray.length()) {
            int objStart = modsArray.indexOf("{", currentPos);
            if (objStart == -1)
                break;

            int objEnd = findMatchingBrace(modsArray, objStart);
            if (objEnd == -1)
                break;

            String modJson = modsArray.substring(objStart, objEnd + 1);
            ModMetadata mod = parseModMetadata(modJson);
            if (mod != null) {
                result.mods.add(mod);
            }

            currentPos = objEnd + 1;
        }

        return result;
    }

    /**
     * Parse mod details response JSON
     * Expected format: {"success":true,"data":{...ModMetadata...}}
     */
    private static ModMetadata parseModDetailsResponse(String json) {
        // Find the data object
        int dataStart = json.indexOf("\"data\":{");
        if (dataStart == -1)
            return null;

        dataStart += 8; // Skip "data":{
        int dataEnd = findMatchingBrace(json, dataStart - 1);
        if (dataEnd == -1)
            return null;

        String dataJson = json.substring(dataStart, dataEnd + 1);
        return parseModMetadata(dataJson);
    }

    /**
     * Parse ModMetadata from JSON object
     */
    private static ModMetadata parseModMetadata(String json) {
        ModMetadata mod = new ModMetadata();
        mod.id = extractJsonString(json, "id");
        mod.name = extractJsonString(json, "name");
        mod.author = extractJsonString(json, "author");
        mod.version = extractJsonString(json, "version");
        mod.description = extractJsonString(json, "description");
        mod.website = extractJsonString(json, "website");
        mod.minGameVersion = extractJsonString(json, "minGameVersion");
        mod.maxGameVersion = extractJsonString(json, "maxGameVersion");
        mod.releaseDate = extractJsonLong(json, "releaseDate");

        // Parse arrays (simplified - just get comma-separated values)
        String gameVersions = extractJsonArray(json, "gameVersions");
        if (gameVersions != null) {
            mod.gameVersions = parseStringArray(gameVersions);
        }

        String conflicts = extractJsonArray(json, "conflicts");
        if (conflicts != null) {
            mod.conflicts = parseStringArray(conflicts);
        }

        return mod;
    }

    /**
     * Parse upload response JSON
     * Expected format: {"success":true,"data":{"modId":"com.example.mod"}}
     */
    private static String parseUploadResponse(String json) {
        return extractJsonString(json, "modId");
    }

    /**
     * Parse rating response JSON
     * Expected format: {"success":true,"data":{"averageRating":4.5,"count":42}}
     */
    private static String parseRatingResponse(String json) {
        // Extract rating stats and return formatted message
        String avgRatingStr = extractJsonString(json, "averageRating");
        int count = extractJsonInt(json, "count");
        return "Rating submitted successfully. Average: " + avgRatingStr + " (" + count + " ratings)";
    }

    /**
     * Extract a JSON array by key and return its content
     */
    private static String extractJsonArray(String json, String key) {
        String searchKey = "\"" + key + "\":[";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1)
            return null;

        startIndex += searchKey.length();
        int endIndex = findMatchingBracket(json, startIndex - 1);
        if (endIndex == -1)
            return null;

        return json.substring(startIndex, endIndex);
    }

    /**
     * Parse a JSON array of strings into a List
     */
    private static List<String> parseStringArray(String arrayContent) {
        List<String> result = new ArrayList<>();
        String[] parts = arrayContent.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                result.add(trimmed.substring(1, trimmed.length() - 1));
            }
        }
        return result;
    }

    /**
     * Find matching closing bracket ] for an opening bracket [
     */
    private static int findMatchingBracket(String str, int openIndex) {
        int depth = 1;
        for (int i = openIndex + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '[')
                depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0)
                    return i;
            }
        }
        return -1;
    }

    /**
     * Find matching closing brace } for an opening brace {
     */
    private static int findMatchingBrace(String str, int openIndex) {
        int depth = 1;
        for (int i = openIndex + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '{')
                depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0)
                    return i;
            }
        }
        return -1;
    }

    /**
     * Internal search result container
     */
    private static class SearchResult {
        List<ModMetadata> mods;
        int totalPages;
    }

    /**
     * Clear cache (force refresh)
     */
    public void clearCache() {
        cache.clear();
    }

    /**
     * Shutdown client (cleanup resources)
     */
    public void shutdown() {
        downloadPool.shutdown();
        try {
            if (!downloadPool.awaitTermination(5, TimeUnit.SECONDS)) {
                downloadPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            downloadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        cache.clear();
        activeDownloads.clear();
    }

    /**
     * Get active download count
     */
    public int getActiveDownloadCount() {
        return activeDownloads.size();
    }

    /**
     * Get sample mods for marketplace display (used as fallback or for beta)
     * These are demo mods that showcase what the marketplace will look like
     */
    public static List<ModMetadata> getSampleMods() {
        List<ModMetadata> samples = new ArrayList<>();

        // Sample Mod 1: Enhanced Combat
        ModMetadata mod1 = new ModMetadata();
        mod1.id = "com.custompd.enhanced_combat";
        mod1.name = "Enhanced Combat System";
        mod1.author = "Custom PD Team";
        mod1.version = "1.0.0";
        mod1.description = "Adds new combat mechanics including combo attacks, dodging, and critical hit variations. Perfect for players who want more dynamic battles!";
        mod1.category = "Combat";
        mod1.downloadCount = 1523;
        mod1.rating = 4.5f;
        mod1.reviewCount = 47;
        mod1.setFileSizeFromBytes(245760);
        samples.add(mod1);

        // Sample Mod 2: Retro Sprites
        ModMetadata mod2 = new ModMetadata();
        mod2.id = "com.custompd.retro_sprites";
        mod2.name = "Retro Pixel Art Pack";
        mod2.author = "PixelMaster";
        mod2.version = "2.1.0";
        mod2.description = "Replaces all game sprites with a classic 8-bit retro aesthetic. Includes hero sprites, enemies, items, and environment tiles.";
        mod2.category = "Art";
        mod2.downloadCount = 892;
        mod2.rating = 4.8f;
        mod2.reviewCount = 31;
        mod2.setFileSizeFromBytes(512000);
        samples.add(mod2);

        // Sample Mod 3: Quality of Life
        ModMetadata mod3 = new ModMetadata();
        mod3.id = "com.custompd.qol_improvements";
        mod3.name = "Quality of Life Improvements";
        mod3.author = "DungeonHelper";
        mod3.version = "1.2.3";
        mod3.description = "Collection of UI improvements: auto-pickup settings, enhanced inventory sorting, quick-equip gestures, and more!";
        mod3.category = "Utility";
        mod3.downloadCount = 2150;
        mod3.rating = 4.7f;
        mod3.reviewCount = 89;
        mod3.setFileSizeFromBytes(128000);
        samples.add(mod3);

        // Sample Mod 4: New Enemies
        ModMetadata mod4 = new ModMetadata();
        mod4.id = "com.custompd.new_enemies";
        mod4.name = "Monster Menagerie";
        mod4.author = "BeastMaster";
        mod4.version = "1.0.5";
        mod4.description = "Introduces 15 new enemy types across all dungeon regions. Features unique mechanics, abilities, and balanced difficulty.";
        mod4.category = "Combat";
        mod4.downloadCount = 756;
        mod4.rating = 4.3f;
        mod4.reviewCount = 28;
        mod4.setFileSizeFromBytes(384000);
        samples.add(mod4);

        // Sample Mod 5: Dark Theme
        ModMetadata mod5 = new ModMetadata();
        mod5.id = "com.custompd.dark_theme";
        mod5.name = "Midnight Dark Theme";
        mod5.author = "NightOwl";
        mod5.version = "1.1.0";
        mod5.description = "A beautiful dark theme for the entire UI. Easy on the eyes for night gaming sessions. OLED-friendly pure blacks included.";
        mod5.category = "Art";
        mod5.downloadCount = 1834;
        mod5.rating = 4.9f;
        mod5.reviewCount = 62;
        mod5.setFileSizeFromBytes(96000);
        samples.add(mod5);

        return samples;
    }

    /**
     * Check if sample/demo mode is active (marketplace not available)
     */
    public boolean isSampleMode() {
        return true; // For beta, always show sample mods
    }
}
