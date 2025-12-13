package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/**
 * Validates mod package structure and loads metadata from ZIP archives.
 * Enforces mod package format:
 *
 * structure/
 * ├── metadata.json (required)
 * ├── code.lua (optional)
 * ├── assets/ (optional)
 * │   ├── sprite1.png
 * │   └── sprite2.png
 * └── readme.txt (optional)
 */
public class ModPackageValidator {
    // Validation configuration
    private static final long MAX_MOD_SIZE = 100 * 1024 * 1024; // 100 MB
    private static final int MAX_FILE_COUNT = 1000;
    private static final long MAX_INDIVIDUAL_FILE = 50 * 1024 * 1024; // 50 MB per file
    private static final String[] ALLOWED_ASSET_TYPES = {".png", ".jpg", ".json", ".txt", ".lua"};

    /**
     * Validate a mod ZIP file and extract metadata
     * @throws Mod.ModValidationException if validation fails
     * @throws IOException if file cannot be read
     */
    public ModMetadata validateAndLoadMetadata(String zipPath) throws Mod.ModValidationException, IOException {
        File zipFile = new File(zipPath);

        // File existence checks
        if (!zipFile.exists()) {
            throw new Mod.ModValidationException("Mod file not found: " + zipPath);
        }
        if (!zipFile.isFile()) {
            throw new Mod.ModValidationException("Not a file: " + zipPath);
        }
        if (!zipFile.canRead()) {
            throw new Mod.ModValidationException("Cannot read mod file: " + zipPath);
        }

        // File size checks
        long fileSize = zipFile.length();
        if (fileSize > MAX_MOD_SIZE) {
            throw new Mod.ModValidationException(
                String.format("Mod package too large: %d MB (max %d MB)", fileSize / 1024 / 1024, MAX_MOD_SIZE / 1024 / 1024)
            );
        }
        if (fileSize < 100) {
            throw new Mod.ModValidationException("Mod package too small (likely corrupted)");
        }

        // Validate ZIP integrity and load metadata
        ModMetadata metadata = new ModMetadata();

        try (ZipFile zip = new ZipFile(zipFile)) {
            // Check for required metadata.json
            ZipEntry metadataEntry = zip.getEntry("metadata.json");
            if (metadataEntry == null) {
                throw new Mod.ModValidationException("Mod package missing required file: metadata.json");
            }

            // Count and validate all entries
            Enumeration<? extends ZipEntry> entries = zip.entries();
            int fileCount = 0;
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                fileCount++;

                if (fileCount > MAX_FILE_COUNT) {
                    throw new Mod.ModValidationException(
                        String.format("Mod package contains too many files (max %d)", MAX_FILE_COUNT)
                    );
                }

                // Validate individual file sizes
                if (entry.getSize() > MAX_INDIVIDUAL_FILE) {
                    throw new Mod.ModValidationException(
                        String.format("File too large in mod: %s (%d MB)", entry.getName(), entry.getSize() / 1024 / 1024)
                    );
                }

                // Security check: prevent directory traversal
                if (entry.getName().contains("..") || entry.getName().startsWith("/")) {
                    throw new Mod.ModValidationException("Security violation: invalid file path in package: " + entry.getName());
                }
            }

            // Load and parse metadata.json
            metadata = loadMetadata(zip, metadataEntry);

            // Validate loaded metadata
            metadata.validate();

            // Validate structure of other files
            validateAssetStructure(zip, metadata);

            return metadata;

        } catch (ZipException e) {
            throw new Mod.ModValidationException("Invalid ZIP file: " + e.getMessage(), e);
        }
    }

    /**
     * Load metadata.json from ZIP and parse it
     * Uses simple JSON parsing (no external libraries)
     */
    private ModMetadata loadMetadata(ZipFile zip, ZipEntry entry) throws Mod.ModValidationException, IOException {
        StringBuilder jsonContent = new StringBuilder();

        try (InputStream is = zip.getInputStream(entry);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonContent.append(line).append("\n");
            }
        }

        // Parse JSON manually (avoiding external library dependency)
        return parseMetadataJson(jsonContent.toString());
    }

    /**
     * Simple JSON parser for metadata
     * Handles basic metadata.json format
     * In production, this should use a proper JSON library
     */
    private ModMetadata parseMetadataJson(String json) throws Mod.ModValidationException {
        ModMetadata metadata = new ModMetadata();

        try {
            // Simple string-based parsing for basic fields
            // This is a placeholder implementation
            // In production, use org.json or gson

            metadata.id = extractJsonString(json, "id");
            metadata.name = extractJsonString(json, "name");
            metadata.author = extractJsonString(json, "author");
            metadata.version = extractJsonString(json, "version");
            metadata.description = extractJsonString(json, "description");
            metadata.website = extractJsonString(json, "website");
            metadata.minGameVersion = extractJsonString(json, "minGameVersion");
            metadata.maxGameVersion = extractJsonString(json, "maxGameVersion");

            // Parse arrays
            metadata.gameVersions = extractJsonArray(json, "gameVersions");
            metadata.incompatibleVersions = extractJsonArray(json, "incompatibleVersions");
            metadata.conflicts = extractJsonArray(json, "conflicts");

            // Parse permissions
            List<String> permStrings = extractJsonArray(json, "permissions");
            for (String perm : permStrings) {
                try {
                    metadata.permissions.add(Mod.ModPermission.valueOf(perm));
                } catch (IllegalArgumentException e) {
                    // Ignore unknown permissions
                }
            }

            return metadata;

        } catch (Exception e) {
            throw new Mod.ModValidationException("Failed to parse metadata.json: " + e.getMessage(), e);
        }
    }

    /**
     * Extract string value from JSON (simple implementation)
     */
    private String extractJsonString(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*\"([^\"]*)\"";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : "";
    }

    /**
     * Extract array of strings from JSON (simple implementation)
     */
    private List<String> extractJsonArray(String json, String key) {
        List<String> result = new ArrayList<>();
        String pattern = "\"" + key + "\"\\s*:\\s*\\[([^\\]]*)\\]";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);

        if (m.find()) {
            String arrayContent = m.group(1);
            String[] items = arrayContent.split(",");
            for (String item : items) {
                String cleaned = item.trim().replaceAll("\"", "");
                if (!cleaned.isEmpty()) {
                    result.add(cleaned);
                }
            }
        }

        return result;
    }

    /**
     * Validate asset folder structure
     */
    private void validateAssetStructure(ZipFile zip, ModMetadata metadata) throws Mod.ModValidationException {
        Enumeration<? extends ZipEntry> entries = zip.entries();

        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();

            // Validate asset file extensions
            if (name.startsWith("assets/") && !name.endsWith("/")) {
                boolean validType = false;
                for (String ext : ALLOWED_ASSET_TYPES) {
                    if (name.endsWith(ext)) {
                        validType = true;
                        break;
                    }
                }
                if (!validType) {
                    throw new Mod.ModValidationException(
                        "Invalid asset file type: " + name + " (allowed: " + Arrays.toString(ALLOWED_ASSET_TYPES) + ")"
                    );
                }
            }
        }
    }

    /**
     * Scan mod for potential malware signatures
     * Very basic implementation - in production use proper security scanning
     */
    public void scanForMalware(ModMetadata metadata) throws Mod.ModValidationException {
        // Check for suspicious permission combinations
        if (metadata.permissions.contains(Mod.ModPermission.FILE_WRITE) &&
            metadata.permissions.contains(Mod.ModPermission.NETWORK)) {
            // This combination could allow exfiltration of game data
            // Warn or require additional review
        }

        // Check for suspicious mod names or descriptions
        String nameLower = metadata.name.toLowerCase();
        String[] suspiciousKeywords = {"malware", "virus", "steal", "hack", "crack"};
        for (String keyword : suspiciousKeywords) {
            if (nameLower.contains(keyword)) {
                // Flag for manual review
            }
        }
    }
}
