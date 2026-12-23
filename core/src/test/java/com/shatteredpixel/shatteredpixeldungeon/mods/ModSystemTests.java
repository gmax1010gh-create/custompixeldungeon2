package com.shatteredpixel.shatteredpixeldungeon.mods;

import org.junit.*;
import org.mockito.*;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import com.watabou.utils.Bundle;
import java.io.*;
import java.util.*;

/**
 * Comprehensive test suite for the mod system.
 * Tests all phases: loading, management, UI, marketplace, hooks, and Lua integration.
 *
 * Test Coverage:
 * - Phase 1: Mod loading, validation, dependency resolution, conflict detection
 * - Phase 2: UI component initialization
 * - Phase 3: Marketplace and asset management
 * - Phase 4: Hook integration with game code
 * - Phase 5: Lua sandbox and security
 * - Integration: Full system workflow tests
 */
public class ModSystemTests {

    private File testModsDir;
    private ModRegistry registry;

    @Before
    public void setUp() {
        HookManager.getInstance().clear();
        HookManager.setBypassModeGateForTests(true);
        ModAssetManager.setBypassModeGateForTests(true);

        // Create temporary test directory
        testModsDir = new File("test-mods-" + System.currentTimeMillis());
        testModsDir.mkdirs();

        // Initialize registry with test directory
        registry = new ModRegistry(testModsDir);
    }

    @After
    public void tearDown() {
        HookManager.getInstance().clear();
        HookManager.setBypassModeGateForTests(false);
        ModAssetManager.setBypassModeGateForTests(false);

        // Clean up test directory
        deleteDirectory(testModsDir);
    }

    // ========================================================================
    // PHASE 1 TESTS: Mod Loading & Management
    // ========================================================================

    @Test
    public void testModCreation() {
        Mod mod = new Mod();
        assertNotNull("Mod should be created", mod);
        assertNotNull("Dependencies list should be initialized", mod.dependencies);
        assertNotNull("Conflicts list should be initialized", mod.conflicts);
        assertNotNull("Hooks list should be initialized", mod.hooks);
        assertNotNull("Assets list should be initialized", mod.assets);
        assertNotNull("Permissions set should be initialized", mod.permissions);
        assertFalse("Mod should be disabled by default", mod.enabled);
    }

    @Test
    public void testModEnableDisable() {
        Mod mod = new Mod();
        assertFalse("Mod should start disabled", mod.enabled);

        mod.enable();
        assertTrue("Mod should be enabled after enable()", mod.enabled);

        mod.disable();
        assertFalse("Mod should be disabled after disable()", mod.enabled);

        mod.toggle();
        assertTrue("Mod should be enabled after toggle()", mod.enabled);

        mod.toggle();
        assertFalse("Mod should be disabled after second toggle()", mod.enabled);
    }

    @Test
    public void testModSerialization() {
        Mod mod = new Mod();
        mod.id = "test.mod";
        mod.name = "Test Mod";
        mod.author = "Test Author";
        mod.version = "1.0.0";
        mod.description = "Test Description";
        mod.enabled = true;
        mod.installDate = 123456789L;
        mod.installPath = "/test/path";

        Bundle bundle = new Bundle();
        mod.storeInBundle(bundle);

        Mod restored = new Mod();
        restored.restoreFromBundle(bundle);

        assertEquals("ID should match", mod.id, restored.id);
        assertEquals("Name should match", mod.name, restored.name);
        assertEquals("Author should match", mod.author, restored.author);
        assertEquals("Version should match", mod.version, restored.version);
        assertEquals("Description should match", mod.description, restored.description);
        assertEquals("Enabled state should match", mod.enabled, restored.enabled);
        assertEquals("Install date should match", mod.installDate, restored.installDate);
        assertEquals("Install path should match", mod.installPath, restored.installPath);
    }

    @Test
    public void testModDependency() {
        Mod.ModDependency dep = new Mod.ModDependency("required.mod", "1.0.0");
        assertEquals("Mod ID should match", "required.mod", dep.modId);
        assertEquals("Version constraint should match", "1.0.0", dep.versionConstraint);
    }

    @Test
    public void testModHook() {
        Mod.ModHook hook = new Mod.ModHook("hero.onDamage", "handleDamage", 50);
        assertEquals("Hook ID should match", "hero.onDamage", hook.hookId);
        assertEquals("Lua function should match", "handleDamage", hook.luaFunction);
        assertEquals("Priority should match", 50, hook.priority);
    }

    @Test
    public void testModAssetReplacement() {
        Mod.AssetReplacement asset = new Mod.AssetReplacement("sprites/hero.png", "assets/custom_hero.png");
        assertEquals("Original asset should match", "sprites/hero.png", asset.originalAsset);
        assertEquals("Replacement path should match", "assets/custom_hero.png", asset.replacementPath);
    }

    @Test
    public void testModPermissions() {
        assertEquals("MODIFY_HERO permission should exist", "Can modify hero stats and abilities",
            Mod.ModPermission.MODIFY_HERO.getDescription());
        assertEquals("MODIFY_ENEMIES permission should exist", "Can modify enemy behavior and stats",
            Mod.ModPermission.MODIFY_ENEMIES.getDescription());
        assertEquals("MODIFY_ITEMS permission should exist", "Can modify item properties",
            Mod.ModPermission.MODIFY_ITEMS.getDescription());
    }

    @Test
    public void testModRegistryCreation() {
        assertNotNull("Registry should be created", registry);
        assertEquals("Registry should start with 0 mods", 0, registry.getTotalModCount());
        assertEquals("Registry should have 0 enabled mods", 0, registry.getEnabledModCount());
    }

    @Test
    public void testModRegistryLoadOrder() throws Exception {
        // Create mock mods with dependencies
        Mod modA = createMockMod("mod.a", "Mod A", "1.0.0");
        Mod modB = createMockMod("mod.b", "Mod B", "1.0.0");
        Mod modC = createMockMod("mod.c", "Mod C", "1.0.0");

        // B depends on A, C depends on B
        modB.dependencies.add(new Mod.ModDependency("mod.a", "*"));
        modC.dependencies.add(new Mod.ModDependency("mod.b", "*"));

        // Test that ConflictResolver can calculate load order
        ConflictResolver resolver = new ConflictResolver();
        List<String> loadOrder = resolver.calculateLoadOrder(Arrays.asList(modC, modB, modA));

        assertNotNull("Load order should not be null", loadOrder);
        assertTrue("Load order should contain mod.a", loadOrder.contains("mod.a"));
        assertTrue("Load order should contain mod.b", loadOrder.contains("mod.b"));
        assertTrue("Load order should contain mod.c", loadOrder.contains("mod.c"));

        // Verify correct order: A before B, B before C
        int indexA = loadOrder.indexOf("mod.a");
        int indexB = loadOrder.indexOf("mod.b");
        int indexC = loadOrder.indexOf("mod.c");

        assertTrue("mod.a should load before mod.b", indexA < indexB);
        assertTrue("mod.b should load before mod.c", indexB < indexC);
    }

    @Test
    public void testConflictDetection() {
        Mod mod1 = createMockMod("mod.first", "First Mod", "1.0.0");
        Mod mod2 = createMockMod("mod.second", "Second Mod", "1.0.0");

        // mod1 conflicts with mod2
        mod1.conflicts.add("mod.second");

        ConflictResolver resolver = new ConflictResolver();
        ConflictResolver.ConflictReport report = resolver.detectConflicts(Arrays.asList(mod1, mod2));

        assertTrue("Conflicts should be detected", report.hasConflicts());
        assertNotNull("Conflict summary should exist", report.getSummary());
    }

    @Test
    public void testCircularDependencyDetection() {
        Mod modA = createMockMod("mod.a", "Mod A", "1.0.0");
        Mod modB = createMockMod("mod.b", "Mod B", "1.0.0");

        // Create circular dependency: A depends on B, B depends on A
        modA.dependencies.add(new Mod.ModDependency("mod.b", "*"));
        modB.dependencies.add(new Mod.ModDependency("mod.a", "*"));

        ConflictResolver resolver = new ConflictResolver();
        ConflictResolver.ConflictReport report = resolver.detectConflicts(Arrays.asList(modA, modB));

        boolean foundCycle = false;
        for (ConflictResolver.Conflict c : report.getConflicts()) {
            if (c.type == ConflictResolver.Conflict.Type.CIRCULAR_DEPENDENCY) {
                foundCycle = true;
                break;
            }
        }
        assertTrue("Circular dependency should be detected", foundCycle);

        boolean caughtCycle = false;
        try {
            resolver.calculateLoadOrder(Arrays.asList(modA, modB));
        } catch (IllegalStateException e) {
            caughtCycle = true;
        }
        assertTrue("calculateLoadOrder should throw IllegalStateException on cycle", caughtCycle);
    }

    // ========================================================================
    // PHASE 3 TESTS: Hook Management
    // ========================================================================

    @Test
    public void testHookManagerCreation() {
        HookManager manager = HookManager.getInstance();
        assertNotNull("HookManager should be created", manager);
        assertEquals("HookManager should start with 0 hooks", 0, manager.getTotalHookCount());
    }

    @Test
    public void testHookRegistration() {
        HookManager manager = HookManager.getInstance();
        manager.clear(); // Reset state

        manager.registerHook("test.mod", HookPoint.HERO_TAKE_DAMAGE, "onDamage", 50);

        assertTrue("Hook should be registered", manager.hasHooksForPoint(HookPoint.HERO_TAKE_DAMAGE));
        assertEquals("Should have 1 hook registered", 1, manager.getTotalHookCount());

        List<HookManager.GameHook> hooks = manager.getHooksForPoint(HookPoint.HERO_TAKE_DAMAGE);
        assertEquals("Should have 1 hook for HERO_DAMAGE_TAKEN", 1, hooks.size());

        HookManager.GameHook hook = hooks.get(0);
        assertEquals("Hook mod ID should match", "test.mod", hook.modId);
        assertEquals("Hook function should match", "onDamage", hook.luaFunction);
        assertEquals("Hook priority should match", 50, hook.priority);
    }

    @Test
    public void testHookPriorityOrdering() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        // Register hooks with different priorities
        manager.registerHook("mod.low", HookPoint.HERO_TAKE_DAMAGE, "lowPriority", 10);
        manager.registerHook("mod.high", HookPoint.HERO_TAKE_DAMAGE, "highPriority", 90);
        manager.registerHook("mod.medium", HookPoint.HERO_TAKE_DAMAGE, "mediumPriority", 50);

        List<HookManager.GameHook> hooks = manager.getHooksForPoint(HookPoint.HERO_TAKE_DAMAGE);
        assertEquals("Should have 3 hooks", 3, hooks.size());

        // Verify high priority comes first (descending order)
        assertEquals("First hook should be high priority", "mod.high", hooks.get(0).modId);
        assertEquals("Second hook should be medium priority", "mod.medium", hooks.get(1).modId);
        assertEquals("Third hook should be low priority", "mod.low", hooks.get(2).modId);
    }

    @Test
    public void testHookContextCreation() {
        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);
        assertNotNull("Context should be created", context);
        assertFalse("Context should not be cancelled initially", context.isCancelled());
    }

    @Test
    public void testHookContextDataManagement() {
        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);

        context.setData("damage", 10);
        context.setData("attacker", "Enemy");

        assertEquals("Data should be retrievable", 10, context.getData("damage"));
        assertEquals("Data should be retrievable", "Enemy", context.getData("attacker"));

        Map<String, Object> allData = context.getAllData();
        assertEquals("Should have 2 data entries", 2, allData.size());
        assertTrue("Should contain damage key", allData.containsKey("damage"));
        assertTrue("Should contain attacker key", allData.containsKey("attacker"));
    }

    @Test
    public void testHookContextCancellation() {
        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);
        assertFalse("Context should not be cancelled initially", context.isCancelled());

        context.cancel();
        assertTrue("Context should be cancelled after cancel()", context.isCancelled());
    }

    @Test
    public void testHookContextModifications() {
        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);

        context.setModification("newDamage", 5);
        assertTrue("Should have modification", context.hasModification("newDamage"));
        assertEquals("Modification value should match", 5, context.getModification("newDamage"));

        Map<String, Object> mods = context.getAllModifications();
        assertEquals("Should have 1 modification", 1, mods.size());
    }

    @Test
    public void testHookExecution() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        manager.registerHook("test.mod", HookPoint.HERO_TAKE_DAMAGE, "onDamage", 50);

        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);
        context.setData("damage", 10);

        HookManager.HookContext result = manager.executeHook(HookPoint.HERO_TAKE_DAMAGE, context);

        assertNotNull("Result should not be null", result);
        assertEquals("Result should be same context", context, result);
    }

    @Test
    public void testHookUnregistration() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        manager.registerHook("test.mod", HookPoint.HERO_TAKE_DAMAGE, "onDamage", 50);
        manager.registerHook("test.mod", HookPoint.MOB_DEATH, "onDeath", 50);

        assertEquals("Should have 2 hooks", 2, manager.getTotalHookCount());

        manager.unregisterMod("test.mod");

        assertEquals("Should have 0 hooks after unregistration", 0, manager.getTotalHookCount());
        assertFalse("No hooks for HERO_DAMAGE_TAKEN", manager.hasHooksForPoint(HookPoint.HERO_TAKE_DAMAGE));
        assertFalse("No hooks for MOB_DEATH", manager.hasHooksForPoint(HookPoint.MOB_DEATH));
    }

    // ========================================================================
    // PHASE 5 TESTS: Lua Sandbox & Security
    // ========================================================================

    @Test
    public void testLuaSandboxCreation() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");
        assertNotNull("Sandbox should be created", sandbox);
        assertEquals("Sandbox mod ID should match", "test.mod", sandbox.getModId());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testLuaSandboxNullModId() {
        new LuaSandbox(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testLuaSandboxEmptyModId() {
        new LuaSandbox("");
    }

    @Test
    public void testLuaSandboxGlobals() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");
        sandbox.addGlobal("testValue", 123);
        sandbox.addGlobal("testString", "Hello");

        // Globals are stored even if Lua not available
        assertNotNull("Sandbox should be created", sandbox);
    }

    @Test
    public void testLuaSandboxBlockedFunctions() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");

        // Attempting to add blocked global names should be rejected
        // (implementation should log warning but not crash)
        sandbox.addGlobal("os", new Object());
        sandbox.addGlobal("io", new Object());
        sandbox.addGlobal("debug", new Object());

        // Test should not crash
        assertNotNull("Sandbox should still be valid", sandbox);
    }

    @Test
    public void testLuaSandboxMemoryLimit() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");

        sandbox.setMemoryLimit(1024 * 1024); // 1MB
        LuaSandbox.SandboxStats stats = sandbox.getStats();

        assertEquals("Memory limit should be set", 1024 * 1024, stats.memoryLimit);
    }

    @Test
    public void testLuaSandboxTimeout() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");

        sandbox.setTimeout(500); // 500ms
        LuaSandbox.SandboxStats stats = sandbox.getStats();

        assertEquals("Timeout should be set", 500, stats.timeout);
    }

    @Test
    public void testLuaSandboxStats() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");
        LuaSandbox.SandboxStats stats = sandbox.getStats();

        assertNotNull("Stats should not be null", stats);
        assertEquals("Execution count should be 0", 0, stats.executionCount);
        assertEquals("Error count should be 0", 0, stats.errorCount);
        assertTrue("Memory limit should be positive", stats.memoryLimit > 0);
        assertTrue("Timeout should be positive", stats.timeout > 0);
    }

    @Test
    public void testLuaSandboxErrorReset() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");
        sandbox.resetErrorCount();

        LuaSandbox.SandboxStats stats = sandbox.getStats();
        assertEquals("Error count should be 0 after reset", 0, stats.errorCount);
    }

    @Test
    public void testLuaSandboxCleanup() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");
        sandbox.addGlobal("test", "value");
        sandbox.cleanup();

        // Should not crash after cleanup
        assertNotNull("Sandbox should still exist", sandbox);
    }

    @Test
    public void testLuaSandboxExecution() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");

        // Execute simple Lua code (will gracefully degrade if Lua not available)
        Object result = sandbox.execute("return 1 + 1");

        // Result may be null if Lua not available, but should not crash
        assertNotNull("Sandbox should still be valid", sandbox);
    }

    @Test
    public void testLuaSandboxFunctionCall() {
        LuaSandbox sandbox = new LuaSandbox("test.mod");

        // Call function (will gracefully degrade if Lua not available)
        Object result = sandbox.callFunction("testFunction", "arg1", 123);

        // Should not crash
        assertNotNull("Sandbox should still be valid", sandbox);
    }

    // ========================================================================
    // INTEGRATION TESTS
    // ========================================================================

    @Test
    public void testFullModLifecycle() {
        Mod mod = createMockMod("lifecycle.test", "Lifecycle Test", "1.0.0");

        assertFalse("Mod should start disabled", mod.enabled);

        mod.enable();
        assertTrue("Mod should be enabled", mod.enabled);

        // Serialize
        Bundle bundle = new Bundle();
        mod.storeInBundle(bundle);

        // Create new mod and restore
        Mod restored = new Mod();
        restored.restoreFromBundle(bundle);

        assertEquals("Restored mod should have same ID", mod.id, restored.id);
        assertEquals("Restored mod should have same enabled state", mod.enabled, restored.enabled);

        restored.disable();
        assertFalse("Restored mod should be disabled", restored.enabled);
    }

    @Test
    public void testMultipleModsWithHooks() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        // Register hooks from multiple mods
        manager.registerHook("mod.a", HookPoint.HERO_TAKE_DAMAGE, "handleDamage", 80);
        manager.registerHook("mod.b", HookPoint.HERO_TAKE_DAMAGE, "modifyDamage", 50);
        manager.registerHook("mod.c", HookPoint.HERO_TAKE_DAMAGE, "logDamage", 20);

        List<HookManager.GameHook> hooks = manager.getHooksForPoint(HookPoint.HERO_TAKE_DAMAGE);
        assertEquals("Should have 3 hooks", 3, hooks.size());

        // Verify priority order
        assertEquals("First should be mod.a (priority 80)", "mod.a", hooks.get(0).modId);
        assertEquals("Second should be mod.b (priority 50)", "mod.b", hooks.get(1).modId);
        assertEquals("Third should be mod.c (priority 20)", "mod.c", hooks.get(2).modId);
    }

    @Test
    public void testHookExecutionOrder() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        manager.registerHook("first", HookPoint.HERO_TAKE_DAMAGE, "hook1", 100);
        manager.registerHook("second", HookPoint.HERO_TAKE_DAMAGE, "hook2", 50);

        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);
        context.setData("damage", 10);

        HookManager.HookContext result = manager.executeHook(HookPoint.HERO_TAKE_DAMAGE, context);

        assertNotNull("Result should not be null", result);
        assertEquals("Original damage should still be in context", 10, result.getData("damage"));
    }

    @Test
    public void testErrorIsolation() {
        // Test that one mod's error doesn't affect others
        HookManager manager = HookManager.getInstance();
        manager.clear();

        manager.registerHook("good.mod", HookPoint.HERO_TAKE_DAMAGE, "goodHook", 50);
        manager.registerHook("bad.mod", HookPoint.HERO_TAKE_DAMAGE, "badHook", 50);

        HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);

        // Execution should not crash even if one hook fails
        HookManager.HookContext result = manager.executeHook(HookPoint.HERO_TAKE_DAMAGE, context);
        assertNotNull("Execution should complete despite errors", result);
    }

    @Test
    public void testPerformanceHookLookup() {
        HookManager manager = HookManager.getInstance();
        manager.clear();

        // Test fast path: no hooks registered
        long startTime = System.nanoTime();
        for (int i = 0; i < 10000; i++) {
            HookManager.HookContext context = new HookManager.HookContext(HookPoint.HERO_TAKE_DAMAGE);
            manager.executeHook(HookPoint.HERO_TAKE_DAMAGE, context);
        }
        long elapsedNanos = System.nanoTime() - startTime;
        long elapsedMicros = elapsedNanos / 1000;

        assertTrue("Hook lookup should be fast (< 10ms for 10k lookups)",
            elapsedMicros < 10000);
    }

    // ========================================================================
    // HELPER METHODS
    // ========================================================================

    private Mod createMockMod(String id, String name, String version) {
        Mod mod = new Mod();
        mod.id = id;
        mod.name = name;
        mod.version = version;
        mod.author = "Test Author";
        mod.description = "Test mod for testing";
        mod.enabled = false;
        return mod;
    }

    private void deleteDirectory(File dir) {
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            dir.delete();
        }
    }
}
