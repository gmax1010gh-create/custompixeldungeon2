/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.mods.marketplace;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * REST API server for the mod marketplace.
 * Provides endpoints for mod discovery, download, rating, and submission.
 *
 * Features:
 * - RESTful API design
 * - SQLite database integration
 * - API key authentication for submission
 * - Rate limiting per IP
 * - Mod validation before acceptance
 * - Download statistics tracking
 * - Search and filtering capabilities
 * - JSON responses
 */
public class MarketplaceServer {

    private static final Logger LOGGER = Logger.getLogger(MarketplaceServer.class.getName());

    private HttpServer server;
    private MarketplaceDatabase database;
    private ModSubmissionValidator validator;
    private MarketplaceStatistics statistics;
    private Properties config;

    // Rate limiting: IP -> (timestamp -> request count)
    private final Map<String, RateLimitEntry> rateLimits = new ConcurrentHashMap<>();

    // Upload directory for submitted mods
    private String uploadDirectory;
    private int port;
    private int maxUploadSize;
    private int rateLimitRequests;
    private int rateLimitWindow;
    private boolean malwareScanEnabled;

    /**
     * Rate limit entry tracking requests per IP
     */
    private static class RateLimitEntry {
        long windowStart;
        int requestCount;

        RateLimitEntry() {
            this.windowStart = System.currentTimeMillis();
            this.requestCount = 1;
        }
    }

    /**
     * Constructs a new marketplace server with the given configuration.
     *
     * @param configPath Path to configuration properties file
     */
    public MarketplaceServer(String configPath) throws IOException {
        loadConfiguration(configPath);

        try {
            this.database = new MarketplaceDatabase(config.getProperty("database.path", "./marketplace.db"));
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to initialize database", e);
            throw new IOException("Database initialization failed", e);
        }
        this.validator = new ModSubmissionValidator(malwareScanEnabled);
        this.statistics = new MarketplaceStatistics(database);

        this.uploadDirectory = config.getProperty("upload.directory", "./uploads");
        new File(uploadDirectory).mkdirs();

        LOGGER.info("Marketplace server initialized on port " + port);
    }

    /**
     * Loads configuration from properties file.
     */
    private void loadConfiguration(String configPath) throws IOException {
        config = new Properties();
        try (FileInputStream fis = new FileInputStream(configPath)) {
            config.load(fis);
        }

        port = Integer.parseInt(config.getProperty("server.port", "8080"));
        maxUploadSize = Integer.parseInt(config.getProperty("max.upload.size", "104857600")); // 100MB
        rateLimitRequests = Integer.parseInt(config.getProperty("rate.limit.requests", "10"));
        rateLimitWindow = Integer.parseInt(config.getProperty("rate.limit.window", "60")) * 1000; // Convert to ms
        malwareScanEnabled = Boolean.parseBoolean(config.getProperty("enable.malware.scan", "false"));
    }

    /**
     * Starts the HTTP server and registers all endpoints.
     */
    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);

        // Register API endpoints
        server.createContext("/api/v1/mods", new ModsListHandler());
        server.createContext("/api/v1/mods/", new ModDetailsHandler());
        server.createContext("/api/v1/submit", new ModSubmitHandler());
        server.createContext("/api/v1/rate", new ModRateHandler());
        server.createContext("/api/v1/download", new ModDownloadHandler());
        server.createContext("/api/v1/statistics", new StatisticsHandler());
        server.createContext("/api/v1/search", new SearchHandler());
        server.createContext("/health", new HealthCheckHandler());

        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        LOGGER.info("Marketplace server started on port " + port);
    }

    /**
     * Stops the HTTP server gracefully.
     */
    public void stop() {
        if (server != null) {
            server.stop(5);
            LOGGER.info("Marketplace server stopped");
        }

        if (database != null) {
            database.close();
        }
    }

    /**
     * Checks rate limiting for the given IP address.
     *
     * @param ip Client IP address
     * @return true if request is allowed, false if rate limit exceeded
     */
    private boolean checkRateLimit(String ip) {
        long now = System.currentTimeMillis();

        RateLimitEntry entry = rateLimits.get(ip);

        if (entry == null) {
            rateLimits.put(ip, new RateLimitEntry());
            return true;
        }

        // Check if window has expired
        if (now - entry.windowStart > rateLimitWindow) {
            entry.windowStart = now;
            entry.requestCount = 1;
            return true;
        }

        // Increment counter
        entry.requestCount++;

        return entry.requestCount <= rateLimitRequests;
    }

    /**
     * Gets client IP address from exchange.
     */
    private String getClientIP(HttpExchange exchange) {
        String ip = exchange.getRemoteAddress().getAddress().getHostAddress();

        // Check for X-Forwarded-For header (proxy)
        List<String> forwardedFor = exchange.getRequestHeaders().get("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            ip = forwardedFor.get(0).split(",")[0].trim();
        }

        return ip;
    }

    /**
     * Validates API key for authenticated operations.
     */
    private boolean validateApiKey(String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            return false;
        }

        return database.validateApiKey(apiKey);
    }

    /**
     * Sends JSON response.
     */
    private void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] response = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, response.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    /**
     * Sends error response.
     */
    private void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        String json = String.format("{\"error\": \"%s\"}", escapeJson(message));
        sendJsonResponse(exchange, statusCode, json);
    }

    /**
     * Escapes JSON string.
     */
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    /**
     * Parses query parameters from URI.
     */
    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();

        if (query == null || query.isEmpty()) {
            return params;
        }

        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            try {
                String key = URLDecoder.decode(pair[0], "UTF-8");
                String value = pair.length > 1 ? URLDecoder.decode(pair[1], "UTF-8") : "";
                params.put(key, value);
            } catch (UnsupportedEncodingException e) {
                LOGGER.log(Level.WARNING, "Failed to decode query parameter", e);
            }
        }

        return params;
    }

    /**
     * GET /api/v1/mods - List all mods with pagination and filtering
     */
    private class ModsListHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());

                int limit = Integer.parseInt(params.getOrDefault("limit", "20"));
                int offset = Integer.parseInt(params.getOrDefault("offset", "0"));
                String category = params.get("category");
                String sortBy = params.getOrDefault("sort", "downloads");

                limit = Math.min(limit, 100); // Cap at 100

                List<Map<String, Object>> mods = database.listMods(limit, offset, category, sortBy);
                int total = database.countMods(category);

                StringBuilder json = new StringBuilder();
                json.append("{\"total\": ").append(total);
                json.append(", \"limit\": ").append(limit);
                json.append(", \"offset\": ").append(offset);
                json.append(", \"mods\": [");

                for (int i = 0; i < mods.size(); i++) {
                    if (i > 0) json.append(", ");
                    json.append(modToJson(mods.get(i)));
                }

                json.append("]}");

                sendJsonResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error listing mods", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * GET /api/v1/mods/{modId} - Get detailed mod information
     */
    private class ModDetailsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                String path = exchange.getRequestURI().getPath();
                String modId = path.substring(path.lastIndexOf('/') + 1);

                Map<String, Object> mod = database.getMod(modId);

                if (mod == null) {
                    sendError(exchange, 404, "Mod not found");
                    return;
                }

                // Get ratings
                List<Map<String, Object>> ratings = database.getRatings(modId);

                StringBuilder json = new StringBuilder();
                json.append(modToJson(mod));

                // Insert ratings before closing brace
                json.setLength(json.length() - 1); // Remove closing }
                json.append(", \"ratings\": [");

                for (int i = 0; i < ratings.size(); i++) {
                    if (i > 0) json.append(", ");
                    json.append(ratingToJson(ratings.get(i)));
                }

                json.append("]}");

                sendJsonResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error getting mod details", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * POST /api/v1/submit - Submit a new mod (requires API key)
     */
    private class ModSubmitHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                // Get API key from header
                List<String> authHeaders = exchange.getRequestHeaders().get("Authorization");
                if (authHeaders == null || authHeaders.isEmpty()) {
                    sendError(exchange, 401, "API key required");
                    return;
                }

                String apiKey = authHeaders.get(0).replace("Bearer ", "");

                if (!validateApiKey(apiKey)) {
                    sendError(exchange, 403, "Invalid API key");
                    return;
                }

                // Read uploaded file
                byte[] data = exchange.getRequestBody().readAllBytes();

                if (data.length > maxUploadSize) {
                    sendError(exchange, 413, "File too large (max " + (maxUploadSize / 1024 / 1024) + "MB)");
                    return;
                }

                // Save to temporary file
                File tempFile = File.createTempFile("mod-upload-", ".zip");
                Files.write(tempFile.toPath(), data);

                // Validate mod
                ModSubmissionValidator.ValidationResult result = validator.validateModPackage(tempFile);

                if (!result.isValid()) {
                    tempFile.delete();
                    sendError(exchange, 400, "Validation failed: " + result.getErrorMessage());
                    return;
                }

                // Move to permanent storage
                String modId = result.getModId();
                String version = result.getVersion();
                File finalFile = new File(uploadDirectory, modId + "-" + version + ".zip");
                Files.move(tempFile.toPath(), finalFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

                // Add to database
                String userId = database.getUserIdFromApiKey(apiKey);
                database.addMod(modId, result.getModName(), userId, version,
                               result.getDescription(), result.getCategory(), finalFile.getAbsolutePath());

                String json = String.format("{\"success\": true, \"modId\": \"%s\", \"version\": \"%s\"}",
                                           escapeJson(modId), escapeJson(version));
                sendJsonResponse(exchange, 201, json);

                LOGGER.info("Mod submitted successfully: " + modId + " v" + version);

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error submitting mod", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * POST /api/v1/rate - Submit a rating for a mod
     */
    private class ModRateHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"POST".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                // Parse request body
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> params = parseQuery(body);

                String modId = params.get("modId");
                String scoreStr = params.get("score");
                String review = params.get("review");
                String userId = params.getOrDefault("userId", "anonymous");

                if (modId == null || scoreStr == null) {
                    sendError(exchange, 400, "Missing required parameters");
                    return;
                }

                int score = Integer.parseInt(scoreStr);
                if (score < 1 || score > 5) {
                    sendError(exchange, 400, "Score must be between 1 and 5");
                    return;
                }

                database.addRating(modId, userId, score, review);

                String json = "{\"success\": true}";
                sendJsonResponse(exchange, 201, json);

            } catch (NumberFormatException e) {
                sendError(exchange, 400, "Invalid score value");
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error submitting rating", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * POST /api/v1/download - Track mod download and return file
     */
    private class ModDownloadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
                String modId = params.get("modId");
                String version = params.get("version");

                if (modId == null) {
                    sendError(exchange, 400, "Missing modId parameter");
                    return;
                }

                Map<String, Object> mod = database.getMod(modId);

                if (mod == null) {
                    sendError(exchange, 404, "Mod not found");
                    return;
                }

                String filePath = (String) mod.get("filePath");
                File modFile = new File(filePath);

                if (!modFile.exists()) {
                    sendError(exchange, 404, "Mod file not found");
                    return;
                }

                // Record download
                database.recordDownload(modId, version != null ? version : (String) mod.get("version"));

                // Send file
                exchange.getResponseHeaders().set("Content-Type", "application/zip");
                exchange.getResponseHeaders().set("Content-Disposition",
                                                  "attachment; filename=\"" + modId + ".zip\"");
                exchange.sendResponseHeaders(200, modFile.length());

                try (OutputStream os = exchange.getResponseBody();
                     FileInputStream fis = new FileInputStream(modFile)) {

                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, bytesRead);
                    }
                }

                LOGGER.info("Mod downloaded: " + modId);

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error downloading mod", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * GET /api/v1/statistics - Get marketplace statistics
     */
    private class StatisticsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                Map<String, Object> stats = statistics.getStatistics();

                StringBuilder json = new StringBuilder("{");
                boolean first = true;

                for (Map.Entry<String, Object> entry : stats.entrySet()) {
                    if (!first) json.append(", ");
                    first = false;

                    json.append("\"").append(escapeJson(entry.getKey())).append("\": ");

                    if (entry.getValue() instanceof String) {
                        json.append("\"").append(escapeJson((String) entry.getValue())).append("\"");
                    } else {
                        json.append(entry.getValue());
                    }
                }

                json.append("}");

                sendJsonResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error getting statistics", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * GET /api/v1/search - Search mods by query
     */
    private class SearchHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String ip = getClientIP(exchange);

            if (!checkRateLimit(ip)) {
                sendError(exchange, 429, "Rate limit exceeded");
                return;
            }

            if (!"GET".equals(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed");
                return;
            }

            try {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
                String query = params.get("q");
                String category = params.get("category");
                int limit = Integer.parseInt(params.getOrDefault("limit", "20"));
                int offset = Integer.parseInt(params.getOrDefault("offset", "0"));

                if (query == null || query.isEmpty()) {
                    sendError(exchange, 400, "Missing search query");
                    return;
                }

                List<Map<String, Object>> results = database.searchMods(query, category, limit, offset);

                StringBuilder json = new StringBuilder("{\"results\": [");

                for (int i = 0; i < results.size(); i++) {
                    if (i > 0) json.append(", ");
                    json.append(modToJson(results.get(i)));
                }

                json.append("]}");

                sendJsonResponse(exchange, 200, json.toString());

            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error searching mods", e);
                sendError(exchange, 500, "Internal server error");
            }
        }
    }

    /**
     * GET /health - Health check endpoint
     */
    private class HealthCheckHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String json = "{\"status\": \"healthy\", \"timestamp\": " + System.currentTimeMillis() + "}";
            sendJsonResponse(exchange, 200, json);
        }
    }

    /**
     * Converts mod data to JSON string.
     */
    private String modToJson(Map<String, Object> mod) {
        StringBuilder json = new StringBuilder("{");

        json.append("\"id\": \"").append(escapeJson((String) mod.get("id"))).append("\", ");
        json.append("\"name\": \"").append(escapeJson((String) mod.get("name"))).append("\", ");
        json.append("\"author\": \"").append(escapeJson((String) mod.get("author"))).append("\", ");
        json.append("\"version\": \"").append(escapeJson((String) mod.get("version"))).append("\", ");
        json.append("\"description\": \"").append(escapeJson((String) mod.get("description"))).append("\", ");
        json.append("\"category\": \"").append(escapeJson((String) mod.get("category"))).append("\", ");
        json.append("\"downloads\": ").append(mod.get("downloads")).append(", ");
        json.append("\"rating\": ").append(mod.get("rating")).append(", ");
        json.append("\"createdAt\": ").append(mod.get("createdAt"));

        json.append("}");

        return json.toString();
    }

    /**
     * Converts rating data to JSON string.
     */
    private String ratingToJson(Map<String, Object> rating) {
        StringBuilder json = new StringBuilder("{");

        json.append("\"userId\": \"").append(escapeJson((String) rating.get("userId"))).append("\", ");
        json.append("\"score\": ").append(rating.get("score")).append(", ");
        json.append("\"review\": \"").append(escapeJson((String) rating.getOrDefault("review", ""))).append("\", ");
        json.append("\"date\": ").append(rating.get("date"));

        json.append("}");

        return json.toString();
    }

    /**
     * Main method for standalone server execution.
     */
    public static void main(String[] args) {
        try {
            String configPath = args.length > 0 ? args[0] : "marketplace-config.properties";

            MarketplaceServer server = new MarketplaceServer(configPath);
            server.start();

            System.out.println("Marketplace server running. Press Ctrl+C to stop.");

            // Shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down marketplace server...");
                server.stop();
            }));

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to start marketplace server", e);
            System.exit(1);
        }
    }
}
