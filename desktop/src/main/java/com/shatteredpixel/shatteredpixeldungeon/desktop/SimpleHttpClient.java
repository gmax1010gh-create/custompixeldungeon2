/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight HTTP client for Firebase REST API calls.
 * Provides simple POST and GET methods with JSON support.
 *
 * This is a utility class for desktop platform security components
 * to communicate with Firebase REST endpoints.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class SimpleHttpClient {

    // ==================== CONSTANTS ====================

    /** Default connection timeout in milliseconds */
    private static final int DEFAULT_CONNECT_TIMEOUT = 10000;

    /** Default read timeout in milliseconds */
    private static final int DEFAULT_READ_TIMEOUT = 30000;

    /** Content type for JSON requests */
    private static final String CONTENT_TYPE_JSON = "application/json";

    // ==================== INSTANCE FIELDS ====================

    /** Custom headers to include in requests */
    private final Map<String, String> headers = new HashMap<>();

    /** Connection timeout in milliseconds */
    private int connectTimeout = DEFAULT_CONNECT_TIMEOUT;

    /** Read timeout in milliseconds */
    private int readTimeout = DEFAULT_READ_TIMEOUT;

    // ==================== RESPONSE CLASS ====================

    /**
     * HTTP response container.
     */
    public static class HttpResponse {
        /** HTTP status code */
        public final int statusCode;

        /** Response body as string */
        public final String body;

        /** Whether the request was successful (2xx status) */
        public final boolean success;

        /** Error message if request failed */
        public final String error;

        public HttpResponse(int statusCode, String body, boolean success, String error) {
            this.statusCode = statusCode;
            this.body = body;
            this.success = success;
            this.error = error;
        }

        /**
         * Create a successful response.
         */
        public static HttpResponse success(int statusCode, String body) {
            return new HttpResponse(statusCode, body, true, null);
        }

        /**
         * Create an error response.
         */
        public static HttpResponse error(int statusCode, String error) {
            return new HttpResponse(statusCode, null, false, error);
        }

        /**
         * Create an error response for exceptions.
         */
        public static HttpResponse error(String error) {
            return new HttpResponse(-1, null, false, error);
        }

        @Override
        public String toString() {
            if (success) {
                return "HttpResponse{status=" + statusCode + ", body=" + body + "}";
            } else {
                return "HttpResponse{status=" + statusCode + ", error=" + error + "}";
            }
        }
    }

    // ==================== CONSTRUCTORS ====================

    /**
     * Create a new SimpleHttpClient with default settings.
     */
    public SimpleHttpClient() {
        // Default headers
        headers.put("Accept", CONTENT_TYPE_JSON);
        headers.put("User-Agent", "ShatteredPixelDungeon-Desktop/1.0");
    }

    // ==================== CONFIGURATION ====================

    /**
     * Set a custom header for all requests.
     *
     * @param key Header name
     * @param value Header value
     * @return this client for chaining
     */
    public SimpleHttpClient setHeader(String key, String value) {
        if (key != null && value != null) {
            headers.put(key, value);
        }
        return this;
    }

    /**
     * Remove a header.
     *
     * @param key Header name to remove
     * @return this client for chaining
     */
    public SimpleHttpClient removeHeader(String key) {
        headers.remove(key);
        return this;
    }

    /**
     * Set connection timeout.
     *
     * @param timeoutMs Timeout in milliseconds
     * @return this client for chaining
     */
    public SimpleHttpClient setConnectTimeout(int timeoutMs) {
        this.connectTimeout = timeoutMs;
        return this;
    }

    /**
     * Set read timeout.
     *
     * @param timeoutMs Timeout in milliseconds
     * @return this client for chaining
     */
    public SimpleHttpClient setReadTimeout(int timeoutMs) {
        this.readTimeout = timeoutMs;
        return this;
    }

    // ==================== HTTP METHODS ====================

    /**
     * Perform a GET request.
     *
     * @param url The URL to request
     * @return HttpResponse containing the result
     */
    public HttpResponse get(String url) {
        HttpURLConnection connection = null;
        try {
            URL urlObj = new URL(url);
            connection = (HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);

            // Set headers
            for (Map.Entry<String, String> header : headers.entrySet()) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }

            // Get response
            int statusCode = connection.getResponseCode();
            String body = readResponse(connection, statusCode);

            if (statusCode >= 200 && statusCode < 300) {
                return HttpResponse.success(statusCode, body);
            } else {
                return HttpResponse.error(statusCode, body);
            }

        } catch (Exception e) {
            return HttpResponse.error("GET request failed: " + e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Perform a POST request with JSON body.
     *
     * @param url The URL to request
     * @param jsonBody JSON string to send as body
     * @return HttpResponse containing the result
     */
    public HttpResponse post(String url, String jsonBody) {
        HttpURLConnection connection = null;
        try {
            URL urlObj = new URL(url);
            connection = (HttpURLConnection) urlObj.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);
            connection.setDoOutput(true);

            // Set headers
            for (Map.Entry<String, String> header : headers.entrySet()) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }
            connection.setRequestProperty("Content-Type", CONTENT_TYPE_JSON);

            // Write body
            if (jsonBody != null) {
                byte[] bodyBytes = jsonBody.getBytes(StandardCharsets.UTF_8);
                connection.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));

                try (OutputStream os = connection.getOutputStream()) {
                    os.write(bodyBytes);
                    os.flush();
                }
            }

            // Get response
            int statusCode = connection.getResponseCode();
            String body = readResponse(connection, statusCode);

            if (statusCode >= 200 && statusCode < 300) {
                return HttpResponse.success(statusCode, body);
            } else {
                return HttpResponse.error(statusCode, body);
            }

        } catch (Exception e) {
            return HttpResponse.error("POST request failed: " + e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Read response body from connection.
     */
    private String readResponse(HttpURLConnection connection, int statusCode) throws IOException {
        InputStream inputStream;
        if (statusCode >= 200 && statusCode < 300) {
            inputStream = connection.getInputStream();
        } else {
            inputStream = connection.getErrorStream();
            if (inputStream == null) {
                return null;
            }
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Build a simple JSON object from key-value pairs.
     * Note: This is a basic implementation. For complex JSON, use a proper library.
     *
     * @param pairs Alternating key-value pairs
     * @return JSON string
     */
    public static String buildJson(Object... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("Pairs must be even (key-value pairs)");
        }

        StringBuilder json = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) json.append(",");

            String key = String.valueOf(pairs[i]);
            Object value = pairs[i + 1];

            json.append("\"").append(escapeJson(key)).append("\":");

            if (value == null) {
                json.append("null");
            } else if (value instanceof Number || value instanceof Boolean) {
                json.append(value);
            } else {
                json.append("\"").append(escapeJson(String.valueOf(value))).append("\"");
            }
        }
        json.append("}");

        return json.toString();
    }

    /**
     * Escape special characters for JSON string.
     */
    private static String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Extract a simple string value from JSON.
     * Note: This is a basic implementation for simple JSON objects.
     *
     * @param json JSON string
     * @param key Key to extract
     * @return Value as string, or null if not found
     */
    public static String extractJsonValue(String json, String key) {
        if (json == null || key == null) return null;

        String searchKey = "\"" + key + "\"";
        int keyIndex = json.indexOf(searchKey);
        if (keyIndex < 0) return null;

        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex < 0) return null;

        int valueStart = colonIndex + 1;
        while (valueStart < json.length() && Character.isWhitespace(json.charAt(valueStart))) {
            valueStart++;
        }

        if (valueStart >= json.length()) return null;

        char startChar = json.charAt(valueStart);
        if (startChar == '"') {
            // String value
            int valueEnd = json.indexOf("\"", valueStart + 1);
            if (valueEnd < 0) return null;
            return json.substring(valueStart + 1, valueEnd);
        } else if (startChar == '{' || startChar == '[') {
            // Object or array - find matching bracket
            return null; // Not supported in simple implementation
        } else {
            // Number, boolean, or null
            int valueEnd = valueStart;
            while (valueEnd < json.length()) {
                char c = json.charAt(valueEnd);
                if (c == ',' || c == '}' || c == ']' || Character.isWhitespace(c)) {
                    break;
                }
                valueEnd++;
            }
            return json.substring(valueStart, valueEnd);
        }
    }
}
