package com.shatteredpixel.shatteredpixeldungeon.mods;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

import static org.junit.Assert.*;

/**
 * End-to-end runtime verification for the overhauled mod engine:
 * - LuaSandbox real compilation, execution, pairs/next, security blocking, timeout abort, syntax validation
 * - ModPackageValidator Gson parsing of dependencies, hooks, assets, audio extensions
 * - ModRegistry + HookManager live Lua hook damage mutation & cancellation
 * - ModAssetManager external override resolution, priority order, conflict map, and mode gating
 * - ModStorageManager ZIP packaging & SHA-256 checksum
 */
public class ModEngineRuntimeTests {

    private File tempRoot;

    @Before
    public void setUp() throws Exception {
        tempRoot = Files.createTempDirectory("cpd2-mod-engine-test-").toFile();
        ModStorageManager.setBaseDirForTests(tempRoot);
        ModRegistry.resetInstanceForTests();
        HookManager.getInstance().clear();
        ModAssetManager.getInstance().clear();
        HookManager.setBypassModeGateForTests(true);
        ModAssetManager.setBypassModeGateForTests(true);
    }

    @After
    public void tearDown() {
        HookManager.setBypassModeGateForTests(false);
        ModAssetManager.setBypassModeGateForTests(false);
        HookManager.getInstance().clear();
        ModAssetManager.getInstance().setCacheInvalidatorForTests(null);
        ModAssetManager.getInstance().clear();
        ModRegistry.resetInstanceForTests();
        ModStorageManager.setBaseDirForTests(null);
        deleteRecursive(tempRoot);
    }

    @Test
    public void testLuaSandboxCompilesExecutesAndSupportsPairs() {
        LuaSandbox sandbox = new LuaSandbox("test.lua");
        assertTrue("LuaJ should be available", sandbox.isLuaAvailable());

        Object sum = sandbox.execute("local t = {a=10, b=20, c=12}; local s = 0; for _, v in pairs(t) do s = s + v end; return s");
        assertEquals(42, sum);

        Object blockedOs = sandbox.execute("return os == nil and io == nil and require == nil and debug == nil and package == nil");
        assertEquals(Boolean.TRUE, blockedOs);

        assertNull("Valid syntax should return null", LuaSandbox.validateSyntax("function onLoad() return 1 + 2 end"));
        assertNotNull("Invalid syntax should return error", LuaSandbox.validateSyntax("function broken( return"));

        sandbox.cleanup();
    }

    @Test
    public void testLuaSandboxAbortsInfiniteLoopOnTimeout() {
        LuaSandbox sandbox = new LuaSandbox("test.timeout");
        assertTrue("LuaJ should be available for timeout test", sandbox.isLuaAvailable());
        sandbox.setTimeout(100);
        long start = System.currentTimeMillis();
        Object res = sandbox.execute("while true do end");
        long elapsed = System.currentTimeMillis() - start;

        assertNull("Timed-out loop should return null", res);
        assertTrue("Timeout should abort promptly (<2000ms), was " + elapsed + "ms", elapsed < 2000);
        sandbox.cleanup();
    }

    @Test
    public void testPackageValidatorParsesHooksDepsAssetsAndAudio() throws Exception {
        ModMetadata meta = new ModMetadata();
        meta.id = "com.test.full";
        meta.name = "Full Test Mod";
        meta.author = "Tester";
        meta.version = "1.2.0";
        meta.category = "Combat";
        meta.tags.add("combat");
        meta.dependencies.add(new Mod.ModDependency("com.test.core", ">=1.0.0"));
        meta.hooks.add(new Mod.ModHook("HERO_TAKE_DAMAGE", "onDamage", 75));
        meta.assets.add(new Mod.AssetReplacement("sounds/hit.ogg", "assets/sounds/hit.ogg", "AUDIO"));

        File fakeOgg = new File(tempRoot, "hit.ogg");
        Files.write(fakeOgg.toPath(), "OGGDATA".getBytes(StandardCharsets.UTF_8));
        Map<String, File> assets = new LinkedHashMap<>();
        assets.put("assets/sounds/hit.ogg", fakeOgg);

        File zipFile = new File(tempRoot, "full-test.zip");
        ModStorageManager.getInstance().packageModToZip(meta, "function onDamage(ctx) return ctx.damage end", assets, zipFile);

        String hash = ModStorageManager.getInstance().computeSha256(zipFile);
        assertEquals(64, hash.length());

        ModPackageValidator validator = new ModPackageValidator();
        ModMetadata parsed = validator.validateAndLoadMetadata(zipFile.getAbsolutePath());

        assertEquals("com.test.full", parsed.id);
        assertEquals("Combat", parsed.category);
        assertEquals(1, parsed.dependencies.size());
        assertEquals("com.test.core", parsed.dependencies.get(0).modId);
        assertEquals(">=1.0.0", parsed.dependencies.get(0).versionConstraint);
        assertEquals(1, parsed.hooks.size());
        assertEquals("HERO_TAKE_DAMAGE", parsed.hooks.get(0).hookId);
        assertEquals("onDamage", parsed.hooks.get(0).luaFunction);
        assertEquals(75, parsed.hooks.get(0).priority);
        assertEquals(1, parsed.assets.size());
        assertEquals("sounds/hit.ogg", parsed.assets.get(0).originalAsset);
        assertTrue("2.3.0 should be compatible", parsed.isCompatibleWith("2.3.0-INDEV"));
        assertTrue("4.0.4 should be compatible", parsed.isCompatibleWith("4.0.4"));
    }

    @Test
    public void testLiveLuaHookMutatesDamageAndCancels() throws Exception {
        ModRegistry registry = ModRegistry.getInstance();

        ModMetadata meta = new ModMetadata();
        meta.id = "com.test.dmg";
        meta.name = "Damage Hook Test";
        meta.author = "Tester";
        meta.version = "1.0.0";
        meta.hooks.add(new Mod.ModHook("HERO_TAKE_DAMAGE", "onHeroTakeDamage", 50));

        String lua = ""
                + "function onLoad()\n"
                + "  spd.modifyPlayerDamage(2.0)\n"
                + "  return true\n"
                + "end\n"
                + "function onHeroTakeDamage(ctx)\n"
                + "  if ctx.damage >= 999 then\n"
                + "    return { cancelled = true }\n"
                + "  end\n"
                + "  return { modifications = { damage = math.floor(ctx.damage * 0.5) } }\n"
                + "end\n";

        Mod mod = registry.createAndInstallMod(meta, lua, null);
        assertNotNull(mod);
        registry.enableMod(mod.id);
        assertTrue(registry.hasEnabledMods());

        // Check multiplier applied via onLoad()
        assertEquals(2.0f, LuaGameAPI.getAggregatePlayerDamageMultiplier(), 0.001f);

        // Damage mutation
        HookManager.HookContext dmgCtx = HookManager.createHeroDamageContext(null, 20, "rat");
        dmgCtx = HookManager.getInstance().executeHook(HookPoint.HERO_TAKE_DAMAGE, dmgCtx);
        assertFalse(dmgCtx.isCancelled());
        assertEquals(10, dmgCtx.getIntModification("damage", 20));

        // Cancellation
        HookManager.HookContext cancelCtx = HookManager.createHeroDamageContext(null, 999, "trap");
        cancelCtx = HookManager.getInstance().executeHook(HookPoint.HERO_TAKE_DAMAGE, cancelCtx);
        assertTrue(cancelCtx.isCancelled());
    }

    @Test
    public void testAssetOverridesRespectPriorityAndModeGate() throws Exception {
        ModRegistry registry = ModRegistry.getInstance();

        File png1 = new File(tempRoot, "warrior1.png");
        Files.write(png1.toPath(), "MOD1_PNG".getBytes(StandardCharsets.UTF_8));
        File png2 = new File(tempRoot, "warrior2.png");
        Files.write(png2.toPath(), "MOD2_PNG".getBytes(StandardCharsets.UTF_8));

        ModMetadata m1 = new ModMetadata();
        m1.id = "com.test.art1";
        m1.name = "Art Mod 1";
        m1.version = "1.0.0";
        Map<String, File> a1 = Collections.singletonMap("assets/sprites/warrior.png", png1);

        ModMetadata m2 = new ModMetadata();
        m2.id = "com.test.art2";
        m2.name = "Art Mod 2";
        m2.version = "1.0.0";
        Map<String, File> a2 = Collections.singletonMap("assets/sprites/warrior.png", png2);

        registry.createAndInstallMod(m1, "", a1);
        registry.createAndInstallMod(m2, "", a2);
        registry.enableMod(m1.id);
        registry.enableMod(m2.id);

        // Later mod wins
        File resolved = ModAssetManager.getInstance().resolveOverrideFile("sprites/warrior.png");
        assertNotNull(resolved);
        assertEquals("MOD2_PNG", new String(Files.readAllBytes(resolved.toPath()), StandardCharsets.UTF_8));

        // Conflict map reports both owners
        Map<String, List<String>> conflicts = ModAssetManager.getInstance().getAssetOverrideConflicts();
        assertTrue(conflicts.containsKey("sprites/warrior.png"));
        assertEquals(2, conflicts.get("sprites/warrior.png").size());

        // Move art1 later -> art1 wins now
        registry.moveModPriority(m1.id, 1);
        File resolvedAfterMove = ModAssetManager.getInstance().resolveOverrideFile("sprites/warrior.png");
        assertNotNull(resolvedAfterMove);
        assertEquals("MOD1_PNG", new String(Files.readAllBytes(resolvedAfterMove.toPath()), StandardCharsets.UTF_8));

        // Mode gate blocks override when not in modded mode
        ModAssetManager.setBypassModeGateForTests(false);
        assertNull(ModAssetManager.getInstance().resolveOverrideFile("sprites/warrior.png"));
    }

    @Test
    public void testSelectiveAssetCacheInvalidation() throws Exception {
        ModRegistry registry = ModRegistry.getInstance();
        ModAssetManager assets = ModAssetManager.getInstance();

        final List<Set<String>> textureCalls = new ArrayList<>();
        final List<Boolean> titleResetCalls = new ArrayList<>();
        final int[] audioCalls = new int[1];

        assets.setCacheInvalidatorForTests(new ModAssetManager.CacheInvalidator() {
            @Override
            public void invalidateTextures(Set<String> texturePaths, boolean resetTitleBackground) {
                textureCalls.add(new LinkedHashSet<>(texturePaths));
                titleResetCalls.add(resetTitleBackground);
            }

            @Override
            public void invalidateAudio() {
                audioCalls[0]++;
            }
        });

        // 1. Lua-only mod (like Endless Mode) -> zero texture or audio invalidations on enable, reload, or disable
        ModMetadata luaMeta = new ModMetadata();
        luaMeta.id = "com.test.luaonly";
        luaMeta.name = "Lua Only Mod";
        luaMeta.version = "1.0.0";
        registry.createAndInstallMod(luaMeta, "function onLoad() return true end", null);

        registry.enableMod(luaMeta.id);
        assets.reloadAssetOverrides();
        registry.disableMod(luaMeta.id);
        assets.reloadAssetOverrides();

        assertTrue("Lua-only mod should never invalidate textures", textureCalls.isEmpty());
        assertEquals("Lua-only mod should never invalidate audio", 0, audioCalls[0]);

        // 2. Single sprite override -> invalidates ONLY that sprite path, does NOT reset title background or audio
        File spritePng = new File(tempRoot, "rat.png");
        Files.write(spritePng.toPath(), "RAT_V1".getBytes(StandardCharsets.UTF_8));
        ModMetadata artMeta = new ModMetadata();
        artMeta.id = "com.test.rat";
        artMeta.name = "Rat Art";
        artMeta.version = "1.0.0";
        registry.createAndInstallMod(artMeta, "",
                Collections.singletonMap("assets/sprites/rat.png", spritePng));

        registry.enableMod(artMeta.id);
        assertEquals(1, textureCalls.size());
        assertEquals(Collections.singleton("sprites/rat.png"), textureCalls.get(0));
        assertEquals(Boolean.FALSE, titleResetCalls.get(0));
        assertEquals(0, audioCalls[0]);

        // Redundant reload -> no-op
        assets.reloadAssetOverrides();
        assertEquals("Redundant reload should be a no-op", 1, textureCalls.size());

        // Disable -> invalidates ONLY sprites/rat.png
        registry.disableMod(artMeta.id);
        assertEquals(2, textureCalls.size());
        assertEquals(Collections.singleton("sprites/rat.png"), textureCalls.get(1));
        assertEquals(Boolean.FALSE, titleResetCalls.get(1));
        assertEquals(0, audioCalls[0]);

        // 3. Title splash override -> sets resetTitleBackground = true
        File titlePng = new File(tempRoot, "archs.png");
        Files.write(titlePng.toPath(), "ARCHS_V1".getBytes(StandardCharsets.UTF_8));
        ModMetadata titleMeta = new ModMetadata();
        titleMeta.id = "com.test.title";
        titleMeta.name = "Title Art";
        titleMeta.version = "1.0.0";
        registry.createAndInstallMod(titleMeta, "",
                Collections.singletonMap("assets/splashes/title/archs.png", titlePng));

        registry.enableMod(titleMeta.id);
        assertEquals(3, textureCalls.size());
        assertEquals(Collections.singleton("splashes/title/archs.png"), textureCalls.get(2));
        assertEquals(Boolean.TRUE, titleResetCalls.get(2));
        assertEquals(0, audioCalls[0]);

        // 4. Audio-only override -> invalidates audio only, never textures
        File audioOgg = new File(tempRoot, "hit.ogg");
        Files.write(audioOgg.toPath(), "OGG_V1".getBytes(StandardCharsets.UTF_8));
        ModMetadata audioMeta = new ModMetadata();
        audioMeta.id = "com.test.sfx";
        audioMeta.name = "SFX Mod";
        audioMeta.version = "1.0.0";
        registry.createAndInstallMod(audioMeta, "",
                Collections.singletonMap("assets/sounds/hit.ogg", audioOgg));

        registry.enableMod(audioMeta.id);
        assertEquals("Audio-only mod should not invalidate textures", 3, textureCalls.size());
        assertEquals("Audio-only mod should invalidate audio", 1, audioCalls[0]);
    }

    private void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) deleteRecursive(k);
            }
        }
        f.delete();
    }
}
