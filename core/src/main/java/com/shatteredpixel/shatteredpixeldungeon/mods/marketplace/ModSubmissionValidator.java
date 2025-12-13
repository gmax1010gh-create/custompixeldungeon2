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

import java.io.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Validates mod submissions before accepting them into the marketplace.
 *
 * Validation includes:
 * - ZIP structure verification
 * - metadata.json validity and completeness
 * - Mod name uniqueness
 * - File size limits
 * - Semantic versioning compliance
 * - Basic malware pattern scanning
 * - Mod loading test
 * - Dependency validation
 */
public class ModSubmissionValidator {

    private static final Logger LOGGER = Logger.getLogger(ModSubmissionValidator.class.getName());

    // Maximum file sizes
    private static final long MAX_ZIP_SIZE = 100 * 1024 * 1024; // 100 MB
    private static final long MAX_METADATA_SIZE = 100 * 1024; // 100 KB
    private static final long MAX_INDIVIDUAL_FILE = 50 * 1024 * 1024; // 50 MB

    // Required metadata fields
    private static final String[] REQUIRED_FIELDS = {
        "id", "name", "version", "author", "description"
    };

    // Valid categories
    private static final Set<String> VALID_CATEGORIES = new HashSet<>(Arrays.asList(
        "utility", "balance", "content", "cosmetic", "ui", "audio", "integration"
    ));

    // Semantic versioning pattern
    private static final Pattern VERSION_PATTERN = Pattern.compile(
        "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$"
    );

    // Suspicious patterns (basic malware detection)
    private static final List<Pattern> MALWARE_PATTERNS = Arrays.asList(
        Pattern.compile("Runtime\\.getRuntime\\(\\)\\.exec", Pattern.CASE_INSENSITIVE),
        Pattern.compile("ProcessBuilder", Pattern.CASE_INSENSITIVE),
        Pattern.compile("System\\.exit", Pattern.CASE_INSENSITIVE),
        Pattern.compile("File.*delete", Pattern.CASE_INSENSITIVE),
        Pattern.compile("FileOutputStream.*\\/etc\\/", Pattern.CASE_INSENSITIVE),
        Pattern.compile("Socket.*connect", Pattern.CASE_INSENSITIVE)
    );

    private final boolean malwareScanEnabled;
    private final Set<String> existingModIds;

    /**
     * Validation result containing success status and extracted information.
     */
    public static class ValidationResult {
        private boolean valid;
        private String errorMessage;
        private String modId;
        private String modName;
        private String version;
        private String description;
        private String category;
        private List<String> dependencies;
        private List<String> warnings;

        public ValidationResult() {
            this.valid = true;
            this.warnings = new ArrayList<>();
            this.dependencies = new ArrayList<>();
        }

        public boolean isValid() {
            return valid;
        }

        public void setValid(boolean valid) {
            this.valid = valid;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public String getModId() {
            return modId;
        }

        public void setModId(String modId) {
            this.modId = modId;
        }

        public String getModName() {
            return modName;
        }

        public void setModName(String modName) {
            this.modName = modName;
        }

        public String getVersion() {
            return version;
        }

        public void setVersion(String version) {
            this.version = version;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public List<String> getDependencies() {
            return dependencies;
        }

        public void addDependency(String dependency) {
            this.dependencies.add(dependency);
        }

        public List<String> getWarnings() {
            return warnings;
        }

        public void addWarning(String warning) {
            this.warnings.add(warning);
        }
    }

    /**
     * Constructs a new validator.
     *
     * @param malwareScanEnabled Whether to perform malware scanning
     */
    public ModSubmissionValidator(boolean malwareScanEnabled) {
        this.malwareScanEnabled = malwareScanEnabled;
        this.existingModIds = new HashSet<>();
    }

    /**
     * Updates the set of existing mod IDs for uniqueness checking.
     *
     * @param modIds Set of existing mod IDs
     */
    public void setExistingModIds(Set<String> modIds) {
        this.existingModIds.clear();
        if (modIds != null) {
            this.existingModIds.addAll(modIds);
        }
    }

    /**
     * Validates a mod package completely.
     *
     * @param zipFile The mod ZIP file to validate
     * @return ValidationResult containing success status and extracted information
     */
    public ValidationResult validateModPackage(File zipFile) {
        ValidationResult result = new ValidationResult();

        try {
            // Check file exists and is readable
            if (!zipFile.exists() || !zipFile.canRead()) {
                result.setValid(false);
                result.setErrorMessage("File does not exist or is not readable");
                return result;
            }

            // Check file size
            if (zipFile.length() > MAX_ZIP_SIZE) {
                result.setValid(false);
                result.setErrorMessage("File too large (max " + (MAX_ZIP_SIZE / 1024 / 1024) + "MB)");
                return result;
            }

            // Open and validate ZIP structure
            try (ZipFile zip = new ZipFile(zipFile)) {
                if (!checkZipStructure(zip, result)) {
                    return result;
                }

                // Validate metadata.json
                if (!validateMetadata(zip, result)) {
                    return result;
                }

                // Check mod ID uniqueness
                if (existingModIds.contains(result.getModId())) {
                    result.setValid(false);
                    result.setErrorMessage("Mod ID already exists: " + result.getModId());
                    return result;
                }

                // Perform malware scan if enabled
                if (malwareScanEnabled) {
                    if (!scanForMalware(zip, result)) {
                        return result;
                    }
                }

                // Test mod loading (basic check)
                if (!testModLoading(zip, result)) {
                    return result;
                }
            }

            LOGGER.info("Mod validation successful: " + result.getModId());

        } catch (IOException e) {
            result.setValid(false);
            result.setErrorMessage("Failed to read ZIP file: " + e.getMessage());
            LOGGER.log(Level.WARNING, "Validation error", e);
        } catch (Exception e) {
            result.setValid(false);
            result.setErrorMessage("Unexpected error: " + e.getMessage());
            LOGGER.log(Level.SEVERE, "Validation error", e);
        }

        return result;
    }

    /**
     * Checks that the ZIP file has the correct structure.
     */
    private boolean checkZipStructure(ZipFile zip, ValidationResult result) {
        try {
            // Must have metadata.json at root
            ZipEntry metadataEntry = zip.getEntry("metadata.json");
            if (metadataEntry == null) {
                result.setValid(false);
                result.setErrorMessage("Missing metadata.json at root of ZIP");
                return false;
            }

            if (metadataEntry.getSize() > MAX_METADATA_SIZE) {
                result.setValid(false);
                result.setErrorMessage("metadata.json too large (max " + (MAX_METADATA_SIZE / 1024) + "KB)");
                return false;
            }

            // Check for suspicious file paths (directory traversal)
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();

                // Check for directory traversal
                if (name.contains("..") || name.startsWith("/")) {
                    result.setValid(false);
                    result.setErrorMessage("Invalid file path in ZIP: " + name);
                    return false;
                }

                // Check individual file size
                if (entry.getSize() > MAX_INDIVIDUAL_FILE) {
                    result.addWarning("Large file detected: " + name + " (" + (entry.getSize() / 1024 / 1024) + "MB)");
                }
            }

            return true;

        } catch (Exception e) {
            result.setValid(false);
            result.setErrorMessage("Failed to check ZIP structure: " + e.getMessage());
            return false;
        }
    }

    /**
     * Validates the metadata.json file.
     */
    private boolean validateMetadata(ZipFile zip, ValidationResult result) {
        try {
            ZipEntry metadataEntry = zip.getEntry("metadata.json");
            if (metadataEntry == null) {
                result.setValid(false);
                result.setErrorMessage("Missing metadata.json");
                return false;
            }

            // Read metadata
            String json;
            try (InputStream is = zip.getInputStream(metadataEntry);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                json = sb.toString();
            }

            // Parse JSON manually (simple parser for basic validation)
            Map<String, String> metadata = parseSimpleJson(json);

            // Check required fields
            for (String field : REQUIRED_FIELDS) {
                if (!metadata.containsKey(field) || metadata.get(field).isEmpty()) {
                    result.setValid(false);
                    result.setErrorMessage("Missing or empty required field: " + field);
                    return false;
                }
            }

            // Extract values
            result.setModId(metadata.get("id"));
            result.setModName(metadata.get("name"));
            result.setVersion(metadata.get("version"));
            result.setDescription(metadata.get("description"));
            result.setCategory(metadata.getOrDefault("category", "utility"));

            // Validate mod ID format (alphanumeric, hyphens, underscores)
            if (!result.getModId().matches("^[a-zA-Z0-9_-]+$")) {
                result.setValid(false);
                result.setErrorMessage("Invalid mod ID format (use only alphanumeric, hyphens, underscores)");
                return false;
            }

            // Validate version format
            if (!VERSION_PATTERN.matcher(result.getVersion()).matches()) {
                result.setValid(false);
                result.setErrorMessage("Invalid version format (use semantic versioning: X.Y.Z)");
                return false;
            }

            // Validate category
            if (!VALID_CATEGORIES.contains(result.getCategory().toLowerCase())) {
                result.addWarning("Unknown category: " + result.getCategory());
            }

            // Extract dependencies if present
            String deps = metadata.get("dependencies");
            if (deps != null && !deps.isEmpty()) {
                // Simple comma-separated parsing
                for (String dep : deps.split(",")) {
                    result.addDependency(dep.trim());
                }
            }

            return true;

        } catch (Exception e) {
            result.setValid(false);
            result.setErrorMessage("Failed to validate metadata: " + e.getMessage());
            return false;
        }
    }

    /**
     * Simple JSON parser for basic key-value extraction.
     * Not a full JSON parser, but sufficient for metadata validation.
     */
    private Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();

        // Remove outer braces and whitespace
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);

        // Split by commas (simple approach, doesn't handle nested objects)
        String[] pairs = json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)"); // Split on commas outside quotes

        for (String pair : pairs) {
            pair = pair.trim();
            int colonIndex = pair.indexOf(":");
            if (colonIndex > 0) {
                String key = pair.substring(0, colonIndex).trim();
                String value = pair.substring(colonIndex + 1).trim();

                // Remove quotes
                key = key.replace("\"", "");
                value = value.replace("\"", "");

                map.put(key, value);
            }
        }

        return map;
    }

    /**
     * Scans ZIP contents for basic malware patterns.
     */
    private boolean scanForMalware(ZipFile zip, ValidationResult result) {
        try {
            Enumeration<? extends ZipEntry> entries = zip.entries();

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();

                // Only scan text files (Java, Lua, JSON, etc.)
                String name = entry.getName().toLowerCase();
                if (!name.endsWith(".java") && !name.endsWith(".lua") &&
                    !name.endsWith(".json") && !name.endsWith(".txt")) {
                    continue;
                }

                // Read file content
                String content;
                try (InputStream is = zip.getInputStream(entry);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

                    StringBuilder sb = new StringBuilder();
                    String line;
                    int lineCount = 0;
                    while ((line = reader.readLine()) != null && lineCount++ < 10000) { // Limit lines read
                        sb.append(line).append("\n");
                    }
                    content = sb.toString();
                }

                // Check for malware patterns
                for (Pattern pattern : MALWARE_PATTERNS) {
                    if (pattern.matcher(content).find()) {
                        result.setValid(false);
                        result.setErrorMessage("Suspicious code pattern detected in " + entry.getName());
                        return false;
                    }
                }
            }

            return true;

        } catch (Exception e) {
            result.setValid(false);
            result.setErrorMessage("Malware scan failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Tests that the mod can be loaded (basic check).
     */
    private boolean testModLoading(ZipFile zip, ValidationResult result) {
        try {
            // Check that all dependencies are present (if specified)
            for (String dependency : result.getDependencies()) {
                // In a real implementation, this would check against the database
                // For now, just add a warning
                result.addWarning("Dependency " + dependency + " will be validated at runtime");
            }

            // Check for common required files based on category
            if (result.getCategory().equals("content")) {
                // Content mods should have scripts or data files
                boolean hasContent = false;

                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName().toLowerCase();

                    if (name.endsWith(".lua") || name.endsWith(".json") ||
                        name.contains("/data/") || name.contains("/scripts/")) {
                        hasContent = true;
                        break;
                    }
                }

                if (!hasContent) {
                    result.addWarning("Content mod has no script or data files");
                }
            }

            return true;

        } catch (Exception e) {
            result.setValid(false);
            result.setErrorMessage("Mod loading test failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Generates a validation report.
     */
    public String generateReport(ValidationResult result) {
        StringBuilder report = new StringBuilder();

        report.append("=== Mod Validation Report ===\n\n");

        if (result.isValid()) {
            report.append("Status: PASSED\n\n");
            report.append("Mod ID: ").append(result.getModId()).append("\n");
            report.append("Name: ").append(result.getModName()).append("\n");
            report.append("Version: ").append(result.getVersion()).append("\n");
            report.append("Category: ").append(result.getCategory()).append("\n");
            report.append("Description: ").append(result.getDescription()).append("\n");

            if (!result.getDependencies().isEmpty()) {
                report.append("\nDependencies:\n");
                for (String dep : result.getDependencies()) {
                    report.append("  - ").append(dep).append("\n");
                }
            }

            if (!result.getWarnings().isEmpty()) {
                report.append("\nWarnings:\n");
                for (String warning : result.getWarnings()) {
                    report.append("  - ").append(warning).append("\n");
                }
            }
        } else {
            report.append("Status: FAILED\n\n");
            report.append("Error: ").append(result.getErrorMessage()).append("\n");
        }

        return report.toString();
    }
}
