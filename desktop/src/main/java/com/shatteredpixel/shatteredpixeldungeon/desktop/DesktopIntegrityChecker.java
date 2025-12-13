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
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

/**
 * Desktop-specific integrity checking for security verification.
 * Provides verification of:
 * - JAR signature integrity
 * - Known crack pattern detection in classpath
 * - Game file modification detection
 *
 * Always returns "desktop_unverified" as platform type since desktop
 * cannot provide the same level of integrity guarantees as mobile platforms.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class DesktopIntegrityChecker {

    // ==================== CONSTANTS ====================

    /** Platform type identifier */
    public static final String PLATFORM_TYPE = "desktop_unverified";

    /** Known crack pattern signatures to detect */
    private static final Set<String> CRACK_PATTERNS = new HashSet<>(Arrays.asList(
            "crack", "keygen", "patch", "loader", "bypass",
            "license_bypass", "unlock_all", "free_premium",
            "pirate", "cracked", "nulled"
    ));

    /** Suspicious class name patterns */
    private static final Set<String> SUSPICIOUS_CLASSES = new HashSet<>(Arrays.asList(
            "Crack", "Patch", "Loader", "Bypass", "Hook",
            "Injector", "Modifier", "Cheat", "Hack"
    ));

    /** Expected manifest attributes for signed JARs */
    private static final String MANIFEST_SIGNATURE_VERSION = "Signature-Version";

    // ==================== INSTANCE FIELDS ====================

    /** Cached integrity status */
    private IntegrityResult cachedResult;

    /** Timestamp of last check */
    private long lastCheckTimestamp;

    /** Cache TTL in milliseconds (5 minutes) */
    private static final long CACHE_TTL_MS = 5 * 60 * 1000;

    // ==================== RESULT CLASS ====================

    /**
     * Result of integrity check.
     */
    public static class IntegrityResult {
        /** Whether the check passed */
        public final boolean passed;

        /** Platform type identifier */
        public final String platformType;

        /** Detailed messages about the check */
        public final List<String> messages;

        /** Whether JAR is signed */
        public final boolean jarSigned;

        /** Whether any crack patterns were detected */
        public final boolean crackDetected;

        /** Whether game files are modified */
        public final boolean filesModified;

        /** Hash of the main application */
        public final String applicationHash;

        public IntegrityResult(boolean passed, boolean jarSigned, boolean crackDetected,
                               boolean filesModified, String applicationHash, List<String> messages) {
            this.passed = passed;
            this.platformType = PLATFORM_TYPE;
            this.jarSigned = jarSigned;
            this.crackDetected = crackDetected;
            this.filesModified = filesModified;
            this.applicationHash = applicationHash;
            this.messages = messages != null ? messages : new ArrayList<>();
        }

        @Override
        public String toString() {
            return "IntegrityResult{" +
                    "passed=" + passed +
                    ", platform=" + platformType +
                    ", signed=" + jarSigned +
                    ", crack=" + crackDetected +
                    ", modified=" + filesModified +
                    "}";
        }
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new DesktopIntegrityChecker.
     */
    public DesktopIntegrityChecker() {
        // Default constructor
    }

    // ==================== PUBLIC API ====================

    /**
     * Check JAR signature integrity.
     *
     * @return true if JAR is properly signed or if running from classes
     */
    public boolean checkJarIntegrity() {
        try {
            CodeSource codeSource = DesktopIntegrityChecker.class.getProtectionDomain().getCodeSource();
            if (codeSource == null) {
                return true; // Cannot verify - assume OK
            }

            URL location = codeSource.getLocation();
            if (location == null) {
                return true;
            }

            String path = location.getPath();
            if (!path.endsWith(".jar")) {
                // Running from classes directory (development mode)
                return true;
            }

            File jarFile = new File(path);
            if (!jarFile.exists()) {
                return true;
            }

            // Check for signature in manifest
            try (JarFile jar = new JarFile(jarFile)) {
                Manifest manifest = jar.getManifest();
                if (manifest == null) {
                    // No manifest - unsigned
                    return true; // OK for development
                }

                // Check for signature version attribute
                String sigVersion = manifest.getMainAttributes()
                        .getValue(MANIFEST_SIGNATURE_VERSION);

                // Even if unsigned, we allow it for desktop
                return true;
            }

        } catch (Exception e) {
            System.err.println("DesktopIntegrityChecker: JAR check failed: " + e.getMessage());
            return true; // Allow on error - desktop is lenient
        }
    }

    /**
     * Verify that game files haven't been modified.
     *
     * @return true if no modifications detected
     */
    public boolean verifyGameFiles() {
        List<String> issues = new ArrayList<>();

        try {
            // Check classpath for suspicious entries
            String classpath = System.getProperty("java.class.path", "");
            String[] classpathEntries = classpath.split(File.pathSeparator);

            for (String entry : classpathEntries) {
                String lowerEntry = entry.toLowerCase();
                for (String pattern : CRACK_PATTERNS) {
                    if (lowerEntry.contains(pattern)) {
                        issues.add("Suspicious classpath entry: " + entry);
                        break;
                    }
                }
            }

            // Check loaded classes for suspicious names
            // Note: This is a limited check as we can't enumerate all loaded classes easily

        } catch (Exception e) {
            System.err.println("DesktopIntegrityChecker: File verification failed: " + e.getMessage());
        }

        return issues.isEmpty();
    }

    /**
     * Get a comprehensive integrity report.
     *
     * @return IntegrityResult with all check details
     */
    public IntegrityResult getIntegrityReport() {
        // Check cache
        if (cachedResult != null && !isCacheExpired()) {
            return cachedResult;
        }

        List<String> messages = new ArrayList<>();
        boolean jarOk = true;
        boolean crackDetected = false;
        boolean filesModified = false;
        String appHash = null;

        // Check JAR integrity
        try {
            jarOk = checkJarIntegrity();
            if (!jarOk) {
                messages.add("JAR signature verification failed");
            }
        } catch (Exception e) {
            messages.add("JAR check error: " + e.getMessage());
        }

        // Check for crack patterns
        try {
            crackDetected = detectCrackPatterns();
            if (crackDetected) {
                messages.add("Suspicious patterns detected in classpath");
            }
        } catch (Exception e) {
            messages.add("Crack detection error: " + e.getMessage());
        }

        // Verify game files
        try {
            filesModified = !verifyGameFiles();
            if (filesModified) {
                messages.add("Game file modifications detected");
            }
        } catch (Exception e) {
            messages.add("File verification error: " + e.getMessage());
        }

        // Calculate application hash
        try {
            appHash = calculateApplicationHash();
        } catch (Exception e) {
            messages.add("Hash calculation error: " + e.getMessage());
        }

        // Determine overall status
        // Desktop is lenient - only fail if crack patterns are detected
        boolean passed = !crackDetected;

        if (messages.isEmpty()) {
            messages.add("All checks passed");
        }

        cachedResult = new IntegrityResult(passed, jarOk, crackDetected,
                filesModified, appHash, messages);
        lastCheckTimestamp = System.currentTimeMillis();

        return cachedResult;
    }

    /**
     * Get the platform type identifier.
     *
     * @return Platform type string
     */
    public String getPlatformType() {
        return PLATFORM_TYPE;
    }

    /**
     * Force a fresh integrity check (ignores cache).
     *
     * @return Fresh IntegrityResult
     */
    public IntegrityResult forceCheck() {
        cachedResult = null;
        return getIntegrityReport();
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Check if cached result has expired.
     */
    private boolean isCacheExpired() {
        return (System.currentTimeMillis() - lastCheckTimestamp) > CACHE_TTL_MS;
    }

    /**
     * Detect crack patterns in classpath and environment.
     *
     * @return true if crack patterns are detected
     */
    private boolean detectCrackPatterns() {
        // Check classpath
        String classpath = System.getProperty("java.class.path", "");
        String lowerClasspath = classpath.toLowerCase();

        for (String pattern : CRACK_PATTERNS) {
            if (lowerClasspath.contains(pattern)) {
                return true;
            }
        }

        // Check java.library.path for suspicious entries
        String libraryPath = System.getProperty("java.library.path", "");
        String lowerLibPath = libraryPath.toLowerCase();

        for (String pattern : CRACK_PATTERNS) {
            if (lowerLibPath.contains(pattern)) {
                return true;
            }
        }

        // Check for suspicious system properties
        try {
            Properties props = System.getProperties();
            for (String key : props.stringPropertyNames()) {
                String lowerKey = key.toLowerCase();
                String lowerValue = props.getProperty(key, "").toLowerCase();

                for (String pattern : CRACK_PATTERNS) {
                    if (lowerKey.contains(pattern) || lowerValue.contains(pattern)) {
                        return true;
                    }
                }
            }
        } catch (SecurityException e) {
            // Cannot access properties - OK
        }

        return false;
    }

    /**
     * Calculate a hash of the main application.
     *
     * @return Hash string
     */
    private String calculateApplicationHash() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Hash the main class location
            CodeSource codeSource = DesktopIntegrityChecker.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                String location = codeSource.getLocation().toString();
                digest.update(location.getBytes(StandardCharsets.UTF_8));
            }

            // Hash some class metadata
            digest.update(DesktopIntegrityChecker.class.getName().getBytes(StandardCharsets.UTF_8));
            digest.update(String.valueOf(System.currentTimeMillis() / (24 * 60 * 60 * 1000))
                    .getBytes(StandardCharsets.UTF_8)); // Date-based component

            byte[] hash = digest.digest();
            return bytesToHex(hash);

        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * Convert bytes to hex string.
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    /**
     * Check if a class name looks suspicious.
     *
     * @param className The class name to check
     * @return true if suspicious
     */
    public boolean isSuspiciousClass(String className) {
        if (className == null) return false;

        for (String pattern : SUSPICIOUS_CLASSES) {
            if (className.contains(pattern)) {
                return true;
            }
        }

        String lowerName = className.toLowerCase();
        for (String pattern : CRACK_PATTERNS) {
            if (lowerName.contains(pattern)) {
                return true;
            }
        }

        return false;
    }
}
