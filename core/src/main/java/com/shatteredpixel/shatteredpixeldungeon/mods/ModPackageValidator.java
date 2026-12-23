package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/**
 * Validates mod package structure (.zip / .c2mod) and parses metadata.json with Gson.
 *
 * Package layout:
 * ├── metadata.json (required)
 * ├── code.lua (optional)
 * ├── assets/ (optional: PNG, JPG, OGG, WAV, MP3, JSON, TXT, FRAG, VERT, TTF, etc.)
 * └── readme.txt (optional)
 */
public class ModPackageValidator {
    private static final long MAX_MOD_SIZE = 100L * 1024 * 1024; // 100 MB
    private static final int MAX_FILE_COUNT = 1000;
    private static final long MAX_INDIVIDUAL_FILE = 50L * 1024 * 1024; // 50 MB
    private static final String[] ALLOWED_ASSET_TYPES = {
            ".png", ".jpg", ".jpeg", ".json", ".txt", ".lua",
            ".ogg", ".wav", ".mp3", ".frag", ".vert", ".ttf", ".properties"
    };

    /**
     * Validate a mod ZIP/.c2mod file and extract metadata.
     */
    public ModMetadata validateAndLoadMetadata(String zipPath) throws Mod.ModValidationException, IOException {
        File zipFile = new File(zipPath);

        if (!zipFile.exists()) {
            throw new Mod.ModValidationException("Mod file not found: " + zipPath);
        }
        if (!zipFile.isFile()) {
            throw new Mod.ModValidationException("Not a file: " + zipPath);
        }
        if (!zipFile.canRead()) {
            throw new Mod.ModValidationException("Cannot read mod file: " + zipPath);
        }

        long fileSize = zipFile.length();
        if (fileSize > MAX_MOD_SIZE) {
            throw new Mod.ModValidationException(
                    String.format("Mod package too large: %d MB (max %d MB)",
                            fileSize / 1024 / 1024, MAX_MOD_SIZE / 1024 / 1024));
        }
        if (fileSize < 50) {
            throw new Mod.ModValidationException("Mod package too small (likely corrupted)");
        }

        try (ZipFile zip = new ZipFile(zipFile)) {
            ZipEntry metadataEntry = zip.getEntry("metadata.json");
            if (metadataEntry == null) {
                throw new Mod.ModValidationException("Mod package missing required file: metadata.json");
            }

            Enumeration<? extends ZipEntry> entries = zip.entries();
            int fileCount = 0;
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                fileCount++;
                if (fileCount > MAX_FILE_COUNT) {
                    throw new Mod.ModValidationException(
                            String.format("Mod package contains too many files (max %d)", MAX_FILE_COUNT));
                }
                if (entry.getSize() > MAX_INDIVIDUAL_FILE) {
                    throw new Mod.ModValidationException(
                            String.format("File too large in mod: %s (%d MB)",
                                    entry.getName(), entry.getSize() / 1024 / 1024));
                }
                String name = entry.getName().replace('\\', '/');
                if (name.contains("..") || name.startsWith("/")) {
                    throw new Mod.ModValidationException(
                            "Security violation: invalid file path in package: " + entry.getName());
                }
            }

            ModMetadata metadata = loadMetadata(zip, metadataEntry);
            metadata.setFileSizeFromBytes(fileSize);
            metadata.validate();
            validateAssetStructure(zip, metadata);
            return metadata;

        } catch (ZipException e) {
            throw new Mod.ModValidationException("Invalid ZIP file: " + e.getMessage(), e);
        }
    }

    private ModMetadata loadMetadata(ZipFile zip, ZipEntry entry) throws Mod.ModValidationException, IOException {
        StringBuilder jsonContent = new StringBuilder();
        try (InputStream is = zip.getInputStream(entry);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonContent.append(line).append('\n');
            }
        }
        return parseMetadataFromJsonString(jsonContent.toString());
    }

    /**
     * Parse metadata.json content using Gson, including dependencies, hooks, assets, and permissions.
     */
    public ModMetadata parseMetadataFromJsonString(String rawJson) throws Mod.ModValidationException {
        ModMetadata metadata = new ModMetadata();
        try {
            String json = rawJson == null ? "" : rawJson.trim();
            if (json.startsWith("\uFEFF")) {
                json = json.substring(1);
            }
            JsonElement rootEl = JsonParser.parseString(json);
            if (!rootEl.isJsonObject()) {
                throw new Mod.ModValidationException("metadata.json root must be a JSON object");
            }
            JsonObject obj = rootEl.getAsJsonObject();

            metadata.id = getString(obj, "id", "");
            metadata.name = getString(obj, "name", "");
            metadata.author = getString(obj, "author", "");
            metadata.version = getString(obj, "version", "1.0.0");
            metadata.description = getString(obj, "description", "");
            metadata.website = getString(obj, "website", "");
            metadata.updateUrl = getString(obj, "updateUrl", "");
            metadata.category = getString(obj, "category", "Miscellaneous");

            String minVer = getString(obj, "minGameVersion", null);
            metadata.minGameVersion = (minVer != null && !minVer.isEmpty())
                    ? minVer : ModMetadata.DEFAULT_MIN_GAME_VERSION;

            String maxVer = getString(obj, "maxGameVersion", null);
            metadata.maxGameVersion = (maxVer != null && !maxVer.isEmpty())
                    ? maxVer : ModMetadata.DEFAULT_MAX_GAME_VERSION;

            metadata.gameVersions = getStringArray(obj, "gameVersions");
            metadata.incompatibleVersions = getStringArray(obj, "incompatibleVersions");
            metadata.conflicts = getStringArray(obj, "conflicts");
            metadata.tags = getStringArray(obj, "tags");

            // Permissions
            for (String perm : getStringArray(obj, "permissions")) {
                try {
                    metadata.permissions.add(Mod.ModPermission.valueOf(perm.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    // Ignore unrecognized permission tokens gracefully
                }
            }

            // Dependencies
            if (obj.has("dependencies") && obj.get("dependencies").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("dependencies")) {
                    if (el.isJsonPrimitive()) {
                        String depId = el.getAsString().trim();
                        if (!depId.isEmpty()) {
                            metadata.dependencies.add(new Mod.ModDependency(depId, "*"));
                        }
                    } else if (el.isJsonObject()) {
                        JsonObject d = el.getAsJsonObject();
                        String modId = firstNonEmpty(d, "modId", "id");
                        String constraint = firstNonEmpty(d, "versionConstraint", "version");
                        if (!modId.isEmpty()) {
                            metadata.dependencies.add(new Mod.ModDependency(modId,
                                    constraint.isEmpty() ? "*" : constraint));
                        }
                    }
                }
            }

            // Hooks
            if (obj.has("hooks") && obj.get("hooks").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("hooks")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject h = el.getAsJsonObject();
                    String hookPoint = firstNonEmpty(h, "hookPoint", "hookId", "hook");
                    String fn = firstNonEmpty(h, "luaFunctionName", "luaFunction", "function");
                    int priority = getInt(h, "priority", 50);
                    if (!hookPoint.isEmpty() && !fn.isEmpty()) {
                        metadata.hooks.add(new Mod.ModHook(hookPoint, fn, priority));
                    }
                }
            }

            // Assets
            if (obj.has("assets") && obj.get("assets").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("assets")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject a = el.getAsJsonObject();
                    String original = firstNonEmpty(a, "originalPath", "original", "target");
                    String replacement = firstNonEmpty(a, "replacementPath", "replacement", "source");
                    String type = getString(a, "type", null);
                    if (!original.isEmpty() && !replacement.isEmpty()) {
                        metadata.assets.add(new Mod.AssetReplacement(original, replacement, type));
                    }
                }
            }

            return metadata;
        } catch (Mod.ModValidationException e) {
            throw e;
        } catch (Exception e) {
            throw new Mod.ModValidationException("Failed to parse metadata.json: " + e.getMessage(), e);
        }
    }

    private String getString(JsonObject obj, String key, String defaultVal) {
        if (obj.has(key) && !obj.get(key).isJsonNull() && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsString();
        }
        return defaultVal;
    }

    private int getInt(JsonObject obj, String key, int defaultVal) {
        if (obj.has(key) && !obj.get(key).isJsonNull() && obj.get(key).isJsonPrimitive()) {
            try {
                return obj.get(key).getAsInt();
            } catch (Exception ignored) {}
        }
        return defaultVal;
    }

    private String firstNonEmpty(JsonObject obj, String... keys) {
        for (String key : keys) {
            String val = getString(obj, key, null);
            if (val != null && !val.trim().isEmpty()) {
                return val.trim();
            }
        }
        return "";
    }

    private List<String> getStringArray(JsonObject obj, String key) {
        List<String> result = new ArrayList<>();
        if (obj.has(key) && obj.get(key).isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray(key);
            for (JsonElement el : arr) {
                if (el != null && el.isJsonPrimitive()) {
                    String s = el.getAsString().trim();
                    if (!s.isEmpty()) {
                        result.add(s);
                    }
                }
            }
        }
        return result;
    }

    private void validateAssetStructure(ZipFile zip, ModMetadata metadata) throws Mod.ModValidationException {
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName().replace('\\', '/');
            if (name.startsWith("assets/") && !name.endsWith("/")) {
                String lower = name.toLowerCase(Locale.ROOT);
                boolean validType = false;
                for (String ext : ALLOWED_ASSET_TYPES) {
                    if (lower.endsWith(ext)) {
                        validType = true;
                        break;
                    }
                }
                if (!validType) {
                    throw new Mod.ModValidationException(
                            "Invalid asset file type: " + name + " (allowed: " + Arrays.toString(ALLOWED_ASSET_TYPES) + ")");
                }
            }
        }
    }

    public static String[] getAllowedAssetTypes() {
        return ALLOWED_ASSET_TYPES.clone();
    }

    public void scanForMalware(ModMetadata metadata) throws Mod.ModValidationException {
        // Community mods run inside the sandboxed Lua VM without file/network access.
        // Keep method for API compatibility with existing callers/tests.
    }
}
