--[[
  ============================================================================
  MOD TEMPLATE
  ============================================================================

  This template provides a starting point for creating Shattered Pixel Dungeon mods.

  INSTRUCTIONS:
  1. Customize metadata.json with your mod's information
  2. Replace the example functions below with your own logic
  3. Remove unused hooks and functions
  4. Test thoroughly before distributing

  DOCUMENTATION:
  - Mod Developer Guide: docs/MOD_DEVELOPER_GUIDE.md
  - Hook Reference: docs/HOOK_REFERENCE.md
  - API Reference: docs/API_REFERENCE.md

  ============================================================================
]]

-- ============================================================================
-- CONFIGURATION
-- ============================================================================

-- Mod version (update this when you release new versions)
local MOD_VERSION = "1.0.0"

-- Debug mode (set to false for production)
local DEBUG_MODE = true

-- Mod settings (customize these for your mod)
local SETTINGS = {
    damageMultiplier = 1.5,      -- Example: damage bonus
    goldBonus = 2.0,              -- Example: gold multiplier
    enableSounds = true,          -- Example: sound toggle
    enableLogging = true          -- Example: logging toggle
}

-- ============================================================================
-- INITIALIZATION
-- ============================================================================

--[[
  onLoad()

  Called when the mod is loaded by the game.
  Use this to:
  - Initialize persistent data
  - Register hooks
  - Set up mod state
  - Log startup messages
]]
function onLoad()
    log("=== Mod Template v" .. MOD_VERSION .. " ===")
    log("Loading mod...")

    -- Initialize persistent data (first time only)
    initializePersistentData()

    -- Register all hooks
    registerAllHooks()

    log("Mod loaded successfully!")

    -- Optional: Play sound to confirm loading
    if SETTINGS.enableSounds then
        spd.playSound("ITEM")
    end
end

--[[
  initializePersistentData()

  Sets up default values for persistent data.
  Only runs on first load (checks for "initialized" flag).
]]
function initializePersistentData()
    -- Check if already initialized
    if spd.getModDataValue("initialized") then
        log("Loading existing data...")
        return
    end

    log("Initializing persistent data...")

    -- Set defaults
    spd.setModData("initialized", true)
    spd.setModData("version", MOD_VERSION)
    spd.setModData("totalRuns", 0)
    spd.setModData("totalKills", 0)
    spd.setModData("totalGold", 0)
    spd.setModData("highScore", 0)

    -- Add your own persistent data here
    -- Example:
    -- spd.setModData("achievementUnlocked", false)
    -- spd.setModData("customSetting", 100)

    log("Data initialized")
end

--[[
  registerAllHooks()

  Registers all hook functions with the game.
  Add or remove hooks based on what your mod needs.
]]
function registerAllHooks()
    log("Registering hooks...")

    -- Game state hooks
    spd.registerHook("GAME_START", "onGameStart")
    spd.registerHook("GAME_SAVE", "onGameSave")
    spd.registerHook("GAME_LOAD", "onGameLoad")
    spd.registerHook("GAME_WIN", "onGameWin")

    -- Hero hooks
    spd.registerHook("HERO_LEVEL_UP", "onHeroLevelUp")
    spd.registerHook("HERO_TAKE_DAMAGE", "onHeroTakeDamage")
    spd.registerHook("HERO_ATTACK", "onHeroAttack")

    -- Enemy hooks
    spd.registerHook("MOB_SPAWN", "onMobSpawn")
    spd.registerHook("MOB_DEATH", "onMobDeath")

    -- Level hooks
    spd.registerHook("LEVEL_ENTER", "onLevelEnter")
    spd.registerHook("DEPTH_CHANGE", "onDepthChange")
    spd.registerHook("BOSS_DEFEATED", "onBossDefeated")

    -- Item hooks
    spd.registerHook("ITEM_DROP", "onItemDrop")

    -- Combat hooks (with priority)
    spd.registerHookWithPriority("DAMAGE_CALCULATE", "onDamageCalculate", 50)

    -- Add more hooks as needed
    -- See docs/HOOK_REFERENCE.md for all available hooks

    log("Hooks registered")
end

-- ============================================================================
-- GAME STATE HOOKS
-- ============================================================================

--[[
  onGameStart(context)

  Called when a new game begins.
  Use for:
  - Resetting run-specific data
  - Initial bonuses/penalties
  - Logging game start
]]
function onGameStart(context)
    log("=== Game Started ===")

    -- Increment run counter
    local runs = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", runs + 1)

    log("Run #" .. (runs + 1))

    -- Log hero info
    local heroClass = context:getData("heroClass")
    log("Hero: " .. heroClass)

    -- Reset run-specific data
    spd.setModData("currentRunKills", 0)
    spd.setModData("currentRunGold", 0)

    -- Example: Apply starting bonus
    -- spd.modifyPlayerDamage(SETTINGS.damageMultiplier)
    -- log("Damage bonus applied: " .. SETTINGS.damageMultiplier .. "x")
}

--[[
  onGameSave(context)

  Called when the game is saving.
  Use for:
  - Saving temporary state
  - Logging save events
]]
function onGameSave(context)
    debug("Game saved at depth " .. context:getData("depth"))

    -- You can save additional state here if needed
    -- Most data should use spd.setModData() which persists automatically
end

--[[
  onGameLoad(context)

  Called when a save is loaded.
  Use for:
  - Migrating old data
  - Logging load events
  - Reapplying state
]]
function onGameLoad(context)
    log("Game loaded")

    -- Check for version changes
    local savedVersion = spd.getModDataValue("version")
    if savedVersion ~= MOD_VERSION then
        log("Version changed: " .. (savedVersion or "none") .. " -> " .. MOD_VERSION)
        spd.setModData("version", MOD_VERSION)

        -- Perform data migration if needed
        -- migrateData(savedVersion, MOD_VERSION)
    end
end

--[[
  onGameWin(context)

  Called when the player wins the game.
  Use for:
  - Victory statistics
  - Achievements
  - Final scoring
]]
function onGameWin(context)
    log("=== VICTORY! ===")

    local level = context:getData("heroLevel")
    local gold = context:getData("gold")
    local playTime = context:getData("playTime")

    log("Level: " .. level)
    log("Gold: " .. gold)
    log("Time: " .. playTime .. " minutes")

    -- Track victories
    local wins = spd.getModDataValue("totalWins") or 0
    spd.setModData("totalWins", wins + 1)

    if SETTINGS.enableSounds then
        spd.playSound("BADGE")
    end
}

-- ============================================================================
-- HERO HOOKS
-- ============================================================================

--[[
  onHeroLevelUp(context)

  Called before the hero levels up.

  Available context data:
  - oldLevel: Current level
  - newLevel: Level after leveling up
  - experience: Total XP

  Can modify:
  - healthBonus: Additional max HP gain

  Can cancel: Yes
]]
function onHeroLevelUp(context)
    local oldLevel = context:getData("oldLevel")
    local newLevel = context:getData("newLevel")

    log("Level up: " .. oldLevel .. " -> " .. newLevel)

    -- Example: Bonus HP every 5 levels
    if newLevel % 5 == 0 then
        context:setModification("healthBonus", 10)
        log("Milestone bonus: +10 max HP!")

        if SETTINGS.enableSounds then
            spd.playSound("BADGE")
        end
    end

    -- Example: Damage scaling by level
    -- local damageBonus = 1 + (newLevel * 0.02)
    -- spd.modifyPlayerDamage(damageBonus)
}

--[[
  onHeroTakeDamage(context)

  Called before hero takes damage.

  Available context data:
  - damage: Incoming damage
  - damageType: Type of damage
  - source: What's dealing damage
  - currentHealth: Hero's current HP

  Can modify:
  - damage: Modify damage amount

  Can cancel: Yes (negates all damage)
]]
function onHeroTakeDamage(context)
    local damage = context:getData("damage")
    local source = context:getData("source")
    local hp = context:getData("currentHealth")

    debug("Taking " .. damage .. " damage from " .. source)

    -- Example: Reduce damage when low health
    if hp < 30 then
        local reducedDamage = damage * 0.7
        context:setModification("damage", reducedDamage)
        log("Low health protection: damage reduced")
    end

    -- Example: One-time death prevention
    -- if hp - damage <= 0 then
    --     local hasRevive = spd.getModDataValue("modRevive")
    --     if hasRevive then
    --         context:cancel()
    --         spd.setModData("modRevive", false)
    --         log("Death prevented!")
    --     end
    -- end
}

--[[
  onHeroAttack(context)

  Called before hero attacks.

  Available context data:
  - target: Enemy being attacked
  - weaponName: Equipped weapon
  - baseDamage: Base damage value

  Can modify:
  - baseDamage: Modify damage
  - accuracy: Modify hit chance

  Can cancel: Yes
]]
function onHeroAttack(context)
    local target = context:getData("target")
    local damage = context:getData("baseDamage")

    debug("Attacking " .. target .. " for " .. damage .. " base damage")

    -- Example: Bonus damage to specific enemies
    -- if string.find(target, "Rat") then
    --     context:setModification("baseDamage", damage * 1.5)
    --     log("Rat slayer bonus!")
    -- end
}

-- ============================================================================
-- ENEMY HOOKS
-- ============================================================================

--[[
  onMobSpawn(context)

  Called when an enemy spawns.

  Available context data:
  - mobType: Enemy class name
  - mobName: Display name
  - depth: Current depth
  - health: Base health

  Can modify:
  - health: Modify HP
  - damage: Modify damage
  - accuracy: Modify hit chance
  - evasion: Modify dodge

  Can cancel: Yes (prevents spawn)
]]
function onMobSpawn(context)
    local name = context:getData("mobName")
    local depth = context:getData("depth")
    local hp = context:getData("health")

    debug("Spawned " .. name .. " at depth " .. depth)

    -- Example: Scale enemy HP with depth
    -- local multiplier = 1 + (depth * 0.05)
    -- context:setModification("health", hp * multiplier)
}

--[[
  onMobDeath(context)

  Called when an enemy dies.

  Available context data:
  - mobName: Enemy name
  - mobType: Enemy class
  - depth: Current depth
  - experience: XP reward
  - goldDrop: Gold dropped

  Can modify:
  - experience: Modify XP reward
  - goldDrop: Modify gold reward

  Cannot cancel
]]
function onMobDeath(context)
    local name = context:getData("mobName")
    local xp = context:getData("experience")
    local gold = context:getData("goldDrop") or 0

    debug(name .. " killed (+" .. xp .. " XP, +" .. gold .. " gold)")

    -- Track kills
    local kills = spd.getModDataValue("currentRunKills") or 0
    spd.setModData("currentRunKills", kills + 1)

    local totalKills = spd.getModDataValue("totalKills") or 0
    spd.setModData("totalKills", totalKills + 1)

    -- Example: Bonus gold from all kills
    if gold > 0 and SETTINGS.goldBonus > 1 then
        local bonusGold = gold * SETTINGS.goldBonus
        context:setModification("goldDrop", bonusGold)
        debug("Gold bonus: " .. gold .. " -> " .. bonusGold)
    end

    -- Example: Achievement check
    if totalKills + 1 == 100 then
        log("Achievement: 100 enemies defeated!")
        if SETTINGS.enableSounds then
            spd.playSound("BADGE")
        end
    end
}

-- ============================================================================
-- LEVEL HOOKS
-- ============================================================================

--[[
  onLevelEnter(context)

  Called when hero enters a level.

  Available context data:
  - depth: Current depth
  - isNewLevel: true if newly generated
  - levelType: Level type string

  Cannot modify or cancel
]]
function onLevelEnter(context)
    local depth = context:getData("depth")
    local isNew = context:getData("isNewLevel")
    local type = context:getData("levelType")

    if isNew then
        log("Entered new " .. type .. " (depth " .. depth .. ")")
    else
        log("Returned to depth " .. depth)
    end

    -- Example: Depth-based bonuses
    -- if depth > 15 then
    --     spd.modifyPlayerDamage(1.2)
    --     log("Deep floor bonus: +20% damage")
    -- end
}

--[[
  onDepthChange(context)

  Called when depth changes.

  Available context data:
  - oldDepth: Previous depth
  - newDepth: New depth
  - ascending: true if going up

  Cannot modify or cancel
]]
function onDepthChange(context)
    local oldDepth = context:getData("oldDepth")
    local newDepth = context:getData("newDepth")
    local ascending = context:getData("ascending")

    if ascending then
        log("Ascending: " .. oldDepth .. " -> " .. newDepth)
    else
        log("Descending: " .. oldDepth .. " -> " .. newDepth)
    end
}

--[[
  onBossDefeated(context)

  Called when a boss is defeated.

  Available context data:
  - bossName: Boss name
  - depth: Boss floor
  - goldDrop: Gold reward
  - damageTaken: Damage taken during fight

  Can modify:
  - goldDrop: Modify gold reward

  Cannot cancel
]]
function onBossDefeated(context)
    local boss = context:getData("bossName")
    local gold = context:getData("goldDrop")
    local damaged = context:getData("damageTaken")

    log("=== " .. boss .. " DEFEATED! ===")

    -- Example: Flawless victory bonus
    if damaged == 0 then
        local bonusGold = gold * 2
        context:setModification("goldDrop", bonusGold)
        log("Flawless victory! Gold doubled!")

        if SETTINGS.enableSounds then
            spd.playSound("BADGE")
        end
    end
}

-- ============================================================================
-- ITEM HOOKS
-- ============================================================================

--[[
  onItemDrop(context)

  Called when an item is generated.

  Available context data:
  - itemType: Item class name
  - itemCategory: Category (WEAPON, ARMOR, etc.)
  - quantity: Stack size
  - upgradeLevel: Upgrade level
  - depth: Current depth

  Can modify:
  - quantity: Stack size
  - upgradeLevel: Upgrade level

  Can cancel: Yes
]]
function onItemDrop(context)
    local itemType = context:getData("itemType")
    local category = context:getData("itemCategory")
    local depth = context:getData("depth")

    debug("Item drop: " .. itemType .. " (" .. category .. ") at depth " .. depth)

    -- Example: Better items in deep floors
    -- if depth > 15 and category == "WEAPON" then
    --     local upgrade = context:getData("upgradeLevel") or 0
    --     context:setModification("upgradeLevel", upgrade + 1)
    --     log("Deep floor bonus: +1 upgrade")
    -- end
}

-- ============================================================================
-- COMBAT HOOKS
-- ============================================================================

--[[
  onDamageCalculate(context)

  Called during damage calculation.

  Available context data:
  - attacker: Who's attacking
  - defender: Who's defending
  - damage: Base damage
  - damageType: Damage type
  - isHeroAttacking: true if hero attacking

  Can modify:
  - damage: Modify damage amount

  Cannot cancel
]]
function onDamageCalculate(context)
    local attacker = context:getData("attacker")
    local defender = context:getData("defender")
    local damage = context:getData("damage")
    local isHero = context:getData("isHeroAttacking")

    debug("Damage calc: " .. attacker .. " -> " .. defender .. " (" .. damage .. ")")

    -- Check if already modified by other mods
    if context:hasModification("damage") then
        damage = context:getModification("damage")
    end

    -- Example: Hero damage scaling
    if isHero then
        local depth = spd.getCurrentDepth()
        local multiplier = 1 + (depth * 0.02)  -- 2% per depth
        context:setModification("damage", damage * multiplier)
    end
}

-- ============================================================================
-- UTILITY FUNCTIONS
-- ============================================================================

--[[
  log(message)

  Logs an informational message.
  Respects SETTINGS.enableLogging.
]]
function log(message)
    if SETTINGS.enableLogging then
        spd.logMessage(message)
    end
end

--[[
  debug(message)

  Logs a debug message.
  Only outputs if DEBUG_MODE is true.
]]
function debug(message)
    if DEBUG_MODE and SETTINGS.enableLogging then
        spd.logMessage("[DEBUG] " .. message)
    end
end

--[[
  warn(message)

  Logs a warning message.
  Always outputs (ignores enableLogging).
]]
function warn(message)
    spd.logWarning(message)
end

-- ============================================================================
-- CUSTOM FUNCTIONS
-- ============================================================================

-- Add your own custom functions here
-- Examples:

--[[
function calculateBonus(baseValue, multiplier)
    return baseValue * multiplier
end

function isLowHealth()
    local hp = spd.getHeroHealth()
    local maxHP = spd.getHeroMaxHealth()
    return (hp / maxHP) < 0.3
end

function hasItem(itemName)
    return spd.getItemCount(itemName) > 0
end
]]

-- ============================================================================
-- INITIALIZATION
-- ============================================================================

-- Start the mod
onLoad()

--[[
  ============================================================================
  END OF TEMPLATE
  ============================================================================

  NEXT STEPS:
  1. Customize metadata.json with your mod details
  2. Modify the functions above for your mod's behavior
  3. Add new functions as needed
  4. Remove unused hooks
  5. Test thoroughly
  6. Package as ZIP and distribute

  RESOURCES:
  - Developer Guide: docs/MOD_DEVELOPER_GUIDE.md
  - Hook Reference: docs/HOOK_REFERENCE.md
  - API Reference: docs/API_REFERENCE.md

  TIPS:
  - Start simple and add features gradually
  - Test each feature before adding more
  - Use debug logging extensively
  - Check logs for errors
  - Ask for help in community forums

  Good luck with your mod!
  ============================================================================
]]
