package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * Manages local file storage for the mod marketplace system.
 * Organizes mods into directories for different purposes:
 * - downloaded/: Freshly downloaded but not yet activated mods
 * - active/: Currently enabled mods loaded by the game
 * - cache/: Cached metadata and temporary files
 * - downloads/: In-progress downloads (resumable)
 *
 * PHASE 1.4: Local storage organization and lifecycle management
 */
public class ModStorageManager {

    // Directory structure
    private static final String MODS_BASE_DIR = "mods";
    private static final String DOWNLOADED_DIR = "downloaded";
    private static final String ACTIVE_DIR = "active";
    private static final String CACHE_DIR = "cache";
    private static final String DOWNLOADS_DIR = "downloads";
    private static final String BACKUP_DIR = "backups";

    // File extensions
    private static final String MOD_EXTENSION = ".c2mod";
    private static final String MOD_EXTENSION_ZIP = ".zip";
    private static final String PARTIAL_EXTENSION = ".partial";

    // Singleton instance
    private static ModStorageManager instance;

    // Paths (initialized in constructor)
    private Path basePath;
    private Path downloadedPath;
    private Path activePath;
    private Path cachePath;
    private Path downloadsPath;
    private Path backupPath;

    // === SINGLETON ===

    public static synchronized ModStorageManager getInstance() {
        if (instance == null) {
            instance = new ModStorageManager();
        }
        return instance;
    }

    private ModStorageManager() {
        initializeDirectories();
    }

    /**
     * Initialize all required directories
     */
    private void initializeDirectories() {
        try {
            // Get base mods directory (relative to working directory or app data)
            String baseDirPath = System.getProperty("user.home") +
                    File.separator + "ShatteredPixelDungeon" +
                    File.separator + MODS_BASE_DIR;

            basePath = Paths.get(baseDirPath);
            downloadedPath = basePath.resolve(DOWNLOADED_DIR);
            activePath = basePath.resolve(ACTIVE_DIR);
            cachePath = basePath.resolve(CACHE_DIR);
            downloadsPath = basePath.resolve(DOWNLOADS_DIR);
            backupPath = basePath.resolve(BACKUP_DIR);

            // Create all directories
            createDirectoryIfNotExists(basePath);
            createDirectoryIfNotExists(downloadedPath);
            createDirectoryIfNotExists(activePath);
            createDirectoryIfNotExists(cachePath);
            createDirectoryIfNotExists(downloadsPath);
            createDirectoryIfNotExists(backupPath);

        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize mod storage directories", e);
        }
    }

    /**
     * Create directory if it doesn't exist
     */
    private void createDirectoryIfNotExists(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
    }

    // === DIRECTORY GETTERS ===

    public File getBasePath() {
        return basePath.toFile();
    }

    public File getDownloadedDirectory() {
        return downloadedPath.toFile();
    }

    public File getActiveDirectory() {
        return activePath.toFile();
    }

    public File getCacheDirectory() {
        return cachePath.toFile();
    }

    public File getDownloadsDirectory() {
        return downloadsPath.toFile();
    }

    public File getBackupDirectory() {
        return backupPath.toFile();
    }

    // === DOWNLOADED MODS MANAGEMENT ===

    /**
     * Move mod file to downloaded directory
     */
    public File moveModToDownloaded(File sourceFile, String modId) throws IOException {
        String fileName = modId + MOD_EXTENSION;
        File targetFile = new File(downloadedPath.toFile(), fileName);

        if (sourceFile.exists()) {
            Files.move(sourceFile.toPath(), targetFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        return targetFile;
    }

    /**
     * Get downloaded mod file
     */
    public File getDownloadedMod(String modId) {
        return new File(downloadedPath.toFile(), modId + MOD_EXTENSION);
    }

    /**
     * List all downloaded mods
     */
    public List<File> listDownloadedMods() {
        List<File> mods = new ArrayList<>();
        File[] files = downloadedPath.toFile().listFiles((dir, name) ->
                name.endsWith(MOD_EXTENSION) || name.endsWith(MOD_EXTENSION_ZIP));
        if (files != null) {
            mods.addAll(Arrays.asList(files));
        }
        return mods;
    }

    /**
     * Delete downloaded mod
     */
    public boolean deleteDownloadedMod(String modId) {
        File modFile = getDownloadedMod(modId);
        return modFile.exists() && modFile.delete();
    }

    // === ACTIVE MODS MANAGEMENT ===

    /**
     * Move mod to active directory (symlink or copy)
     */
    public File moveModToActive(String modId, File sourceFile) throws IOException {
        String fileName = modId + MOD_EXTENSION;
        File targetFile = new File(activePath.toFile(), fileName);

        // Use symbolic link if available (preserves space)
        try {
            Files.createSymbolicLink(targetFile.toPath(), sourceFile.toPath());
        } catch (UnsupportedOperationException | IOException e) {
            // Fallback to copy if symlinks not supported (e.g., Windows without admin)
            Files.copy(sourceFile.toPath(), targetFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        return targetFile;
    }

    /**
     * Get active mod file
     */
    public File getActiveMod(String modId) {
        return new File(activePath.toFile(), modId + MOD_EXTENSION);
    }

    /**
     * List all active mods
     */
    public List<File> listActiveMods() {
        List<File> mods = new ArrayList<>();
        File[] files = activePath.toFile().listFiles((dir, name) ->
                name.endsWith(MOD_EXTENSION) || name.endsWith(MOD_EXTENSION_ZIP));
        if (files != null) {
            mods.addAll(Arrays.asList(files));
        }
        return mods;
    }

    /**
     * Remove mod from active directory
     */
    public boolean deactivateMod(String modId) {
        File modFile = getActiveMod(modId);
        return modFile.exists() && modFile.delete();
    }

    /**
     * Check if mod is currently active
     */
    public boolean isModActive(String modId) {
        return getActiveMod(modId).exists();
    }

    // === IN-PROGRESS DOWNLOADS MANAGEMENT ===

    /**
     * Get partial download file (resumable)
     */
    public File getPartialDownloadFile(String modId) {
        return new File(downloadsPath.toFile(), modId + PARTIAL_EXTENSION);
    }

    /**
     * Get final download file
     */
    public File getFinalDownloadFile(String modId) {
        return new File(downloadsPath.toFile(), modId + MOD_EXTENSION);
    }

    /**
     * Save partial download file
     */
    public void savePartialDownload(String modId, byte[] data, long offset) throws IOException {
        File partialFile = getPartialDownloadFile(modId);
        RandomAccessFile raf = new RandomAccessFile(partialFile, "rw");
        try {
            raf.seek(offset);
            raf.write(data);
        } finally {
            raf.close();
        }
    }

    /**
     * Complete partial download by moving to final location
     */
    public File completePartialDownload(String modId) throws IOException {
        File partialFile = getPartialDownloadFile(modId);
        File finalFile = getFinalDownloadFile(modId);

        if (partialFile.exists()) {
            Files.move(partialFile.toPath(), finalFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        return finalFile;
    }

    /**
     * Cancel partial download (cleanup)
     */
    public boolean cancelPartialDownload(String modId) {
        File partialFile = getPartialDownloadFile(modId);
        return partialFile.exists() && partialFile.delete();
    }

    /**
     * Get resumed download progress
     */
    public long getPartialDownloadSize(String modId) {
        File partialFile = getPartialDownloadFile(modId);
        return partialFile.exists() ? partialFile.length() : 0;
    }

    // === CACHE MANAGEMENT ===

    /**
     * Save cache file (metadata, reviews, etc.)
     */
    public void saveCacheFile(String cacheKey, String data) throws IOException {
        File cacheFile = new File(cachePath.toFile(), cacheKey + ".json");
        try (FileWriter writer = new FileWriter(cacheFile)) {
            writer.write(data);
        }
    }

    /**
     * Load cache file
     */
    public String loadCacheFile(String cacheKey) throws IOException {
        File cacheFile = new File(cachePath.toFile(), cacheKey + ".json");
        if (!cacheFile.exists()) return null;

        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(cacheFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
        }
        return content.toString();
    }

    /**
     * Delete cache file
     */
    public boolean deleteCacheFile(String cacheKey) {
        File cacheFile = new File(cachePath.toFile(), cacheKey + ".json");
        return cacheFile.exists() && cacheFile.delete();
    }

    /**
     * Clear all cache files (force refresh)
     */
    public void clearAllCache() {
        File[] files = cachePath.toFile().listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }

    /**
     * List all cache files
     */
    public List<File> listCacheFiles() {
        List<File> files = new ArrayList<>();
        File[] cacheFiles = cachePath.toFile().listFiles();
        if (cacheFiles != null) {
            files.addAll(Arrays.asList(cacheFiles));
        }
        return files;
    }

    // === BACKUP MANAGEMENT ===

    /**
     * Create backup of mod before updating
     */
    public File backupMod(String modId, File sourceFile) throws IOException {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String fileName = modId + "_" + timestamp + MOD_EXTENSION;
        File backupFile = new File(backupPath.toFile(), fileName);

        Files.copy(sourceFile.toPath(), backupFile.toPath());
        return backupFile;
    }

    /**
     * Restore mod from backup
     */
    public File restoreFromBackup(File backupFile, String targetModId) throws IOException {
        String fileName = targetModId + MOD_EXTENSION;
        File targetFile = new File(downloadedPath.toFile(), fileName);

        Files.copy(backupFile.toPath(), targetFile.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        return targetFile;
    }

    /**
     * List backups for a mod
     */
    public List<File> listBackups(String modId) {
        List<File> backups = new ArrayList<>();
        File[] files = backupPath.toFile().listFiles((dir, name) ->
                name.startsWith(modId + "_") && name.endsWith(MOD_EXTENSION));
        if (files != null) {
            // Sort by timestamp (newest first)
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            backups.addAll(Arrays.asList(files));
        }
        return backups;
    }

    /**
     * Delete old backups (keep only N most recent)
     */
    public void cleanupOldBackups(String modId, int keepCount) {
        List<File> backups = listBackups(modId);
        if (backups.size() > keepCount) {
            for (int i = keepCount; i < backups.size(); i++) {
                backups.get(i).delete();
            }
        }
    }

    // === STORAGE DIAGNOSTICS ===

    /**
     * Get total size of stored mods
     */
    public long getTotalStorageUsage() {
        return getDirectorySize(basePath.toFile());
    }

    /**
     * Get size of downloaded mods
     */
    public long getDownloadedModsSize() {
        return getDirectorySize(downloadedPath.toFile());
    }

    /**
     * Get size of active mods
     */
    public long getActiveModsSize() {
        return getDirectorySize(activePath.toFile());
    }

    /**
     * Get cache size
     */
    public long getCacheSize() {
        return getDirectorySize(cachePath.toFile());
    }

    /**
     * Calculate directory size recursively
     */
    private long getDirectorySize(File dir) {
        long size = 0;
        if (dir.exists() && dir.isDirectory()) {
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

    /**
     * Get formatted storage usage string
     */
    public String getFormattedStorageUsage() {
        return ModMetadata.formatFileSize(getTotalStorageUsage());
    }

    // === CLEANUP AND MAINTENANCE ===

    /**
     * Clean up abandoned partial downloads (older than threshold)
     */
    public void cleanupAbandonedDownloads(long maxAgeMs) {
        File[] files = downloadsPath.toFile().listFiles(f -> f.getName().endsWith(PARTIAL_EXTENSION));
        if (files != null) {
            long now = System.currentTimeMillis();
            for (File file : files) {
                if (now - file.lastModified() > maxAgeMs) {
                    file.delete();
                }
            }
        }
    }

    /**
     * Validate mod file integrity by checking if it's readable
     */
    public boolean isModFileValid(File modFile) {
        return modFile != null && modFile.exists() && modFile.isFile() && modFile.canRead();
    }

    /**
     * Check if sufficient space is available for download
     */
    public boolean hasEnoughSpace(long requiredBytes) {
        return basePath.toFile().getUsableSpace() > requiredBytes * 1.1; // 10% buffer
    }

    /**
     * Get available space
     */
    public long getAvailableSpace() {
        return basePath.toFile().getUsableSpace();
    }
}
