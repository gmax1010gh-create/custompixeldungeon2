package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Platform-safe local file storage for mods on Desktop, Android, and headless tests.
 *
 * Directory layout under {@code mods/}:
 * - installed/  : Installed mod packages (.zip / .c2mod)
 * - active/     : Optional active copies (legacy compatibility)
 * - downloaded/ : Downloaded packages before installation
 * - downloads/  : In-progress / temporary downloads & registry cache
 * - cache/      : Extracted mod contents (cache/<modId>/...)
 * - exports/    : Exported shareable mod .zip packages
 * - backups/    : Backups created before updating a mod
 */
public class ModStorageManager {

    private static final String MODS_BASE_DIR = "mods";
    private static final String INSTALLED_DIR = "installed";
    private static final String DOWNLOADED_DIR = "downloaded";
    private static final String ACTIVE_DIR = "active";
    private static final String CACHE_DIR = "cache";
    private static final String DOWNLOADS_DIR = "downloads";
    private static final String EXPORTS_DIR = "exports";
    private static final String BACKUP_DIR = "backups";

    public static final String MOD_EXTENSION = ".c2mod";
    public static final String MOD_EXTENSION_ZIP = ".zip";
    private static final String PARTIAL_EXTENSION = ".partial";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static ModStorageManager instance;
    private static File overrideBaseDirForTests;

    private File baseDir;
    private File installedDir;
    private File downloadedDir;
    private File activeDir;
    private File cacheDir;
    private File downloadsDir;
    private File exportsDir;
    private File backupDir;

    public static synchronized ModStorageManager getInstance() {
        if (instance == null) {
            instance = new ModStorageManager();
        }
        return instance;
    }

    /**
     * Override base directory for headless unit tests. Pass null to restore default resolution.
     */
    public static synchronized void setBaseDirForTests(File dir) {
        overrideBaseDirForTests = dir;
        instance = null;
    }

    private ModStorageManager() {
        initializeDirectories();
    }

    private File resolveBaseDir() {
        if (overrideBaseDirForTests != null) {
            return overrideBaseDirForTests;
        }
        try {
            if (Gdx.files != null) {
                FileHandle fh = Gdx.files.local(MODS_BASE_DIR);
                if (fh != null) {
                    File f = fh.file();
                    if (f != null) {
                        return f;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Fall through to headless/desktop fallback
        }
        return new File(System.getProperty("java.io.tmpdir"), "cpd2_mods");
    }

    private void initializeDirectories() {
        baseDir = resolveBaseDir();
        installedDir = new File(baseDir, INSTALLED_DIR);
        downloadedDir = new File(baseDir, DOWNLOADED_DIR);
        activeDir = new File(baseDir, ACTIVE_DIR);
        cacheDir = new File(baseDir, CACHE_DIR);
        downloadsDir = new File(baseDir, DOWNLOADS_DIR);
        exportsDir = new File(baseDir, EXPORTS_DIR);
        backupDir = new File(baseDir, BACKUP_DIR);

        ensureDir(baseDir);
        ensureDir(installedDir);
        ensureDir(downloadedDir);
        ensureDir(activeDir);
        ensureDir(cacheDir);
        ensureDir(downloadsDir);
        ensureDir(exportsDir);
        ensureDir(backupDir);
    }

    private void ensureDir(File dir) {
        if (dir != null && !dir.exists()) {
            dir.mkdirs();
        }
    }

    // === PRIMARY DIRECTORY GETTERS ===

    public File getModsDir() {
        ensureDir(baseDir);
        return baseDir;
    }

    public File getBasePath() {
        return getModsDir();
    }

    public File getInstalledModsDir() {
        ensureDir(installedDir);
        return installedDir;
    }

    public File getDownloadedDirectory() {
        ensureDir(downloadedDir);
        return downloadedDir;
    }

    public File getActiveDirectory() {
        ensureDir(activeDir);
        return activeDir;
    }

    public File getCacheDirectory() {
        ensureDir(cacheDir);
        return cacheDir;
    }

    public File getDownloadsDir() {
        ensureDir(downloadsDir);
        return downloadsDir;
    }

    public File getDownloadsDirectory() {
        return getDownloadsDir();
    }

    public File getDownloadDirectory() {
        return getDownloadsDir();
    }

    public File getExportsDir() {
        ensureDir(exportsDir);
        return exportsDir;
    }

    public File getBackupDirectory() {
        ensureDir(backupDir);
        return backupDir;
    }

    public File getExtractedCacheDir(String modId) {
        String safeId = sanitizeId(modId);
        File dir = new File(getCacheDirectory(), safeId);
        ensureDir(dir);
        return dir;
    }

    private String sanitizeId(String modId) {
        if (modId == null || modId.trim().isEmpty()) {
            return "unknown_mod";
        }
        return modId.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    // === PACKAGE EXTRACTION, PACKAGING & HASHING ===

    public static boolean isSupportedPackageName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(MOD_EXTENSION_ZIP) || lower.endsWith(MOD_EXTENSION);
    }

    /**
     * Extract a .zip or .c2mod package into mods/cache/<modId>/ cleanly.
     */
    public File extractModPackage(File zipFile, String modId) throws IOException {
        if (zipFile == null || !zipFile.exists()) {
            throw new FileNotFoundException("Mod package not found: " + zipFile);
        }

        File targetDir = new File(getCacheDirectory(), sanitizeId(modId));
        if (targetDir.exists()) {
            deleteRecursive(targetDir);
        }
        if (!targetDir.mkdirs() && !targetDir.isDirectory()) {
            throw new IOException("Failed to create cache dir: " + targetDir.getAbsolutePath());
        }

        String canonicalTarget = targetDir.getCanonicalPath() + File.separator;

        try (ZipFile zip = new ZipFile(zipFile)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = entry.getName().replace('\\', '/');
                if (entryName.isEmpty() || entryName.startsWith("/") || entryName.contains("..")) {
                    throw new IOException("Invalid zip entry path: " + entry.getName());
                }

                File outFile = new File(targetDir, entryName);
                String canonicalOut = outFile.getCanonicalPath();
                if (!canonicalOut.startsWith(canonicalTarget) && !canonicalOut.equals(targetDir.getCanonicalPath())) {
                    throw new IOException("Zip slip detected: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    ensureDir(outFile);
                } else {
                    File parent = outFile.getParentFile();
                    if (parent != null) ensureDir(parent);
                    try (InputStream in = zip.getInputStream(entry);
                         OutputStream out = new FileOutputStream(outFile)) {
                        copyStream(in, out);
                    }
                }
            }
        }

        return targetDir;
    }

    public boolean deleteExtractedCache(String modId) {
        File targetDir = new File(getCacheDirectory(), sanitizeId(modId));
        return !targetDir.exists() || deleteRecursive(targetDir);
    }

    /**
     * Package an arbitrary mod directory (containing metadata.json, optional code.lua, assets/) into a .zip.
     */
    public File packageModToZip(File sourceDir, File targetZip) throws IOException {
        if (sourceDir == null || !sourceDir.isDirectory()) {
            throw new IOException("Source directory does not exist: " + sourceDir);
        }
        File parent = targetZip.getParentFile();
        if (parent != null) ensureDir(parent);

        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(targetZip)))) {
            zipDirectoryRecursive(sourceDir, sourceDir, zos);
        }
        return targetZip;
    }

    private void zipDirectoryRecursive(File rootDir, File currentDir, ZipOutputStream zos) throws IOException {
        File[] children = currentDir.listFiles();
        if (children == null) return;
        Arrays.sort(children, Comparator.comparing(File::getName));
        for (File child : children) {
            String relPath = rootDir.toURI().relativize(child.toURI()).getPath().replace('\\', '/');
            if (child.isDirectory()) {
                zipDirectoryRecursive(rootDir, child, zos);
            } else {
                ZipEntry entry = new ZipEntry(relPath);
                zos.putNextEntry(entry);
                try (InputStream in = new FileInputStream(child)) {
                    copyStream(in, zos);
                }
                zos.closeEntry();
            }
        }
    }

    /**
     * Package mod metadata, Lua code, and optional asset files into a valid shareable .zip package.
     *
     * @param metadata Mod metadata (must have id, name, version)
     * @param luaCode Optional Lua script stored as code.lua
     * @param assets Optional map of archive path (e.g. "assets/sprites/warrior.png") -> source File
     * @param targetZip Destination .zip file
     */
    public File packageModToZip(ModMetadata metadata, String luaCode, Map<String, File> assets, File targetZip)
            throws IOException {
        if (metadata == null) {
            throw new IOException("ModMetadata cannot be null");
        }
        File parent = targetZip.getParentFile();
        if (parent != null) ensureDir(parent);

        String metadataJson = serializeMetadataToJson(metadata);

        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(targetZip)))) {
            // metadata.json
            zos.putNextEntry(new ZipEntry("metadata.json"));
            zos.write(metadataJson.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            // code.lua (optional)
            if (luaCode != null && !luaCode.trim().isEmpty()) {
                zos.putNextEntry(new ZipEntry("code.lua"));
                zos.write(luaCode.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            // assets/
            if (assets != null && !assets.isEmpty()) {
                Set<String> written = new HashSet<>();
                for (Map.Entry<String, File> entry : assets.entrySet()) {
                    File assetFile = entry.getValue();
                    if (assetFile == null || !assetFile.exists() || !assetFile.isFile()) {
                        continue;
                    }
                    String arcPath = entry.getKey().replace('\\', '/');
                    while (arcPath.startsWith("/")) {
                        arcPath = arcPath.substring(1);
                    }
                    if (!arcPath.startsWith("assets/")) {
                        arcPath = "assets/" + arcPath;
                    }
                    if (written.add(arcPath)) {
                        zos.putNextEntry(new ZipEntry(arcPath));
                        try (InputStream in = new FileInputStream(assetFile)) {
                            copyStream(in, zos);
                        }
                        zos.closeEntry();
                    }
                }
            }
        }

        return targetZip;
    }

    /**
     * Serialize ModMetadata cleanly to metadata.json format compatible with ModPackageValidator.
     */
    public static String serializeMetadataToJson(ModMetadata metadata) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", metadata.id != null ? metadata.id : "");
        obj.addProperty("name", metadata.name != null ? metadata.name : "");
        obj.addProperty("author", metadata.author != null ? metadata.author : "");
        obj.addProperty("version", metadata.version != null ? metadata.version : "1.0.0");
        obj.addProperty("description", metadata.description != null ? metadata.description : "");
        obj.addProperty("category", metadata.category != null ? metadata.category : "Miscellaneous");
        obj.addProperty("website", metadata.website != null ? metadata.website : "");
        obj.addProperty("minGameVersion", metadata.minGameVersion != null ? metadata.minGameVersion : "2.3.0");
        obj.addProperty("maxGameVersion", metadata.maxGameVersion != null ? metadata.maxGameVersion : "4.9.9");

        obj.add("tags", toJsonArray(metadata.tags));
        obj.add("gameVersions", toJsonArray(metadata.gameVersions));
        obj.add("incompatibleVersions", toJsonArray(metadata.incompatibleVersions));
        obj.add("conflicts", toJsonArray(metadata.conflicts));

        JsonArray perms = new JsonArray();
        if (metadata.permissions != null) {
            for (Mod.ModPermission p : metadata.permissions) {
                if (p != null) perms.add(p.name());
            }
        }
        obj.add("permissions", perms);

        JsonArray deps = new JsonArray();
        if (metadata.dependencies != null) {
            for (Mod.ModDependency d : metadata.dependencies) {
                if (d == null || d.modId == null || d.modId.isEmpty()) continue;
                JsonObject depObj = new JsonObject();
                depObj.addProperty("modId", d.modId);
                depObj.addProperty("versionConstraint", d.versionConstraint != null ? d.versionConstraint : "*");
                deps.add(depObj);
            }
        }
        obj.add("dependencies", deps);

        JsonArray hooks = new JsonArray();
        if (metadata.hooks != null) {
            for (Mod.ModHook h : metadata.hooks) {
                if (h == null || h.hookId == null || h.luaFunction == null) continue;
                JsonObject hookObj = new JsonObject();
                hookObj.addProperty("hookId", h.hookId);
                hookObj.addProperty("luaFunction", h.luaFunction);
                hookObj.addProperty("priority", h.priority);
                hooks.add(hookObj);
            }
        }
        obj.add("hooks", hooks);

        JsonArray assetArr = new JsonArray();
        if (metadata.assets != null) {
            for (Mod.AssetReplacement a : metadata.assets) {
                if (a == null || a.originalAsset == null || a.replacementPath == null) continue;
                JsonObject assetObj = new JsonObject();
                assetObj.addProperty("original", a.originalAsset);
                assetObj.addProperty("replacement", a.replacementPath);
                if (a.type != null && !a.type.isEmpty()) {
                    assetObj.addProperty("type", a.type);
                }
                assetArr.add(assetObj);
            }
        }
        obj.add("assets", assetArr);

        return GSON.toJson(obj);
    }

    private static JsonArray toJsonArray(List<String> list) {
        JsonArray arr = new JsonArray();
        if (list != null) {
            for (String s : list) {
                if (s != null && !s.trim().isEmpty()) {
                    arr.add(s);
                }
            }
        }
        return arr;
    }

    /**
     * Compute lowercase hex SHA-256 checksum of a file on disk using standard Java MessageDigest.
     */
    public String computeSha256(File file) throws IOException {
        if (file == null || !file.exists() || !file.isFile()) {
            throw new FileNotFoundException("File not found for SHA-256: " + file);
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            byte[] hash = digest.digest();
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("SHA-256 computation failed: " + e.getMessage(), e);
        }
    }

    public static void copyFile(File source, File dest) throws IOException {
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Files.copy(source.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void copyStream(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int len;
        while ((len = in.read(buffer)) != -1) {
            out.write(buffer, 0, len);
        }
    }

    private static boolean deleteRecursive(File file) {
        if (file == null || !file.exists()) return true;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return file.delete();
    }

    // === DOWNLOADED MODS MANAGEMENT ===

    public File moveModToDownloaded(File sourceFile, String modId) throws IOException {
        String ext = sourceFile.getName().toLowerCase(Locale.ROOT).endsWith(MOD_EXTENSION_ZIP)
                ? MOD_EXTENSION_ZIP : MOD_EXTENSION;
        File targetFile = new File(getDownloadedDirectory(), sanitizeId(modId) + ext);
        if (sourceFile.exists()) {
            Files.move(sourceFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return targetFile;
    }

    public File getDownloadedMod(String modId) {
        File zip = new File(getDownloadedDirectory(), sanitizeId(modId) + MOD_EXTENSION_ZIP);
        if (zip.exists()) return zip;
        return new File(getDownloadedDirectory(), sanitizeId(modId) + MOD_EXTENSION);
    }

    public List<File> listDownloadedMods() {
        List<File> mods = new ArrayList<>();
        File[] files = getDownloadedDirectory().listFiles((dir, name) -> isSupportedPackageName(name));
        if (files != null) {
            mods.addAll(Arrays.asList(files));
        }
        return mods;
    }

    public boolean deleteDownloadedMod(String modId) {
        File modFile = getDownloadedMod(modId);
        return modFile.exists() && modFile.delete();
    }

    // === ACTIVE MODS MANAGEMENT (COPY-BASED, NO ANDROID SYMLINKS) ===

    public File moveModToActive(String modId, File sourceFile) throws IOException {
        String ext = sourceFile.getName().toLowerCase(Locale.ROOT).endsWith(MOD_EXTENSION_ZIP)
                ? MOD_EXTENSION_ZIP : MOD_EXTENSION;
        File targetFile = new File(getActiveDirectory(), sanitizeId(modId) + ext);
        copyFile(sourceFile, targetFile);
        return targetFile;
    }

    public File getActiveMod(String modId) {
        File zip = new File(getActiveDirectory(), sanitizeId(modId) + MOD_EXTENSION_ZIP);
        if (zip.exists()) return zip;
        return new File(getActiveDirectory(), sanitizeId(modId) + MOD_EXTENSION);
    }

    public List<File> listActiveMods() {
        List<File> mods = new ArrayList<>();
        File[] files = getActiveDirectory().listFiles((dir, name) -> isSupportedPackageName(name));
        if (files != null) {
            mods.addAll(Arrays.asList(files));
        }
        return mods;
    }

    public boolean deactivateMod(String modId) {
        File modFile = getActiveMod(modId);
        return modFile.exists() && modFile.delete();
    }

    public boolean isModActive(String modId) {
        return getActiveMod(modId).exists();
    }

    // === IN-PROGRESS DOWNLOADS MANAGEMENT ===

    public File getPartialDownloadFile(String modId) {
        return new File(getDownloadsDir(), sanitizeId(modId) + PARTIAL_EXTENSION);
    }

    public File getFinalDownloadFile(String modId) {
        return new File(getDownloadsDir(), sanitizeId(modId) + MOD_EXTENSION_ZIP);
    }

    public void savePartialDownload(String modId, byte[] data, long offset) throws IOException {
        File partialFile = getPartialDownloadFile(modId);
        try (RandomAccessFile raf = new RandomAccessFile(partialFile, "rw")) {
            raf.seek(offset);
            raf.write(data);
        }
    }

    public File completePartialDownload(String modId) throws IOException {
        File partialFile = getPartialDownloadFile(modId);
        File finalFile = getFinalDownloadFile(modId);
        if (partialFile.exists()) {
            Files.move(partialFile.toPath(), finalFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        return finalFile;
    }

    public boolean cancelPartialDownload(String modId) {
        File partialFile = getPartialDownloadFile(modId);
        return partialFile.exists() && partialFile.delete();
    }

    public long getPartialDownloadSize(String modId) {
        File partialFile = getPartialDownloadFile(modId);
        return partialFile.exists() ? partialFile.length() : 0;
    }

    // === CACHE MANAGEMENT ===

    public void saveCacheFile(String cacheKey, String data) throws IOException {
        File cacheFile = new File(getCacheDirectory(), sanitizeId(cacheKey) + ".json");
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(cacheFile), StandardCharsets.UTF_8)) {
            writer.write(data);
        }
    }

    public String loadCacheFile(String cacheKey) throws IOException {
        File cacheFile = new File(getCacheDirectory(), sanitizeId(cacheKey) + ".json");
        if (!cacheFile.exists()) return null;
        return new String(Files.readAllBytes(cacheFile.toPath()), StandardCharsets.UTF_8);
    }

    public boolean deleteCacheFile(String cacheKey) {
        File cacheFile = new File(getCacheDirectory(), sanitizeId(cacheKey) + ".json");
        return cacheFile.exists() && cacheFile.delete();
    }

    public void clearAllCache() {
        File[] files = getCacheDirectory().listFiles();
        if (files != null) {
            for (File file : files) {
                deleteRecursive(file);
            }
        }
    }

    public List<File> listCacheFiles() {
        List<File> files = new ArrayList<>();
        File[] cacheFiles = getCacheDirectory().listFiles();
        if (cacheFiles != null) {
            files.addAll(Arrays.asList(cacheFiles));
        }
        return files;
    }

    // === BACKUP MANAGEMENT ===

    public File backupMod(String modId, File sourceFile) throws IOException {
        String timestamp = String.valueOf(System.currentTimeMillis());
        File backupFile = new File(getBackupDirectory(), sanitizeId(modId) + "_" + timestamp + MOD_EXTENSION_ZIP);
        copyFile(sourceFile, backupFile);
        return backupFile;
    }

    public File restoreFromBackup(File backupFile, String targetModId) throws IOException {
        File targetFile = new File(getDownloadedDirectory(), sanitizeId(targetModId) + MOD_EXTENSION_ZIP);
        copyFile(backupFile, targetFile);
        return targetFile;
    }

    public List<File> listBackups(String modId) {
        List<File> backups = new ArrayList<>();
        String prefix = sanitizeId(modId) + "_";
        File[] files = getBackupDirectory().listFiles((dir, name) ->
                name.startsWith(prefix) && isSupportedPackageName(name));
        if (files != null) {
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            backups.addAll(Arrays.asList(files));
        }
        return backups;
    }

    public void cleanupOldBackups(String modId, int keepCount) {
        List<File> backups = listBackups(modId);
        for (int i = keepCount; i < backups.size(); i++) {
            backups.get(i).delete();
        }
    }

    // === STORAGE DIAGNOSTICS ===

    public long getTotalStorageUsage() {
        return getDirectorySize(getModsDir());
    }

    public long getDownloadedModsSize() {
        return getDirectorySize(getDownloadedDirectory());
    }

    public long getActiveModsSize() {
        return getDirectorySize(getActiveDirectory());
    }

    public long getCacheSize() {
        return getDirectorySize(getCacheDirectory());
    }

    private long getDirectorySize(File dir) {
        long size = 0;
        if (dir != null && dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        size += file.length();
                    } else if (file.isDirectory()) {
                        size += getDirectorySize(file);
                    }
                }
            }
        }
        return size;
    }

    public String getFormattedStorageUsage() {
        return ModMetadata.formatFileSize(getTotalStorageUsage());
    }

    public void cleanupAbandonedDownloads(long maxAgeMs) {
        File[] files = getDownloadsDir().listFiles(f -> f.getName().endsWith(PARTIAL_EXTENSION));
        if (files != null) {
            long now = System.currentTimeMillis();
            for (File file : files) {
                if (now - file.lastModified() > maxAgeMs) {
                    file.delete();
                }
            }
        }
    }

    public boolean isModFileValid(File modFile) {
        return modFile != null && modFile.exists() && modFile.isFile() && modFile.canRead();
    }

    public boolean hasEnoughSpace(long requiredBytes) {
        return getModsDir().getUsableSpace() > requiredBytes * 1.1;
    }

    public long getAvailableSpace() {
        return getModsDir().getUsableSpace();
    }
}
