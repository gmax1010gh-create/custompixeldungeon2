package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.shatteredpixel.shatteredpixeldungeon.Assets;

/**
 * Example test class demonstrating LuaSandbox and LuaGameAPI integration.
 * This is NOT part of the main codebase - it's a reference example.
 *
 * To use this in production, integrate the code into ModInitializer.java
 */
public class Phase5TestExample {

    /**
     * Example 1: Basic sandbox initialization and execution
     */
    public static void testBasicExecution() {
        System.out.println("=== Test 1: Basic Execution ===");

        // Create sandbox for a mod
        LuaSandbox sandbox = new LuaSandbox("com.example.testmod");

        // Execute simple Lua code
        Object result1 = sandbox.execute("return 1 + 1");
        System.out.println("1 + 1 = " + result1);

        // Execute string concatenation
        Object result2 = sandbox.execute("return 'Hello' .. ' ' .. 'World'");
        System.out.println("String concat: " + result2);

        // Check stats
        LuaSandbox.SandboxStats stats = sandbox.getStats();
        System.out.println(stats);

        sandbox.cleanup();
    }

    /**
     * Example 2: Game API integration
     */
    public static void testGameAPI() {
        System.out.println("\n=== Test 2: Game API ===");

        // Create sandbox and API
        LuaSandbox sandbox = new LuaSandbox("com.example.testmod");
        LuaGameAPI api = new LuaGameAPI("com.example.testmod");

        // Inject API into sandbox as 'spd' global
        sandbox.addGlobal("spd", api);

        // Execute Lua code that uses the API
        String luaCode =
            "local level = spd.getHeroLevel()\n" +
            "local hp = spd.getHeroHealth()\n" +
            "local depth = spd.getCurrentDepth()\n" +
            "spd.logMessage('Hero stats - Level: ' .. level .. ', HP: ' .. hp .. ', Depth: ' .. depth)\n" +
            "return 'API test complete'";

        Object result = sandbox.execute(luaCode);
        System.out.println("Lua execution result: " + result);

        // Test API directly from Java
        System.out.println("Hero level: " + api.getHeroLevel());
        System.out.println("Current depth: " + api.getCurrentDepth());
        System.out.println("Level type: " + api.getCurrentLevelType());

        sandbox.cleanup();
    }

    /**
     * Example 3: Hook registration
     */
    public static void testHookRegistration() {
        System.out.println("\n=== Test 3: Hook Registration ===");

        LuaSandbox sandbox = new LuaSandbox("com.example.testmod");
        LuaGameAPI api = new LuaGameAPI("com.example.testmod");
        sandbox.addGlobal("spd", api);

        // Lua code that registers hooks
        String luaCode =
            "function onLoad()\n" +
            "    spd.logMessage('Mod loading...')\n" +
            "    spd.registerHook('HERO_LEVEL_UP', 'onLevelUp')\n" +
            "    spd.registerHook('ENEMY_DIED', 'onEnemyKilled')\n" +
            "    return 'Hooks registered'\n" +
            "end\n" +
            "\n" +
            "function onLevelUp()\n" +
            "    local level = spd.getHeroLevel()\n" +
            "    spd.logMessage('Hero reached level ' .. level)\n" +
            "    spd.playSound('LEVELUP')\n" +
            "end\n" +
            "\n" +
            "function onEnemyKilled()\n" +
            "    spd.playSound('GOLD')\n" +
            "end";

        // Load the code
        sandbox.execute(luaCode);

        // Call the onLoad function
        Object result = sandbox.callFunction("onLoad");
        System.out.println("onLoad() returned: " + result);

        // Simulate calling hooks
        sandbox.callFunction("onLevelUp");
        sandbox.callFunction("onEnemyKilled");

        sandbox.cleanup();
    }

    /**
     * Example 4: Security testing
     */
    public static void testSecurity() {
        System.out.println("\n=== Test 4: Security ===");

        LuaSandbox sandbox = new LuaSandbox("com.example.securitytest");
        LuaGameAPI api = new LuaGameAPI("com.example.securitytest");
        sandbox.addGlobal("spd", api);

        // Test 1: Blocked function (should fail gracefully)
        System.out.println("Testing blocked function 'os.exit()'...");
        Object result1 = sandbox.execute("os.exit()");
        System.out.println("Result: " + result1 + " (should be null)");

        // Test 2: Invalid sound (should be rejected)
        System.out.println("\nTesting invalid sound...");
        boolean played1 = api.playSound("hack.mp3");
        System.out.println("Invalid sound played: " + played1 + " (should be false)");

        // Test 3: Valid sound (should work)
        System.out.println("\nTesting valid sound...");
        boolean played2 = api.playSound(Assets.Sounds.CLICK);
        System.out.println("Valid sound played: " + played2 + " (should be true)");

        // Test 4: Timeout (should fail gracefully)
        System.out.println("\nTesting timeout...");
        sandbox.setTimeout(50); // 50ms timeout
        Object result2 = sandbox.execute("while true do end");
        System.out.println("Infinite loop result: " + result2 + " (should be null after timeout)");

        // Test 5: Verify sandbox still works after errors
        System.out.println("\nTesting recovery...");
        Object result3 = sandbox.execute("return 'Still working'");
        System.out.println("Recovery test: " + result3);

        sandbox.cleanup();
    }

    /**
     * Example 5: Persistence
     */
    public static void testPersistence() {
        System.out.println("\n=== Test 5: Persistence ===");

        LuaSandbox sandbox = new LuaSandbox("com.example.persistencetest");
        LuaGameAPI api = new LuaGameAPI("com.example.persistencetest");
        sandbox.addGlobal("spd", api);

        // Lua code that uses persistence
        String luaCode =
            "function trackKills()\n" +
            "    local kills = spd.getModDataValue('kills')\n" +
            "    if kills == nil then\n" +
            "        kills = 0\n" +
            "    end\n" +
            "    kills = kills + 1\n" +
            "    spd.setModData('kills', kills)\n" +
            "    spd.logMessage('Total kills: ' .. kills)\n" +
            "    return kills\n" +
            "end";

        sandbox.execute(luaCode);

        // Simulate multiple kills
        for (int i = 1; i <= 5; i++) {
            Object kills = sandbox.callFunction("trackKills");
            System.out.println("After kill " + i + ": " + kills + " total");
        }

        // Verify data stored
        System.out.println("\nStored data: " + api.getModData());

        sandbox.cleanup();
    }

    /**
     * Example 6: Full mod initialization
     */
    public static void testFullModInitialization() {
        System.out.println("\n=== Test 6: Full Mod Initialization ===");

        String modId = "com.example.damagebooster";

        // Step 1: Create sandbox
        LuaSandbox sandbox = new LuaSandbox(modId);
        sandbox.setTimeout(100);
        sandbox.setMemoryLimit(50 * 1024 * 1024);

        // Step 2: Create and inject API
        LuaGameAPI api = new LuaGameAPI(modId);
        sandbox.addGlobal("spd", api);

        // Step 3: Load mod code (this would come from mod ZIP)
        String modCode =
            "-- Damage Booster Mod v1.0\n" +
            "-- Increases player damage after level 5\n" +
            "\n" +
            "function onLoad()\n" +
            "    spd.logMessage('Damage Booster Mod loaded!')\n" +
            "    spd.registerHook('HERO_LEVEL_UP', 'onHeroLevelUp')\n" +
            "    spd.setModData('enabled', false)\n" +
            "    return 'Mod initialized successfully'\n" +
            "end\n" +
            "\n" +
            "function onHeroLevelUp()\n" +
            "    local level = spd.getHeroLevel()\n" +
            "    \n" +
            "    if level >= 5 then\n" +
            "        local enabled = spd.getModDataValue('enabled')\n" +
            "        if not enabled then\n" +
            "            spd.modifyPlayerDamage(1.5)\n" +
            "            spd.logMessage('Damage boost activated! (+50%)')\n" +
            "            spd.playSound('LEVELUP')\n" +
            "            spd.setModData('enabled', true)\n" +
            "        end\n" +
            "    end\n" +
            "end";

        // Step 4: Execute mod code
        sandbox.execute(modCode);

        // Step 5: Call onLoad
        Object result = sandbox.callFunction("onLoad");
        System.out.println("Mod initialization result: " + result);

        // Step 6: Simulate level up
        System.out.println("\nSimulating level 5 achievement...");
        sandbox.callFunction("onHeroLevelUp");

        // Step 7: Check damage multiplier
        System.out.println("Damage multiplier: " + api.getPlayerDamageMultiplier());

        // Step 8: Get stats
        LuaSandbox.SandboxStats stats = sandbox.getStats();
        System.out.println("Sandbox stats: " + stats);

        sandbox.cleanup();
    }

    /**
     * Main method to run all tests
     */
    public static void main(String[] args) {
        System.out.println("=================================");
        System.out.println("PHASE 5: Lua Sandbox & Game API");
        System.out.println("Integration Test Suite");
        System.out.println("=================================\n");

        try {
            testBasicExecution();
            testGameAPI();
            testHookRegistration();
            testSecurity();
            testPersistence();
            testFullModInitialization();

            System.out.println("\n=================================");
            System.out.println("All tests completed successfully!");
            System.out.println("=================================");

        } catch (Exception e) {
            System.err.println("Test failed with error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
