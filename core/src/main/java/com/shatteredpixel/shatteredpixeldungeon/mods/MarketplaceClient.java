package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Game;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 100% Free Community Mod Hub client backed by a GitHub-hosted JSON registry
 * ({@code mods_registry.json}), direct HTTPS `.zip` installs, local offline cache,
 * and pre-filled GitHub Issue mod submissions (zero paid servers, zero API keys,
 * zero paid mods, zero DRM).
 */
public class MarketplaceClient {

    public static final String DEFAULT_REGISTRY_URL =
            "https://raw.githubusercontent.com/gmax1010gh-create/custompixeldungeon2/main/mods_registry.json";

    public static final String DEFAULT_SUBMISSION_URL =
            "https://github.com/gmax1010gh-create/custompixeldungeon2/issues/new";

    public static final String SUBMISSION_TEMPLATE = "mod-submission.yml";

    public static final String KEY_CUSTOM_REGISTRY_URL = "mod_registry_url";

    public static final String ENDLESS_MOD_ID = "endlessmode";
    public static final String ENDLESS_ASSET_PATH = "mods/EndlessMode-1.0.0.zip";
    public static final String ENDLESS_DOWNLOAD_URL =
            "https://raw.githubusercontent.com/gmax1010gh-create/custompixeldungeon2/main/mods/EndlessMode-1.0.0.zip";
    public static final String ENDLESS_SOURCE_URL =
            "https://github.com/gmax1010gh-create/custompixeldungeon2/tree/main/mods_source/endlessmode";
    public static final String ENDLESS_SHA256 =
            "2d127a6c6e4d61b066551f8ab3c377be577a862c245bc5aeca575c9f0a9baee0";
    public static final long ENDLESS_FILE_SIZE_BYTES = 2508L;

    private static final String CACHE_FILE_NAME = "registry_cache.json";
    private static final long MEMORY_CACHE_TTL_MS = 5 * 60 * 1000L;

    private static MarketplaceClient instance;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    private List<CommunityMod> cachedMods = null;
    private long cachedTimestamp = 0L;
    private String cachedSourceUrl = null;
    private RegistryInfo lastRegistryInfo = null;

    public static synchronized MarketplaceClient getInstance() {
        if (instance == null) {
            instance = new MarketplaceClient();
        }
        return instance;
    }

    private MarketplaceClient() {
    }

    // === MODELS ===

    /**
     * Metadata entry for a free community mod listed in {@code mods_registry.json}.
     * All mods are 100% free — there are intentionally no price, billing, or license fields.
     */
    public static class CommunityMod {
        public String id = "";
        public String name = "";
        public String author = "";
        public String version = "1.0.0";
        public String category = "Gameplay";
        public List<String> tags = new ArrayList<>();
        public String description = "";
        public String minGameVersion = "2.3.0";
        public String downloadUrl = "";
        public String sha256 = "";
        public long fileSizeBytes = 0L;
        public String sourceUrl = "";
        public String homepage = "";
        public String updatedAt = "";

        public CommunityMod() {
        }

        public ModMetadata toModMetadata() {
            ModMetadata meta = new ModMetadata();
            meta.id = id != null ? id : "";
            meta.name = name != null ? name : "";
            meta.author = author != null ? author : "";
            meta.version = version != null ? version : "1.0.0";
            meta.category = category != null ? category : "Gameplay";
            meta.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
            meta.description = description != null ? description : "";
            meta.minGameVersion = minGameVersion != null ? minGameVersion : "2.3.0";
            meta.storageUrl = downloadUrl != null ? downloadUrl : "";
            meta.fileHash = sha256 != null ? sha256 : "";
            meta.fileSizeBytes = fileSizeBytes;
            meta.fileSize = getFormattedSize();
            meta.website = (homepage != null && !homepage.isEmpty()) ? homepage : (sourceUrl != null ? sourceUrl : "");
            return meta;
        }

        public String getFormattedSize() {
            if (fileSizeBytes <= 0) return "";
            if (fileSizeBytes < 1024) return fileSizeBytes + " B";
            if (fileSizeBytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", fileSizeBytes / 1024f);
            return String.format(Locale.US, "%.2f MB", fileSizeBytes / (1024f * 1024f));
        }
    }

    /**
     * Root schema of {@code mods_registry.json}.
     */
    public static class RegistryInfo {
        public int schemaVersion = 1;
        public String registryName = "Custom Pixel Dungeon 2 Community Mods";
        public String description = "";
        public String repositoryUrl = "";
        public String submitUrl = DEFAULT_SUBMISSION_URL + "?template=" + SUBMISSION_TEMPLATE;
        public String updatedAt = "";
        public List<CommunityMod> mods = new ArrayList<>();
    }

    public enum SortMode {
        NAME("Name (A-Z)"),
        NEWEST("Newest"),
        CATEGORY("Category");

        public final String label;

        SortMode(String label) {
            this.label = label;
        }

        public SortMode next() {
            SortMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    // === CALLBACKS ===

    public interface CatalogCallback {
        void onSuccess(List<CommunityMod> mods, String sourceLabel, boolean fromCache);
        void onError(String message);
    }

    public interface DownloadCallback {
        void onProgress(long bytesDownloaded, long totalBytes, float percentComplete);
        void onSuccess(Mod installedMod, String actualSha256);
        void onError(String message);
    }

    // === REGISTRY URL CONFIG ===

    /**
     * Returns the active community registry URL (custom URL if configured, otherwise the default GitHub URL).
     */
    public String getRegistryUrl() {
        try {
            String custom = SPDSettings.getString(KEY_CUSTOM_REGISTRY_URL, "");
            if (custom != null && !custom.trim().isEmpty()) {
                return custom.trim();
            }
        } catch (Throwable ignored) {
            // Headless tests may not have Gdx preferences initialized
        }
        return DEFAULT_REGISTRY_URL;
    }

    /**
     * Sets a custom registry JSON URL, or resets to {@link #DEFAULT_REGISTRY_URL} if blank/null.
     */
    public void setRegistryUrl(String url) {
        String clean = (url == null) ? "" : url.trim();
        try {
            SPDSettings.put(KEY_CUSTOM_REGISTRY_URL, clean);
        } catch (Throwable ignored) {
        }
        clearCache();
    }

    public boolean isUsingCustomRegistry() {
        return !DEFAULT_REGISTRY_URL.equals(getRegistryUrl());
    }

    public RegistryInfo getLastRegistryInfo() {
        return lastRegistryInfo;
    }

    // === CATALOG FETCHING & CACHING ===

    /**
     * Fetches the free community mod catalog asynchronously.
     * Fallback order: in-memory cache -> live HTTPS registry -> disk cache -> built-in starter catalog.
     */
    public void fetchCatalogAsync(CatalogCallback callback) {
        fetchCatalogAsync(false, callback);
    }

    public void fetchCatalogAsync(boolean forceRefresh, CatalogCallback callback) {
        final String targetUrl = getRegistryUrl();

        if (!forceRefresh && cachedMods != null
                && targetUrl.equals(cachedSourceUrl)
                && (System.currentTimeMillis() - cachedTimestamp) < MEMORY_CACHE_TTL_MS) {
            if (callback != null) {
                callback.onSuccess(new ArrayList<>(cachedMods), "Live Catalog (cached)", false);
            }
            return;
        }

        executor.submit(() -> {
            // 1. Try live registry URL
            HttpURLConnection conn = null;
            try {
                conn = ModDownloadManager.openConnectionFollowingRedirects(targetUrl, 0L);
                conn.setRequestProperty("Accept", "application/json");
                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_OK) {
                    String json = readAll(conn.getInputStream());
                    RegistryInfo parsed = parseRegistryJson(json);
                    if (parsed != null && parsed.mods != null) {
                        if (DEFAULT_REGISTRY_URL.equals(targetUrl)) {
                            ensureOfficialBundledMods(parsed.mods);
                        }
                        saveDiskCache(json);
                        updateMemoryCache(targetUrl, parsed);
                        if (callback != null) {
                            callback.onSuccess(
                                    new ArrayList<>(parsed.mods),
                                    parsed.registryName != null && !parsed.registryName.isEmpty()
                                            ? parsed.registryName : "Community Registry",
                                    false
                            );
                        }
                        return;
                    }
                }
            } catch (Exception ignored) {
                // Fall through to offline cache / starter catalog
            } finally {
                if (conn != null) conn.disconnect();
            }

            // 2. Try disk cache
            try {
                String cachedJson = loadDiskCache();
                if (cachedJson != null && !cachedJson.isEmpty()) {
                    RegistryInfo parsed = parseRegistryJson(cachedJson);
                    if (parsed != null && parsed.mods != null && !parsed.mods.isEmpty()) {
                        if (DEFAULT_REGISTRY_URL.equals(targetUrl)) {
                            ensureOfficialBundledMods(parsed.mods);
                        }
                        updateMemoryCache(targetUrl, parsed);
                        if (callback != null) {
                            callback.onSuccess(
                                    new ArrayList<>(parsed.mods),
                                    "Offline Cache (could not reach GitHub)",
                                    true
                            );
                        }
                        return;
                    }
                }
            } catch (Exception ignored) {
            }

            // 3. Built-in starter catalog fallback so the hub is always useful offline
            List<CommunityMod> starter = buildStarterCatalog();
            if (callback != null) {
                callback.onSuccess(
                        starter,
                        "Offline Starter Catalog (check internet or Refresh)",
                        true
                );
            }
        });
    }

    /**
     * Parses a {@code mods_registry.json} payload using Gson.
     */
    public RegistryInfo parseRegistryJson(String json) {
        if (json == null || json.trim().isEmpty()) return null;
        RegistryInfo info = gson.fromJson(json, RegistryInfo.class);
        if (info == null) return null;
        if (info.mods == null) info.mods = new ArrayList<>();
        // Normalize nulls
        for (CommunityMod m : info.mods) {
            if (m.id == null) m.id = "";
            if (m.name == null) m.name = m.id;
            if (m.author == null) m.author = "Community";
            if (m.version == null) m.version = "1.0.0";
            if (m.category == null || m.category.isEmpty()) m.category = "Gameplay";
            if (m.tags == null) m.tags = new ArrayList<>();
            if (m.description == null) m.description = "";
            if (m.minGameVersion == null) m.minGameVersion = "2.3.0";
            if (m.downloadUrl == null) m.downloadUrl = "";
            if (m.sha256 == null) m.sha256 = "";
            if (m.sourceUrl == null) m.sourceUrl = "";
            if (m.homepage == null) m.homepage = "";
            if (m.updatedAt == null) m.updatedAt = "";
        }
        return info;
    }

    /**
     * Filters and sorts a list of community mods client-side.
     */
    public static List<CommunityMod> filterAndSort(List<CommunityMod> mods,
                                                   String query,
                                                   String category,
                                                   SortMode sortMode) {
        List<CommunityMod> result = new ArrayList<>();
        if (mods == null) return result;

        String q = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        String cat = category != null ? category.trim() : "";

        for (CommunityMod mod : mods) {
            if (mod == null) continue;
            if (!cat.isEmpty() && !cat.equalsIgnoreCase("All")
                    && !cat.equalsIgnoreCase(mod.category)) {
                continue;
            }
            if (!q.isEmpty()) {
                boolean match = contains(mod.name, q)
                        || contains(mod.author, q)
                        || contains(mod.id, q)
                        || contains(mod.description, q)
                        || contains(mod.category, q);
                if (!match && mod.tags != null) {
                    for (String tag : mod.tags) {
                        if (contains(tag, q)) {
                            match = true;
                            break;
                        }
                    }
                }
                if (!match) continue;
            }
            result.add(mod);
        }

        SortMode mode = sortMode != null ? sortMode : SortMode.NAME;
        switch (mode) {
            case NEWEST:
                Collections.sort(result, (a, b) -> {
                    String da = a.updatedAt != null ? a.updatedAt : "";
                    String db = b.updatedAt != null ? b.updatedAt : "";
                    int cmp = db.compareToIgnoreCase(da);
                    return cmp != 0 ? cmp : safeStr(a.name).compareToIgnoreCase(safeStr(b.name));
                });
                break;
            case CATEGORY:
                Collections.sort(result, Comparator
                        .comparing((CommunityMod m) -> safeStr(m.category).toLowerCase(Locale.ROOT))
                        .thenComparing(m -> safeStr(m.name).toLowerCase(Locale.ROOT)));
                break;
            case NAME:
            default:
                Collections.sort(result, Comparator.comparing(
                        m -> safeStr(m.name).toLowerCase(Locale.ROOT)));
                break;
        }
        return result;
    }

    /**
     * Collects distinct categories from a catalog (always starting with "All").
     */
    public static List<String> getAvailableCategories(List<CommunityMod> mods) {
        List<String> cats = new ArrayList<>();
        cats.add("All");
        if (mods != null) {
            for (CommunityMod mod : mods) {
                if (mod != null && mod.category != null && !mod.category.trim().isEmpty()) {
                    String c = mod.category.trim();
                    boolean exists = false;
                    for (String existing : cats) {
                        if (existing.equalsIgnoreCase(c)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) cats.add(c);
                }
            }
        }
        return cats;
    }

    // === DOWNLOAD & INSTALL ===

    /**
     * Returns the bundled offline asset path for an official mod if present in app assets.
     */
    public static String getBundledAssetPath(CommunityMod mod) {
        if (mod == null || mod.id == null) return null;
        if (ENDLESS_MOD_ID.equalsIgnoreCase(mod.id.trim())
                && ModDownloadManager.hasBundledAsset(ENDLESS_ASSET_PATH)) {
            return ENDLESS_ASSET_PATH;
        }
        return null;
    }

    /**
     * Downloads, verifies SHA-256 (if provided), validates, and installs a listed free community mod.
     * Official mods with a bundled copy (such as Endless Mode) automatically fall back offline.
     */
    public String downloadAndInstall(CommunityMod mod, DownloadCallback callback) {
        if (mod == null) {
            if (callback != null) callback.onError("This mod has no download URL configured.");
            return null;
        }
        String fallbackAsset = getBundledAssetPath(mod);
        String targetUrl = mod.downloadUrl != null ? mod.downloadUrl.trim() : "";
        if (targetUrl.isEmpty() && fallbackAsset != null) {
            targetUrl = ModDownloadManager.ASSET_URL_PREFIX + fallbackAsset;
        }
        if (targetUrl.isEmpty()) {
            if (callback != null) callback.onError("This mod has no download URL configured.");
            return null;
        }
        return downloadAndInstallFromUrl(mod.id, targetUrl, mod.sha256, fallbackAsset, callback);
    }

    /**
     * Downloads, validates, and installs a free mod from any direct HTTPS `.zip` / `.c2mod` URL.
     */
    public String downloadAndInstallFromUrl(String directZipUrl, DownloadCallback callback) {
        return downloadAndInstallFromUrl(null, directZipUrl, null, null, callback);
    }

    /**
     * Downloads, verifies optional SHA-256, validates, and installs a mod from a direct URL.
     */
    public String downloadAndInstallFromUrl(String modIdHint, String directZipUrl,
                                            String expectedSha256, DownloadCallback callback) {
        return downloadAndInstallFromUrl(modIdHint, directZipUrl, expectedSha256, null, callback);
    }

    /**
     * Downloads, verifies optional SHA-256, validates, and installs a mod from a direct URL
     * (or {@code asset://} URI) with optional bundled asset fallback.
     */
    public String downloadAndInstallFromUrl(String modIdHint, String directZipUrl,
                                            String expectedSha256, String fallbackAssetPath,
                                            DownloadCallback callback) {
        ModDownloadManager.DownloadCallback bridge = new ModDownloadManager.DownloadCallback() {
            @Override
            public void onProgress(long bytesDownloaded, long totalBytes, float percentComplete) {
                if (callback != null) callback.onProgress(bytesDownloaded, totalBytes, percentComplete);
            }

            @Override
            public void onSuccess(Mod installedMod, String actualSha256) {
                if (callback != null) callback.onSuccess(installedMod, actualSha256);
            }

            @Override
            public void onError(String message) {
                if (callback != null) callback.onError(message);
            }
        };

        if (modIdHint != null && !modIdHint.trim().isEmpty()) {
            return ModDownloadManager.getInstance()
                    .downloadAndInstallFromUrl(modIdHint, directZipUrl, expectedSha256, fallbackAssetPath, bridge);
        }
        return ModDownloadManager.getInstance()
                .downloadAndInstallFromUrl(directZipUrl, expectedSha256, bridge);
    }

    // === FREE COMMUNITY SUBMISSION (GITHUB ISSUE FORM, ZERO API KEYS) ===

    /**
     * Builds a URL-encoded GitHub Issue Form link pre-filled with the mod's metadata
     * and SHA-256 checksum so any creator can submit a free mod in one click.
     */
    public String buildCommunitySubmissionUrl(ModMetadata meta, String sha256, String downloadUrl) {
        String baseUrl = DEFAULT_SUBMISSION_URL;
        if (lastRegistryInfo != null && lastRegistryInfo.submitUrl != null
                && !lastRegistryInfo.submitUrl.trim().isEmpty()) {
            String cfg = lastRegistryInfo.submitUrl.trim();
            int q = cfg.indexOf('?');
            baseUrl = q >= 0 ? cfg.substring(0, q) : cfg;
        }

        StringBuilder sb = new StringBuilder(baseUrl);
        sb.append("?template=").append(urlEncode(SUBMISSION_TEMPLATE));

        String name = (meta != null && meta.name != null && !meta.name.isEmpty()) ? meta.name : "My Mod";
        String id = (meta != null && meta.id != null) ? meta.id : "";
        String author = (meta != null && meta.author != null) ? meta.author : "";
        String version = (meta != null && meta.version != null && !meta.version.isEmpty()) ? meta.version : "1.0.0";
        String category = (meta != null && meta.category != null && !meta.category.isEmpty()) ? meta.category : "Gameplay";
        String minGame = (meta != null && meta.minGameVersion != null && !meta.minGameVersion.isEmpty())
                ? meta.minGameVersion : "2.3.0";
        String desc = (meta != null && meta.description != null) ? meta.description : "";
        String website = (meta != null && meta.website != null) ? meta.website : "";
        String tags = "";
        if (meta != null && meta.tags != null && !meta.tags.isEmpty()) {
            StringBuilder tb = new StringBuilder();
            for (int i = 0; i < meta.tags.size(); i++) {
                if (i > 0) tb.append(", ");
                tb.append(meta.tags.get(i));
            }
            tags = tb.toString();
        }

        sb.append("&title=").append(urlEncode("[Mod Submission] " + name + " v" + version));
        appendParam(sb, "mod_id", id);
        appendParam(sb, "mod_name", name);
        appendParam(sb, "mod_author", author);
        appendParam(sb, "mod_version", version);
        appendParam(sb, "category", category);
        appendParam(sb, "tags", tags);
        appendParam(sb, "min_game_version", minGame);
        appendParam(sb, "description", desc);
        appendParam(sb, "download_url", downloadUrl != null ? downloadUrl : "");
        appendParam(sb, "sha256", sha256 != null ? sha256 : "");
        appendParam(sb, "source_url", website);

        return sb.toString();
    }

    /**
     * Opens the pre-filled GitHub community mod submission page in the user's browser.
     *
     * @return true if the platform accepted the URI open request
     */
    public boolean openCommunitySubmission(ModMetadata meta, String sha256, String downloadUrl) {
        String url = buildCommunitySubmissionUrl(meta, sha256, downloadUrl);
        try {
            if (Game.platform != null) {
                Game.platform.openURI(url);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    // === CACHE & CLEANUP ===

    public void clearCache() {
        cachedMods = null;
        cachedTimestamp = 0L;
        cachedSourceUrl = null;
        try {
            File f = getCacheFile();
            if (f.exists()) f.delete();
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        cachedMods = null;
    }

    // === PRIVATE HELPERS ===

    private void updateMemoryCache(String url, RegistryInfo info) {
        this.cachedSourceUrl = url;
        this.cachedMods = info.mods != null ? new ArrayList<>(info.mods) : new ArrayList<>();
        this.cachedTimestamp = System.currentTimeMillis();
        this.lastRegistryInfo = info;
    }

    private File getCacheFile() {
        return new File(ModStorageManager.getInstance().getDownloadsDir(), CACHE_FILE_NAME);
    }

    private void saveDiskCache(String json) {
        try {
            File cacheFile = getCacheFile();
            File parent = cacheFile.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            try (Writer w = new OutputStreamWriter(new FileOutputStream(cacheFile), StandardCharsets.UTF_8)) {
                w.write(json);
            }
        } catch (Exception ignored) {
        }
    }

    private String loadDiskCache() throws IOException {
        File cacheFile = getCacheFile();
        if (!cacheFile.exists() || !cacheFile.isFile()) return null;
        try (FileInputStream fis = new FileInputStream(cacheFile)) {
            return readAll(fis);
        }
    }

    private static String readAll(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int n;
            while ((n = reader.read(buf)) != -1) {
                sb.append(buf, 0, n);
            }
        }
        return sb.toString();
    }

    private static void appendParam(StringBuilder sb, String key, String value) {
        if (value == null || value.isEmpty()) return;
        sb.append('&').append(urlEncode(key)).append('=').append(urlEncode(value));
    }

    private static String urlEncode(String s) {
        try {
            return URLEncoder.encode(s != null ? s : "", "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean contains(String haystack, String lowerNeedle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }

    /**
     * Ensures official bundled mods (such as Endless Mode) appear even if a cached or
     * pre-push remote copy of the default registry does not yet list them.
     */
    private static void ensureOfficialBundledMods(List<CommunityMod> mods) {
        if (mods == null) return;
        for (CommunityMod m : mods) {
            if (m != null && ENDLESS_MOD_ID.equalsIgnoreCase(m.id)) {
                return;
            }
        }
        if (ModDownloadManager.hasBundledAsset(ENDLESS_ASSET_PATH)) {
            mods.add(0, buildEndlessModeEntry());
        }
    }

    private static CommunityMod buildEndlessModeEntry() {
        CommunityMod endless = new CommunityMod();
        endless.id = ENDLESS_MOD_ID;
        endless.name = "Endless Mode";
        endless.author = "CustomPD2 Team";
        endless.version = "1.0.0";
        endless.category = "Gameplay";
        endless.tags.add("endless");
        endless.tags.add("infinite");
        endless.tags.add("scaling");
        endless.tags.add("free");
        endless.description = "100% free endless dungeon mode: no floor theme, no hero level cap, no boss floors, and endlessly scaling floors and enemies.";
        endless.minGameVersion = "3.0.0";
        endless.downloadUrl = ENDLESS_DOWNLOAD_URL;
        endless.sha256 = ENDLESS_SHA256;
        endless.sourceUrl = ENDLESS_SOURCE_URL;
        endless.homepage = "https://github.com/gmax1010gh-create/custompixeldungeon2";
        endless.fileSizeBytes = ENDLESS_FILE_SIZE_BYTES;
        endless.updatedAt = "2026-12-27";
        return endless;
    }

    /**
     * Built-in offline starter catalog mirroring {@code mods_registry.json}.
     */
    private static List<CommunityMod> buildStarterCatalog() {
        List<CommunityMod> list = new ArrayList<>();

        list.add(buildEndlessModeEntry());

        CommunityMod hello = new CommunityMod();
        hello.id = "helloworld";
        hello.name = "Hello World (Starter Example)";
        hello.author = "CustomPD2 Team";
        hello.version = "1.0.0";
        hello.category = "Example";
        hello.tags.add("example");
        hello.tags.add("starter");
        hello.tags.add("lua");
        hello.tags.add("free");
        hello.description = "Starter Lua mod demonstrating basic scripting, HUD log messages, and game lifecycle hooks.";
        hello.minGameVersion = "2.3.0";
        hello.downloadUrl = "https://raw.githubusercontent.com/gmax1010gh-create/custompixeldungeon2/main/core/src/test/resources/mods/SimpleMod.zip";
        hello.sourceUrl = "https://github.com/gmax1010gh-create/custompixeldungeon2/tree/main/temp_mods/helloworld";
        hello.fileSizeBytes = 799;
        hello.updatedAt = "2026-12-23";
        list.add(hello);

        CommunityMod dmg = new CommunityMod();
        dmg.id = "damagemod";
        dmg.name = "Damage Modifier (Starter Example)";
        dmg.author = "CustomPD2 Team";
        dmg.version = "1.0.0";
        dmg.category = "Combat";
        dmg.tags.add("combat");
        dmg.tags.add("damage");
        dmg.tags.add("hooks");
        dmg.tags.add("free");
        dmg.description = "Example combat mod showing how to hook hero and mob damage calculations.";
        dmg.minGameVersion = "2.3.0";
        dmg.downloadUrl = "https://raw.githubusercontent.com/gmax1010gh-create/custompixeldungeon2/main/core/src/test/resources/mods/DamageMod.zip";
        dmg.sourceUrl = "https://github.com/gmax1010gh-create/custompixeldungeon2/tree/main/temp_mods/damagemod";
        dmg.fileSizeBytes = 893;
        dmg.updatedAt = "2026-12-23";
        list.add(dmg);

        CommunityMod loot = new CommunityMod();
        loot.id = "lootmod";
        loot.name = "Better Loot (Starter Example)";
        loot.author = "CustomPD2 Team";
        loot.version = "1.0.0";
        loot.category = "Loot";
        loot.tags.add("loot");
        loot.tags.add("drops");
        loot.tags.add("items");
        loot.tags.add("free");
        loot.description = "Example loot mod demonstrating item drop rate and reward hooks.";
        loot.minGameVersion = "2.3.0";
        loot.downloadUrl = "https://raw.githubusercontent.com/gmax1010gh-create/custompixeldungeon2/main/core/src/test/resources/mods/LootMod.zip";
        loot.sourceUrl = "https://github.com/gmax1010gh-create/custompixeldungeon2/tree/main/temp_mods/lootmod";
        loot.fileSizeBytes = 809;
        loot.updatedAt = "2026-12-23";
        list.add(loot);

        return list;
    }
}
