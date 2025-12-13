# Mod Developer Guide
## Complete Guide to Creating Shattered Pixel Dungeon Mods

**Version:** 1.0.0
**Compatible with:** Shattered Pixel Dungeon v3.2.4
**Last Updated:** November 2025

---

## Table of Contents

1. [Getting Started](#getting-started)
2. [Mod Manifest (metadata.json)](#mod-manifest-metadatajson)
3. [Lua Scripting Basics](#lua-scripting-basics)
4. [Hook System](#hook-system)
5. [Game API Reference](#game-api-reference)
6. [Security and Restrictions](#security-and-restrictions)
7. [Common Mod Patterns](#common-mod-patterns)
8. [Testing and Debugging](#testing-and-debugging)
9. [Distributing Your Mod](#distributing-your-mod)
10. [Troubleshooting](#troubleshooting)

---

## Getting Started

### Prerequisites

Before you begin creating mods, you'll need:

1. **Text Editor**: Any text editor that can edit `.lua` and `.json` files
   - Recommended: Visual Studio Code, Sublime Text, Notepad++
   - VS Code users: Install the Lua extension for syntax highlighting

2. **ZIP Tool**: Software to create and extract ZIP archives
   - Windows: Built-in ZIP support or 7-Zip
   - macOS: Built-in Archive Utility or The Unarchiver
   - Linux: zip/unzip command-line tools

3. **Basic Programming Knowledge**: Familiarity with:
   - Basic programming concepts (variables, functions, conditionals)
   - JSON file format
   - Optional: Lua programming language (we'll cover the basics)

4. **Shattered Pixel Dungeon**: A working installation of the game to test your mod

### Understanding Mods

A mod is a **ZIP file** containing:
- **metadata.json**: Describes your mod (name, version, author, etc.)
- **code.lua**: Your Lua script that modifies game behavior
- **assets/** (optional): Custom sprites, sounds, or other resources

Mods work by:
1. Registering **hooks** that fire at specific game events
2. Reading game state through the **API**
3. Modifying behavior by changing values in hook contexts
4. Storing persistent data across game sessions

### Creating Your First Mod

Let's create a simple "Bonus Gold" mod that doubles gold from defeated enemies.

#### Step 1: Create Directory Structure

Create a new folder named `bonus-gold-mod` with this structure:

```
bonus-gold-mod/
├── metadata.json
└── code.lua
```

#### Step 2: Create metadata.json

```json
{
  "id": "com.yourname.bonusgold",
  "name": "Bonus Gold Mod",
  "author": "Your Name",
  "version": "1.0.0",
  "description": "Doubles all gold drops from defeated enemies",
  "gameVersions": ["3.2.4"],
  "permissions": ["MODIFY_ITEMS"],
  "minGameVersion": "3.2.0",
  "maxGameVersion": "3.2.4"
}
```

**Important Notes:**
- `id` must be unique across all mods (use reverse domain notation)
- `version` must follow semantic versioning (MAJOR.MINOR.PATCH)
- `permissions` declares what your mod can modify

#### Step 3: Create code.lua

```lua
-- Bonus Gold Mod v1.0.0
-- Doubles gold drops from enemies

-- Called when the mod is loaded
function onLoad()
    spd.logMessage("Bonus Gold Mod loaded!")

    -- Register hook for when enemies die
    spd.registerHook("MOB_DEATH", "onEnemyDeath")
end

-- Called when an enemy dies
function onEnemyDeath(context)
    -- Get the gold amount from the context
    local goldAmount = context:getData("goldDrop")

    -- If there's gold, double it
    if goldAmount and goldAmount > 0 then
        context:setModification("goldDrop", goldAmount * 2)
        spd.logMessage("Doubled gold: " .. goldAmount .. " -> " .. (goldAmount * 2))
    end
end

-- Initialize the mod
onLoad()
```

#### Step 4: Package as ZIP

1. Select both `metadata.json` and `code.lua`
2. Create a ZIP archive named `bonus-gold-mod.zip`
3. Ensure files are at the **root** of the ZIP (not in a subfolder)

**Correct ZIP structure:**
```
bonus-gold-mod.zip
├── metadata.json
└── code.lua
```

**Incorrect (don't do this):**
```
bonus-gold-mod.zip
└── bonus-gold-mod/
    ├── metadata.json
    └── code.lua
```

#### Step 5: Install and Test

1. Copy `bonus-gold-mod.zip` to your game's mods folder:
   - **Windows**: `%APPDATA%/.shatteredpixel/mods/`
   - **macOS**: `~/Library/Application Support/Shattered Pixel Dungeon/mods/`
   - **Linux**: `~/.local/share/shatteredpixel/mods/`
   - **Android**: `/sdcard/Android/data/com.shatteredpixel.shatteredpixeldungeon/files/mods/`

2. Launch the game
3. Navigate to: Main Menu → Mods → Your mod should appear
4. Enable the mod and start a new game
5. Defeat an enemy and check if gold is doubled

Congratulations! You've created your first mod!

---

## Mod Manifest (metadata.json)

The `metadata.json` file describes your mod to the game. It must be valid JSON and include all required fields.

### Required Fields

```json
{
  "id": "com.example.mymod",
  "name": "My Mod Name",
  "version": "1.0.0",
  "author": "Your Name",
  "description": "A detailed description of what your mod does"
}
```

#### Field Descriptions

| Field | Type | Description | Example |
|-------|------|-------------|---------|
| `id` | string | Unique identifier (reverse domain notation) | `"com.yourname.modname"` |
| `name` | string | Display name (max 50 characters) | `"Epic Difficulty Mod"` |
| `version` | string | Semantic version (MAJOR.MINOR.PATCH) | `"1.2.3"` |
| `author` | string | Creator's name or username | `"CoolModder123"` |
| `description` | string | What the mod does (max 500 characters) | `"Increases difficulty..."` |

### Optional Fields

```json
{
  "gameVersions": ["3.2.4", "3.2.3"],
  "incompatibleVersions": ["3.2.0"],
  "minGameVersion": "3.2.0",
  "maxGameVersion": "3.2.4",
  "dependencies": [
    {
      "modId": "com.example.coremod",
      "versionConstraint": "1.0.*"
    }
  ],
  "conflicts": ["com.example.incompatible"],
  "permissions": ["MODIFY_HERO", "MODIFY_ITEMS"],
  "website": "https://github.com/yourname/yourmod",
  "updateUrl": "https://api.example.com/mods/yourmod/latest"
}
```

#### Optional Field Descriptions

| Field | Type | Description |
|-------|------|-------------|
| `gameVersions` | array | List of supported game versions |
| `incompatibleVersions` | array | Versions that definitely won't work |
| `minGameVersion` | string | Minimum compatible game version |
| `maxGameVersion` | string | Maximum compatible game version |
| `dependencies` | array | Other mods required for this mod |
| `conflicts` | array | Mod IDs that conflict with this one |
| `permissions` | array | Capabilities your mod needs (see below) |
| `website` | string | URL to mod homepage/repository |
| `updateUrl` | string | URL to check for updates |

### Permission Types

Permissions declare what your mod can modify:

- `MODIFY_HERO`: Change hero stats (health, damage, level, etc.)
- `MODIFY_ITEMS`: Modify items and inventory
- `MODIFY_ENEMIES`: Change enemy behavior and stats
- `MODIFY_LEVELS`: Affect level generation and environment
- `MODIFY_COMBAT`: Alter damage calculations and combat
- `PLAY_SOUNDS`: Play sound effects
- `PERSISTENT_DATA`: Store data across game sessions

**Best Practice:** Only request permissions you actually use. Players can see what permissions your mod requests.

### Semantic Versioning Explained

Versions follow the format `MAJOR.MINOR.PATCH`:

- **MAJOR**: Incompatible changes (e.g., 1.0.0 → 2.0.0)
- **MINOR**: New features, backward compatible (e.g., 1.0.0 → 1.1.0)
- **PATCH**: Bug fixes (e.g., 1.0.0 → 1.0.1)

Examples:
- `1.0.0` - Initial release
- `1.0.1` - Fixed a bug
- `1.1.0` - Added new feature
- `2.0.0` - Major rewrite, incompatible with 1.x saves

### Dependencies

If your mod requires another mod to work:

```json
{
  "dependencies": [
    {
      "modId": "com.example.corelib",
      "versionConstraint": "1.2.*"
    }
  ]
}
```

**Version Constraints:**
- `"1.2.3"` - Exact version
- `"1.2.*"` - Any 1.2.x version
- `"1.*"` - Any 1.x version
- `"*"` - Any version (not recommended)

### Conflicts

If your mod is incompatible with another mod:

```json
{
  "conflicts": [
    "com.example.similarmod",
    "com.example.incompatiblemod"
  ]
}
```

The game will warn users if they try to enable conflicting mods.

### Complete Example

```json
{
  "id": "com.example.hardmode",
  "name": "Hard Mode Plus",
  "author": "ModMaster",
  "version": "2.1.0",
  "description": "Increases difficulty with stronger enemies, less loot, and tougher bosses. For experienced players only!",
  "gameVersions": ["3.2.4"],
  "minGameVersion": "3.2.0",
  "maxGameVersion": "3.2.4",
  "permissions": ["MODIFY_HERO", "MODIFY_ENEMIES", "MODIFY_ITEMS", "PLAY_SOUNDS"],
  "website": "https://github.com/modmaster/hardmode",
  "dependencies": [],
  "conflicts": ["com.example.easymode"]
}
```

---

## Lua Scripting Basics

If you're new to Lua, this section covers everything you need to know to create mods.

### What is Lua?

Lua is a lightweight scripting language designed to be embedded in applications. It's:
- **Easy to learn**: Clean, readable syntax
- **Safe**: Sandboxed execution prevents crashes
- **Fast**: Efficient performance for game logic

### Basic Syntax

#### Variables

```lua
-- Numbers
local level = 5
local health = 100.5

-- Strings
local name = "Warrior"
local message = 'Hello, world!'

-- Booleans
local isAlive = true
local hasKey = false

-- Nil (no value)
local nothing = nil
```

**Note:** Use `local` to create variables. Variables without `local` are global (avoid this).

#### Comments

```lua
-- Single line comment

--[[
  Multi-line comment
  Can span multiple lines
]]
```

#### Functions

```lua
-- Function definition
function greet(name)
    return "Hello, " .. name
end

-- Calling a function
local message = greet("Hero")
-- message is now "Hello, Hero"

-- Function with multiple return values
function getStats()
    return 100, 50, 10  -- hp, damage, defense
end

local hp, dmg, def = getStats()
```

#### Conditionals

```lua
local health = 50

if health > 75 then
    spd.logMessage("Healthy!")
elseif health > 25 then
    spd.logMessage("Wounded")
else
    spd.logMessage("Critical!")
end

-- Comparison operators: ==, ~=, <, >, <=, >=
-- Logical operators: and, or, not
if health > 0 and health < 100 then
    spd.logMessage("Damaged")
end
```

#### Loops

```lua
-- For loop (numeric)
for i = 1, 10 do
    spd.logMessage("Count: " .. i)
end

-- For loop with step
for i = 10, 1, -1 do
    spd.logMessage("Countdown: " .. i)
end

-- While loop
local count = 0
while count < 5 do
    count = count + 1
    spd.logMessage("Count: " .. count)
end
```

#### Tables (Arrays and Dictionaries)

```lua
-- Array (indexed from 1, not 0!)
local items = {"Sword", "Shield", "Potion"}
spd.logMessage(items[1])  -- Prints "Sword"
spd.logMessage(items[3])  -- Prints "Potion"

-- Dictionary (key-value pairs)
local stats = {
    health = 100,
    damage = 25,
    defense = 10
}
spd.logMessage(stats.health)  -- Prints 100
spd.logMessage(stats["damage"])  -- Also prints the value

-- Iterating tables
for index, value in ipairs(items) do
    spd.logMessage("Item " .. index .. ": " .. value)
end

for key, value in pairs(stats) do
    spd.logMessage(key .. " = " .. value)
end
```

#### String Operations

```lua
-- Concatenation
local greeting = "Hello" .. " " .. "World"

-- Length
local length = #greeting  -- 11

-- Substring
local sub = string.sub("Hello", 1, 4)  -- "Hell"

-- Format
local formatted = string.format("Level %d: %s", 5, "Caves")
-- "Level 5: Caves"

-- Convert to number
local num = tonumber("123")  -- 123

-- Convert to string
local str = tostring(456)  -- "456"
```

### Game API Access

All game functions are accessed through the `spd` global object:

```lua
-- Get hero level
local level = spd.getHeroLevel()

-- Log a message
spd.logMessage("Current level: " .. level)

-- Register a hook
spd.registerHook("HERO_LEVEL_UP", "onLevelUp")

-- Store persistent data
spd.setModData("highScore", 1000)
```

### Common Patterns

#### Checking for Nil

```lua
local weapon = spd.getEquippedWeapon()
if weapon and weapon ~= "None" then
    spd.logMessage("Wielding: " .. weapon)
else
    spd.logMessage("Unarmed")
end
```

#### Safe Number Operations

```lua
local health = spd.getHeroHealth()
local maxHealth = spd.getHeroMaxHealth()

if maxHealth > 0 then
    local percent = (health / maxHealth) * 100
    spd.logMessage("Health: " .. percent .. "%")
end
```

#### Error Handling

```lua
function safeFunction()
    local success, error = pcall(function()
        -- Code that might fail
        local level = spd.getHeroLevel()
        return level * 2
    end)

    if not success then
        spd.logWarning("Error: " .. error)
        return 0
    end

    return error  -- Actually the return value when success=true
end
```

---

## Hook System

Hooks are the core of the modding system. They allow your code to run at specific game events.

### What are Hooks?

A **hook** is a point in the game code where mods can inject behavior. When a game event occurs (like the hero leveling up), the game calls all registered hook functions.

### How Hooks Work

1. **Register**: Tell the game which function to call for which event
2. **Fire**: Game triggers the hook when event occurs
3. **Execute**: Your function runs with context data
4. **Modify**: Optionally change game behavior through the context

### Registering Hooks

#### Basic Registration

```lua
-- In your mod's initialization
function onLoad()
    spd.registerHook("HERO_LEVEL_UP", "onHeroLevelUp")
end

function onHeroLevelUp(context)
    spd.logMessage("Hero leveled up!")
end
```

#### Registration with Priority

```lua
-- Priority range: 0-100 (higher = executes first)
spd.registerHookWithPriority("DAMAGE_CALCULATE", "modifyDamage", 75)
```

**Priority Guide:**
- **90-100**: Critical modifications (should run first)
- **50-89**: Normal modifications (default is 50)
- **0-49**: Optional modifications (can be overridden)

Multiple mods can register the same hook. They execute in priority order (high to low).

### Hook Execution Order

If three mods register the same hook:
- Mod A: priority 80
- Mod B: priority 50
- Mod C: priority 90

Execution order: **C → A → B**

### Hook Context

Every hook receives a `context` object containing:

1. **Data**: Information about the event
2. **Modifications**: Changes to apply
3. **Cancellation**: Ability to prevent the event

#### Reading Context Data

```lua
function onEnemyDeath(context)
    local enemyName = context:getData("enemyName")
    local goldDrop = context:getData("goldDrop")
    local depth = context:getData("depth")

    spd.logMessage(enemyName .. " died at depth " .. depth)
end
```

#### Modifying Game Behavior

```lua
function doubleDamage(context)
    local baseDamage = context:getData("damage")

    -- Double the damage
    context:setModification("damage", baseDamage * 2)
end
```

#### Cancelling Events

```lua
function preventDeath(context)
    local health = context:getData("heroHealth")

    -- If hero would die, prevent it once
    if health <= 0 then
        local usedRevive = spd.getModDataValue("usedRevive")

        if not usedRevive then
            context:cancel()  -- Prevent death
            context:setModification("heroHealth", 1)  -- Set to 1 HP
            spd.setModData("usedRevive", true)
            spd.logMessage("Death prevented! (one-time)")
        end
    end
end
```

**Important:** Not all hooks can be cancelled. Check the [Hook Reference](HOOK_REFERENCE.md) for details.

### Multiple Modifications

If multiple mods modify the same value, they **stack**:

```lua
-- Mod A: context:setModification("damage", 50)
-- Mod B: context:setModification("damage", 60)
-- Result: damage = 60 (last modification wins)
```

To **multiply** instead of replace:

```lua
function increaseDamage(context)
    local currentDamage = context:getData("damage")

    -- Check if already modified
    if context:hasModification("damage") then
        currentDamage = context:getModification("damage")
    end

    -- Apply 1.5x multiplier
    context:setModification("damage", currentDamage * 1.5)
end
```

### Hook Categories

Hooks are organized by type. See [Hook Reference](HOOK_REFERENCE.md) for complete list.

#### Hero Hooks
- `HERO_LEVEL_UP`: Before hero gains a level
- `HERO_TAKE_DAMAGE`: Before hero takes damage
- `HERO_DEATH`: When hero dies
- `HERO_ATTACK`: Before hero attacks

#### Enemy Hooks
- `MOB_SPAWN`: When enemy is placed in level
- `MOB_TAKE_DAMAGE`: Before enemy takes damage
- `MOB_DEATH`: When enemy dies
- `MOB_ATTACK`: Before enemy attacks

#### Item Hooks
- `ITEM_DROP`: When item is generated
- `ITEM_IDENTIFY`: When item is identified
- `HERO_USE_ITEM`: Before hero uses item
- `HERO_EQUIP_ITEM`: Before hero equips item

#### Level Hooks
- `LEVEL_GENERATE`: Before level is created
- `LEVEL_ENTER`: Hero enters new level
- `LEVEL_EXIT`: Hero leaves level

#### Combat Hooks
- `DAMAGE_CALCULATE`: Modify damage calculation
- `ACCURACY_CALCULATE`: Modify hit chance
- `EVASION_CALCULATE`: Modify dodge chance

### Best Practices

1. **Register hooks in `onLoad()`**: Don't register during gameplay
2. **Use descriptive function names**: `onHeroLevelUp` not `func1`
3. **Check for nil**: Context data might be missing
4. **Log modifications**: Help with debugging
5. **Use appropriate priority**: Don't set all hooks to 100
6. **Handle errors gracefully**: Use `pcall` for risky operations
7. **Document your hooks**: Comment what each hook does

---

## Game API Reference

The `spd` object provides access to game data and actions. All methods are safe and validated.

### Categories

1. [Hero Information](#hero-information)
2. [Dungeon Information](#dungeon-information)
3. [Inventory Information](#inventory-information)
4. [Game State](#game-state)
5. [Actions](#actions)
6. [Persistence](#persistence)
7. [Utility](#utility)

### Hero Information

#### getHeroLevel()

Returns the hero's current level.

```lua
local level = spd.getHeroLevel()
-- Returns: integer (1-30+), or 0 if hero not available
```

**Example:**
```lua
function onLevelUp(context)
    local level = spd.getHeroLevel()
    if level == 30 then
        spd.logMessage("Max level reached!")
        spd.playSound("LEVELUP")
    end
end
```

#### getHeroHealth()

Returns the hero's current hit points.

```lua
local health = spd.getHeroHealth()
-- Returns: integer (0 to max HP)
```

#### getHeroMaxHealth()

Returns the hero's maximum hit points.

```lua
local maxHP = spd.getHeroMaxHealth()
-- Returns: integer
```

**Example:**
```lua
local hp = spd.getHeroHealth()
local maxHP = spd.getHeroMaxHealth()
local percent = (hp / maxHP) * 100

if percent < 25 then
    spd.logMessage("Warning: Low health!")
end
```

#### getHeroExperience()

Returns the hero's total experience points.

```lua
local exp = spd.getHeroExperience()
-- Returns: integer
```

#### getHeroStrength()

Returns the hero's strength stat.

```lua
local str = spd.getHeroStrength()
-- Returns: integer (typically 10-20)
```

#### getHeroGold()

Returns the hero's current gold.

```lua
local gold = spd.getHeroGold()
-- Returns: integer (0+)
```

**Example:**
```lua
function onEnemyDeath(context)
    local gold = spd.getHeroGold()

    if gold > 1000 then
        spd.logMessage("You're rich! " .. gold .. " gold")
    end
end
```

### Dungeon Information

#### getCurrentDepth()

Returns the current dungeon depth.

```lua
local depth = spd.getCurrentDepth()
-- Returns: integer (1-26 for main game, 0 if not in dungeon)
```

**Depth Guide:**
- 1-5: Sewers
- 6-10: Prison
- 11-15: Caves
- 16-20: City
- 21-25: Halls
- 26: Final boss

#### getCurrentBranch()

Returns the current dungeon branch ID.

```lua
local branch = spd.getCurrentBranch()
-- Returns: integer (0 = main path, 1+ = alternate branches)
```

#### getCurrentLevelType()

Returns the current level's type as a string.

```lua
local levelType = spd.getCurrentLevelType()
-- Returns: string ("SEWERS", "PRISON", "CAVES", "CITY", "HALLS", etc.)
```

**Example:**
```lua
function onLevelEnter(context)
    local type = spd.getCurrentLevelType()
    local depth = spd.getCurrentDepth()

    spd.logMessage("Entered " .. type .. " at depth " .. depth)
end
```

#### isBossLevel()

Checks if current level is a boss level.

```lua
local isBoss = spd.isBossLevel()
-- Returns: boolean
```

**Boss levels:** 5, 10, 15, 20, 25

### Inventory Information

#### getItemCount(itemType)

Counts items of a specific type in hero's inventory.

```lua
local count = spd.getItemCount("HealthPotion")
-- Returns: integer (0+)
```

**Common item types:**
- Potions: `"PotionOfHealing"`, `"PotionOfStrength"`, `"PotionOfMindVision"`
- Scrolls: `"ScrollOfUpgrade"`, `"ScrollOfIdentify"`, `"ScrollOfTeleportation"`
- Food: `"Food"`, `"Pasty"`, `"MysteryMeat"`
- Other: `"Torch"`, `"Bomb"`, `"Ankh"`

**Example:**
```lua
local potions = spd.getItemCount("PotionOfHealing")
if potions == 0 then
    spd.logWarning("No healing potions!")
end
```

#### getEquippedWeapon()

Returns the name of the equipped weapon.

```lua
local weapon = spd.getEquippedWeapon()
-- Returns: string (weapon name or "None")
```

#### getEquippedArmor()

Returns the name of the equipped armor.

```lua
local armor = spd.getEquippedArmor()
-- Returns: string (armor name or "None")
```

#### getEquippedArtifact()

Returns the name of the equipped artifact.

```lua
local artifact = spd.getEquippedArtifact()
-- Returns: string (artifact name or "None")
```

#### getEquippedRings()

Returns a comma-separated list of equipped rings.

```lua
local rings = spd.getEquippedRings()
-- Returns: string ("Ring of Force, Ring of Wealth" or "None")
```

**Example:**
```lua
function checkEquipment()
    local weapon = spd.getEquippedWeapon()
    local armor = spd.getEquippedArmor()

    spd.logMessage("Weapon: " .. weapon)
    spd.logMessage("Armor: " .. armor)

    if weapon == "None" then
        spd.logWarning("Fighting unarmed!")
    end
end
```

### Game State

#### isCustomRun()

Checks if the current game is a custom run.

```lua
local isCustom = spd.isCustomRun()
-- Returns: boolean
```

Custom runs use the game's custom run system with modifiers.

#### getModConfig()

Returns configuration for this mod.

```lua
local config = spd.getModConfig()
-- Returns: table with fields:
--   id: string
--   name: string
--   version: string
--   enabled: boolean
```

**Example:**
```lua
local config = spd.getModConfig()
spd.logMessage("Running " .. config.name .. " v" .. config.version)
```

### Actions

#### playSound(soundId)

Plays a whitelisted sound effect.

```lua
local success = spd.playSound("LEVELUP")
-- Returns: boolean (true if played, false if not allowed)
```

**Allowed sounds:**
- `"CLICK"`, `"BADGE"`, `"GOLD"`, `"ITEM"`
- `"STEP"`, `"DEWDROP"`, `"HIT"`, `"MISS"`
- `"LEVELUP"`, `"READ"`, `"EAT"`, `"DRINK"`
- `"SHATTER"`, `"EVOKE"`, `"SECRET"`, `"ALERT"`
- `"TELEPORT"`, `"BLAST"`, `"PUFF"`, `"ROCKS"`, `"BURNING"`

**Example:**
```lua
function onHeroLevelUp(context)
    spd.playSound("BADGE")
    spd.logMessage("Level up!")
end
```

#### logMessage(message)

Logs an informational message to the game console.

```lua
spd.logMessage("This is a message")
-- Returns: void
```

Messages appear in-game and in log files.

#### logWarning(message)

Logs a warning message.

```lua
spd.logWarning("Low health!")
-- Returns: void
```

Warnings are highlighted in yellow.

#### modifyPlayerDamage(multiplier)

Sets a damage multiplier for the player.

```lua
spd.modifyPlayerDamage(1.5)  -- 50% more damage
-- Returns: void
```

**Constraints:** Multiplier must be between 0.1 and 10.0

**Example:**
```lua
function onLevelEnter(context)
    local depth = spd.getCurrentDepth()

    -- Increase damage in deeper floors
    if depth > 20 then
        spd.modifyPlayerDamage(1.25)
        spd.logMessage("Bonus damage active")
    end
end
```

#### registerHook(hookPoint, functionName)

Registers a hook with default priority (50).

```lua
spd.registerHook("HERO_LEVEL_UP", "onLevelUp")
-- Returns: boolean (true if registered successfully)
```

See [Hook System](#hook-system) for details.

#### registerHookWithPriority(hookPoint, functionName, priority)

Registers a hook with custom priority.

```lua
spd.registerHookWithPriority("DAMAGE_CALCULATE", "modifyDamage", 75)
-- Returns: boolean
-- priority: integer (0-100, higher = executes first)
```

### Persistence

#### setModData(key, value)

Stores persistent data for this mod.

```lua
spd.setModData("highScore", 1000)
-- Returns: boolean (true if successful)
```

**Value types allowed:** String, Number, Boolean

Data persists across:
- Game restarts
- Different saves (mod-specific, not save-specific)

**Example:**
```lua
function onGameStart(context)
    -- Load previous high score
    local highScore = spd.getModDataValue("highScore") or 0
    spd.logMessage("Current high score: " .. highScore)
end

function onGameEnd(context)
    local score = context:getData("finalScore")
    local highScore = spd.getModDataValue("highScore") or 0

    if score > highScore then
        spd.setModData("highScore", score)
        spd.logMessage("New high score!")
    end
end
```

#### getModDataValue(key)

Retrieves a specific persistent data value.

```lua
local value = spd.getModDataValue("highScore")
-- Returns: value or nil if not found
```

#### getModData()

Returns all persistent data as a table.

```lua
local data = spd.getModData()
-- Returns: table (defensive copy)
```

**Example:**
```lua
local data = spd.getModData()
for key, value in pairs(data) do
    spd.logMessage(key .. " = " .. tostring(value))
end
```

#### clearModData()

Deletes all persistent data for this mod.

```lua
spd.clearModData()
-- Returns: void
```

**Warning:** This is permanent and cannot be undone!

### Utility

#### getModId()

Returns this mod's unique ID.

```lua
local id = spd.getModId()
-- Returns: string
```

#### getAPIVersion()

Returns the API version.

```lua
local version = spd.getAPIVersion()
-- Returns: string (e.g., "1.0.0")
```

Use this to check compatibility:

```lua
function onLoad()
    local apiVersion = spd.getAPIVersion()
    if apiVersion ~= "1.0.0" then
        spd.logWarning("API version mismatch!")
    end
end
```

#### getAvailableHooks()

Returns a comma-separated list of all hook points.

```lua
local hooks = spd.getAvailableHooks()
-- Returns: string
```

#### getAllowedSounds()

Returns a list of sounds mods can play.

```lua
local sounds = spd.getAllowedSounds()
-- Returns: table (array of strings)
```

**Example:**
```lua
local sounds = spd.getAllowedSounds()
for i, sound in ipairs(sounds) do
    spd.logMessage("Sound " .. i .. ": " .. sound)
end
```

---

## Security and Restrictions

Mods run in a **sandboxed environment** for security. Understanding these restrictions helps you design safe, functional mods.

### Sandboxing Explained

The Lua sandbox prevents mods from:
- Accessing the file system (reading/writing files)
- Making network requests
- Executing system commands
- Accessing unauthorized game internals
- Crashing the game

**What you CAN do:**
- Read game state through the API
- Modify behavior through hook contexts
- Store data through the persistence API
- Play whitelisted sounds
- Log messages

**What you CANNOT do:**
- Read arbitrary files
- Write to disk (except through `setModData`)
- Connect to the internet
- Load external libraries
- Modify other mods' data

### Blocked Operations

These operations are blocked and will fail:

```lua
-- FILE I/O (blocked)
local file = io.open("file.txt", "r")  -- ERROR

-- NETWORK (blocked)
local http = require("socket.http")  -- ERROR

-- SYSTEM COMMANDS (blocked)
os.execute("rm -rf /")  -- ERROR

-- LOADING EXTERNAL CODE (blocked)
require("external_module")  -- ERROR (unless whitelisted)

-- DIRECT JAVA ACCESS (blocked)
luajava.bindClass("java.io.File")  -- ERROR
```

### Memory Limits

Mods have memory and execution limits to prevent:
- Infinite loops that freeze the game
- Memory leaks that crash the game
- Excessive CPU usage

**Limits:**
- **Memory**: 10 MB per mod
- **Execution time**: 100ms per hook call
- **Hook timeout**: Execution is terminated if it takes too long

**Example of problematic code:**
```lua
-- DON'T DO THIS - infinite loop
function badFunction()
    while true do
        -- Never exits, will timeout
    end
end

-- DON'T DO THIS - excessive memory
function badMemory()
    local hugeTable = {}
    for i = 1, 10000000 do
        hugeTable[i] = "data"  -- Will hit memory limit
    end
end
```

### Best Practices for Safe Code

#### 1. Validate Inputs

```lua
function safeDivide(a, b)
    if not a or not b or b == 0 then
        return 0
    end
    return a / b
end
```

#### 2. Use Bounds Checking

```lua
function safeAccess(table, index)
    if not table or type(table) ~= "table" then
        return nil
    end

    if index < 1 or index > #table then
        return nil
    end

    return table[index]
end
```

#### 3. Handle API Failures

```lua
function safeGetLevel()
    local level = spd.getHeroLevel()

    if not level or level == 0 then
        spd.logWarning("Could not get hero level")
        return 1  -- Safe default
    end

    return level
end
```

#### 4. Limit Loop Iterations

```lua
-- Good: bounded loop
for i = 1, 100 do
    -- Process up to 100 items
end

-- Bad: potentially infinite
local count = 0
while someCondition() do
    count = count + 1
    if count > 1000 then  -- Safety limit
        break
    end
end
```

#### 5. Use pcall for Error Handling

```lua
function robustFunction()
    local success, result = pcall(function()
        return riskyOperation()
    end)

    if not success then
        spd.logWarning("Operation failed: " .. tostring(result))
        return defaultValue
    end

    return result
end
```

### Error Handling Requirements

If your mod has errors:
1. **First error**: Logged, execution continues
2. **5th error**: Mod is automatically disabled
3. **Critical error**: Hook is skipped, other mods continue

**Good error handling:**
```lua
function onHeroLevelUp(context)
    local success, err = pcall(function()
        local level = spd.getHeroLevel()

        if level == 10 then
            spd.playSound("BADGE")
        end
    end)

    if not success then
        spd.logWarning("Level up handler failed: " .. err)
    end
end
```

### Performance Guidelines

1. **Avoid expensive operations in frequent hooks**:
   - `HERO_SPEND_TURN` fires every turn
   - `MOB_AI_STEP` fires for every enemy, every turn

2. **Cache values when possible**:
```lua
local cachedLevel = 0
local cacheTime = 0

function getLevel()
    local currentTime = os.time()

    -- Refresh cache every second
    if currentTime - cacheTime > 1 then
        cachedLevel = spd.getHeroLevel()
        cacheTime = currentTime
    end

    return cachedLevel
end
```

3. **Use early returns**:
```lua
function onMobSpawn(context)
    -- Check if we care about this event first
    if not spd.isCustomRun() then
        return
    end

    -- Expensive operations only if needed
    local depth = spd.getCurrentDepth()
    -- ...
end
```

---

## Common Mod Patterns

These are proven patterns for common modding tasks.

### Pattern 1: Stat Modifiers

Increase hero stats based on conditions.

```lua
-- Double hero damage on boss floors
function onDamageCalculate(context)
    if spd.isBossLevel() then
        local damage = context:getData("damage")
        context:setModification("damage", damage * 2)
        spd.logMessage("Boss damage bonus active!")
    end
end

spd.registerHook("DAMAGE_CALCULATE", "onDamageCalculate")
```

### Pattern 2: Progressive Difficulty

Scale difficulty with depth.

```lua
function onMobSpawn(context)
    local depth = spd.getCurrentDepth()
    local mobHealth = context:getData("health")

    -- +10% health per depth
    local multiplier = 1 + (depth * 0.1)
    context:setModification("health", mobHealth * multiplier)
end

spd.registerHook("MOB_SPAWN", "onMobSpawn")
```

### Pattern 3: Item Drop Enhancement

Improve loot based on conditions.

```lua
function onItemDrop(context)
    local itemType = context:getData("itemType")
    local depth = spd.getCurrentDepth()

    -- Higher upgrade levels in deep floors
    if depth > 15 and itemType == "Weapon" then
        local upgradeLevel = context:getData("upgradeLevel") or 0
        context:setModification("upgradeLevel", upgradeLevel + 1)
        spd.logMessage("Enhanced weapon drop!")
    end
end

spd.registerHook("ITEM_DROP", "onItemDrop")
```

### Pattern 4: Achievement/Challenge Tracking

Track player accomplishments.

```lua
function onGameStart(context)
    -- Reset challenge counters
    spd.setModData("floorsClearNoHit", 0)
    spd.setModData("totalKills", 0)
end

function onHeroTakeDamage(context)
    -- Reset no-hit counter
    spd.setModData("floorsClearNoHit", 0)
end

function onLevelExit(context)
    local noHit = spd.getModDataValue("floorsClearNoHit") or 0
    spd.setModData("floorsClearNoHit", noHit + 1)

    if noHit + 1 >= 5 then
        spd.logMessage("Achievement: 5 floors without damage!")
        spd.playSound("BADGE")
    end
end

spd.registerHook("GAME_START", "onGameStart")
spd.registerHook("HERO_TAKE_DAMAGE", "onHeroTakeDamage")
spd.registerHook("LEVEL_EXIT", "onLevelExit")
```

### Pattern 5: Conditional Abilities

Grant abilities based on conditions.

```lua
function onHeroLevelUp(context)
    local level = spd.getHeroLevel()

    -- Every 5 levels, grant bonus
    if level % 5 == 0 then
        spd.modifyPlayerDamage(1.1)  -- 10% more damage
        spd.logMessage("Milestone reached! Damage increased.")
        spd.playSound("BADGE")
    end
end

spd.registerHook("HERO_LEVEL_UP_POST", "onHeroLevelUp")
```

### Pattern 6: Persistent Statistics

Track statistics across multiple runs.

```lua
function onLoad()
    -- Initialize stats if first run
    if not spd.getModDataValue("totalRuns") then
        spd.setModData("totalRuns", 0)
        spd.setModData("totalKills", 0)
        spd.setModData("totalGold", 0)
    end

    spd.registerHook("GAME_START", "onGameStart")
    spd.registerHook("MOB_DEATH", "onMobDeath")
    spd.registerHook("GAME_WIN", "onGameWin")
end

function onGameStart(context)
    local runs = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", runs + 1)
    spd.logMessage("Total runs: " .. (runs + 1))
end

function onMobDeath(context)
    local kills = spd.getModDataValue("totalKills") or 0
    spd.setModData("totalKills", kills + 1)
end

function onGameWin(context)
    local gold = spd.getHeroGold()
    local totalGold = spd.getModDataValue("totalGold") or 0
    spd.setModData("totalGold", totalGold + gold)
end

onLoad()
```

### Pattern 7: Dynamic Mod Configuration

Let users configure mod behavior.

```lua
-- Configuration stored in persistent data
function onLoad()
    -- Set defaults if not configured
    if not spd.getModDataValue("configured") then
        spd.setModData("damageBonus", 1.5)
        spd.setModData("goldBonus", 2.0)
        spd.setModData("enableSounds", true)
        spd.setModData("configured", true)
    end

    spd.registerHook("DAMAGE_CALCULATE", "onDamageCalc")
    spd.registerHook("MOB_DEATH", "onMobDeath")
end

function onDamageCalc(context)
    local bonus = spd.getModDataValue("damageBonus") or 1.0
    local damage = context:getData("damage")
    context:setModification("damage", damage * bonus)
end

function onMobDeath(context)
    local bonus = spd.getModDataValue("goldBonus") or 1.0
    local gold = context:getData("goldDrop") or 0
    context:setModification("goldDrop", gold * bonus)

    local enableSounds = spd.getModDataValue("enableSounds")
    if enableSounds then
        spd.playSound("GOLD")
    end
end

onLoad()
```

Users can change configuration by:
1. Opening mod manager
2. Editing mod settings (if UI is implemented)
3. Or manually with console commands

---

## Testing and Debugging

Thorough testing ensures your mod works correctly and doesn't break the game.

### Local Testing Workflow

1. **Create mod package** (ZIP with metadata.json and code.lua)
2. **Install to mods folder**
3. **Launch game**
4. **Enable mod in Mod Manager**
5. **Start new game**
6. **Test functionality**
7. **Check logs for errors**

### Checking Logs

Logs show all mod output, errors, and warnings.

**Log locations:**
- **Windows**: `%APPDATA%/.shatteredpixel/logs/`
- **macOS**: `~/Library/Application Support/Shattered Pixel Dungeon/logs/`
- **Linux**: `~/.local/share/shatteredpixel/logs/`
- **Android**: Use `adb logcat` or `/sdcard/Android/data/.../files/logs/`

**Log format:**
```
[INFO] [com.example.mymod] Mod loaded successfully
[INFO] [com.example.mymod] Hero leveled up!
[WARN] [com.example.mymod] Low health detected
[ERROR] [com.example.mymod] Hook error: attempt to index nil value
```

### Common Errors and Fixes

#### Error: "Mod failed to load"

**Cause:** Invalid metadata.json or missing required fields

**Fix:**
1. Validate JSON syntax (use JSONLint.com)
2. Ensure all required fields present
3. Check for typos in field names

#### Error: "Hook not firing"

**Cause:** Hook not registered or wrong hook name

**Fix:**
```lua
-- Check hook name spelling
spd.registerHook("HERO_LEVEL_UP", "onLevelUp")  -- Correct
spd.registerHook("HERO_LEVELUP", "onLevelUp")   -- Wrong (no underscore)

-- Ensure function exists
function onLevelUp(context)
    spd.logMessage("This will fire")
end
```

#### Error: "attempt to index nil value"

**Cause:** Accessing nil variable or table field

**Fix:**
```lua
-- Bad
local damage = context:getData("damage")
local double = damage * 2  -- ERROR if damage is nil

-- Good
local damage = context:getData("damage")
if damage then
    local double = damage * 2
end
```

#### Error: "Mod disabled after 5 errors"

**Cause:** Repeated errors in hook functions

**Fix:**
1. Check logs for specific error messages
2. Add error handling with `pcall`
3. Validate all inputs
4. Re-enable mod after fixing

#### Error: "Hook execution timeout"

**Cause:** Hook function took too long (>100ms)

**Fix:**
- Remove infinite loops
- Optimize expensive operations
- Reduce nested loops
- Cache computed values

### Debugging Techniques

#### 1. Liberal Logging

```lua
function onDamageCalculate(context)
    spd.logMessage("=== Damage Calculate ===")

    local damage = context:getData("damage")
    spd.logMessage("Base damage: " .. tostring(damage))

    local depth = spd.getCurrentDepth()
    spd.logMessage("Current depth: " .. depth)

    local modified = damage * 1.5
    spd.logMessage("Modified damage: " .. modified)

    context:setModification("damage", modified)
    spd.logMessage("=== End ===")
end
```

#### 2. State Dumping

```lua
function dumpContext(context)
    spd.logMessage("Context dump:")
    local data = context:getAllData()
    for key, value in pairs(data) do
        spd.logMessage("  " .. key .. " = " .. tostring(value))
    end
end

function onHook(context)
    dumpContext(context)
    -- Your code
end
```

#### 3. Conditional Debugging

```lua
local DEBUG_MODE = true  -- Set to false for production

function debug(message)
    if DEBUG_MODE then
        spd.logMessage("[DEBUG] " .. message)
    end
end

function onHook(context)
    debug("Hook fired")
    -- Your code
end
```

#### 4. Version Tracking

```lua
local MOD_VERSION = "1.2.3"

function onLoad()
    spd.logMessage("Loading MyMod v" .. MOD_VERSION)

    local lastVersion = spd.getModDataValue("version")
    if lastVersion ~= MOD_VERSION then
        spd.logMessage("Version updated: " .. (lastVersion or "none") .. " -> " .. MOD_VERSION)
        spd.setModData("version", MOD_VERSION)
    end
end
```

### Performance Profiling

Track how long operations take:

```lua
function profileFunction(name, func)
    local startTime = os.clock()
    func()
    local endTime = os.clock()
    local elapsed = (endTime - startTime) * 1000  -- Convert to ms
    spd.logMessage(name .. " took " .. elapsed .. "ms")
end

function onHook(context)
    profileFunction("Damage calculation", function()
        -- Your code here
    end)
end
```

### Stress Testing

Test edge cases and extreme scenarios:

```lua
-- Test with extreme values
function testExtremes()
    local testValues = {0, -1, 999999, 0.0001, nil}

    for i, value in ipairs(testValues) do
        local result = yourFunction(value)
        spd.logMessage("Input: " .. tostring(value) .. " -> " .. tostring(result))
    end
end
```

### Unit Testing Pattern

```lua
-- Simple assertion function
function assert(condition, message)
    if not condition then
        spd.logWarning("ASSERTION FAILED: " .. message)
    else
        spd.logMessage("PASS: " .. message)
    end
end

-- Test suite
function runTests()
    spd.logMessage("=== Running Tests ===")

    -- Test 1
    local result = calculateBonus(10, 1.5)
    assert(result == 15, "calculateBonus(10, 1.5) should be 15")

    -- Test 2
    local result2 = calculateBonus(0, 2)
    assert(result2 == 0, "calculateBonus(0, 2) should be 0")

    spd.logMessage("=== Tests Complete ===")
end

-- Run on load (disable for production)
-- runTests()
```

---

## Distributing Your Mod

Once your mod is tested and ready, share it with the community!

### Pre-Distribution Checklist

- [ ] All features tested and working
- [ ] No errors in logs
- [ ] metadata.json is complete and valid
- [ ] Code is commented and readable
- [ ] Performance is acceptable (no lag)
- [ ] Compatible with latest game version
- [ ] Permissions are accurate
- [ ] Version number follows semantic versioning
- [ ] README or description explains features

### Version Numbering

Follow semantic versioning: `MAJOR.MINOR.PATCH`

**When to increment:**
- **PATCH** (1.0.0 → 1.0.1): Bug fixes, no new features
- **MINOR** (1.0.0 → 1.1.0): New features, backward compatible
- **MAJOR** (1.0.0 → 2.0.0): Breaking changes, incompatible with old saves

**Examples:**
- Fixed crash when hero dies → 1.0.1
- Added new achievement tracking → 1.1.0
- Complete rewrite of damage system → 2.0.0

### Changelog Format

Include a changelog in your mod description:

```
## Changelog

### v1.2.0 (2025-11-16)
- Added: Boss damage bonus feature
- Added: Sound effects for achievements
- Changed: Increased gold bonus from 1.5x to 2x
- Fixed: Crash when entering depth 26

### v1.1.0 (2025-11-10)
- Added: Persistent statistics tracking
- Fixed: Hook priority issue with damage calculation

### v1.0.0 (2025-11-01)
- Initial release
```

### Submission Process

1. **Create final ZIP**: Ensure correct structure
2. **Test thoroughly**: Install from ZIP and verify
3. **Write description**: Explain features clearly
4. **Take screenshots**: Show mod in action (optional)
5. **Submit to mod repository**: Follow platform guidelines

### Distribution Platforms

- **Game's built-in mod browser** (if available)
- **GitHub**: Create a repository with releases
- **ModDB**: Upload to ModDB.com
- **Discord/Forums**: Share on community platforms

### Mod Description Template

```markdown
# Mod Name

**Version:** 1.0.0
**Author:** Your Name
**Requires:** SPD v3.2.4+

## Description

Brief description of what your mod does (1-2 sentences).

## Features

- Feature 1: Description
- Feature 2: Description
- Feature 3: Description

## Installation

1. Download the mod ZIP file
2. Place in your game's mods folder
3. Enable in Mod Manager
4. Start new game or load existing save

## Configuration

(If applicable) Explain how to configure the mod.

## Compatibility

- Works with: Custom runs, all heroes
- Conflicts with: List any incompatible mods

## Known Issues

- Issue 1 (will be fixed in v1.1)
- Issue 2 (workaround: do XYZ)

## Changelog

See full changelog above.

## Credits

- Original game by Evan Debenham
- Mod by Your Name
- Thanks to: Community members who helped

## License

GPLv3 (same as Shattered Pixel Dungeon)
```

### Updating Published Mods

When releasing an update:

1. **Increment version** in metadata.json
2. **Update changelog**
3. **Test thoroughly** (especially with existing saves)
4. **Create new ZIP**
5. **Upload to distribution platform**
6. **Notify users** of update

### Backward Compatibility

If possible, maintain compatibility with saves from older versions:

```lua
function onLoad()
    local version = spd.getModDataValue("modVersion")

    -- Migrate old data structure
    if not version or version < "2.0.0" then
        migrateFromV1()
    end

    spd.setModData("modVersion", "2.0.0")
end

function migrateFromV1()
    -- Convert old data format to new format
    local oldScore = spd.getModDataValue("score")
    if oldScore then
        spd.setModData("statistics", {score = oldScore})
        spd.setModData("score", nil)  -- Remove old key
    end
end
```

### Community Guidelines

- **Be respectful**: Credit others, don't steal code
- **Support users**: Respond to bug reports
- **Accept feedback**: Improve based on suggestions
- **Follow licensing**: SPD is GPLv3, your mod should be too
- **No malware**: Never include malicious code

---

## Troubleshooting

### Mod Not Loading

**Symptoms:** Mod doesn't appear in Mod Manager

**Possible Causes:**
1. ZIP file incorrectly structured
2. metadata.json is invalid JSON
3. Missing required metadata fields

**Solutions:**
- Ensure files are at ZIP root, not in subfolder
- Validate JSON at JSONLint.com
- Check spelling of field names
- Verify `id`, `name`, `version` fields exist

### Hooks Not Firing

**Symptoms:** Hook function never executes

**Possible Causes:**
1. Hook not registered
2. Incorrect hook name
3. Mod not enabled
4. Game event doesn't occur

**Solutions:**
```lua
-- Verify registration in onLoad()
function onLoad()
    local success = spd.registerHook("HERO_LEVEL_UP", "onLevelUp")
    spd.logMessage("Hook registered: " .. tostring(success))
end

-- Check hook name against available hooks
local hooks = spd.getAvailableHooks()
spd.logMessage(hooks)

-- Ensure function exists and matches registration
function onLevelUp(context)
    spd.logMessage("Hook fired!")
end
```

### Game Crashes

**Symptoms:** Game closes unexpectedly

**Possible Causes:**
1. Infinite loop in hook
2. Memory leak
3. Invalid operation
4. Conflict with another mod

**Solutions:**
- Check logs for error messages
- Add `pcall` error handling
- Limit loop iterations
- Disable other mods to isolate conflict
- Simplify code to identify problem area

### Performance Issues

**Symptoms:** Game lags or stutters

**Possible Causes:**
1. Hook runs too frequently
2. Expensive operations in hot path
3. Not caching values
4. Too much logging

**Solutions:**
```lua
-- Cache expensive operations
local cachedValue = nil
local cacheTime = 0

function getValue()
    local now = os.time()
    if now - cacheTime > 5 then  -- Refresh every 5 seconds
        cachedValue = expensiveOperation()
        cacheTime = now
    end
    return cachedValue
end

-- Early exit for irrelevant events
function onHook(context)
    if not shouldProcess(context) then
        return
    end
    -- Expensive code only runs when needed
end
```

### Compatibility Problems

**Symptoms:** Mod works alone but breaks with other mods

**Possible Causes:**
1. Multiple mods modify same values
2. Hook priority conflicts
3. Shared resource contention

**Solutions:**
- Use hook priorities strategically
- Check for existing modifications:
```lua
function onDamageCalc(context)
    local damage = context:getData("damage")

    -- Check if already modified by another mod
    if context:hasModification("damage") then
        damage = context:getModification("damage")
    end

    -- Apply your modification
    context:setModification("damage", damage * 1.2)
end
```
- Declare conflicts in metadata.json
- Coordinate with other mod developers

### Data Not Persisting

**Symptoms:** Mod data resets after restarting game

**Possible Causes:**
1. Not calling `setModData()`
2. Data not saved before game closes
3. Using wrong data type

**Solutions:**
```lua
-- Ensure you're saving data
function onGameEnd(context)
    local score = context:getData("score")
    spd.setModData("lastScore", score)
    spd.logMessage("Saved score: " .. score)
end

-- Verify data type (String, Number, Boolean only)
spd.setModData("count", 10)  -- Good (Number)
spd.setModData("name", "Bob")  -- Good (String)
spd.setModData("enabled", true)  -- Good (Boolean)
spd.setModData("data", {a=1})  -- BAD (Table not supported)

-- Load and check data
function onGameStart(context)
    local lastScore = spd.getModDataValue("lastScore")
    spd.logMessage("Last score: " .. tostring(lastScore))
end
```

### Context Data Missing

**Symptoms:** `context:getData("key")` returns nil

**Possible Causes:**
1. Wrong context key name
2. Hook doesn't provide that data
3. Data only available in certain situations

**Solutions:**
- Check Hook Reference for available context data
- Always check for nil:
```lua
local damage = context:getData("damage")
if not damage then
    spd.logWarning("Damage data not available")
    return
end
```
- Log all available data:
```lua
local allData = context:getAllData()
for key, value in pairs(allData) do
    spd.logMessage(key .. " = " .. tostring(value))
end
```

### Getting Help

If you're still stuck:

1. **Check logs**: Look for specific error messages
2. **Search forums**: Your issue might be solved already
3. **Ask community**: Discord, Reddit, forums
4. **Simplify**: Create minimal reproduction case
5. **Share code**: Others can spot issues

**When asking for help, provide:**
- Mod version
- Game version
- Full error message from logs
- Steps to reproduce
- Other enabled mods

---

## Appendix: Complete Example Mod

Here's a complete, well-documented example mod showing best practices:

### metadata.json
```json
{
  "id": "com.example.epicmod",
  "name": "Epic Enhancement Mod",
  "author": "ModMaster",
  "version": "1.0.0",
  "description": "Enhances gameplay with progressive bonuses, achievements, and statistics tracking",
  "gameVersions": ["3.2.4"],
  "minGameVersion": "3.2.0",
  "maxGameVersion": "3.2.4",
  "permissions": [
    "MODIFY_HERO",
    "MODIFY_ITEMS",
    "MODIFY_COMBAT",
    "PLAY_SOUNDS",
    "PERSISTENT_DATA"
  ]
}
```

### code.lua
```lua
--[[
  Epic Enhancement Mod v1.0.0

  Features:
  - Progressive damage bonus based on depth
  - Gold multiplier for boss kills
  - Achievement tracking
  - Persistent statistics
]]

-- Constants
local MOD_VERSION = "1.0.0"
local DEBUG_MODE = false

-- Configuration
local DAMAGE_BONUS_PER_DEPTH = 0.02  -- 2% per depth
local BOSS_GOLD_MULTIPLIER = 3
local ACHIEVEMENT_DEPTHS = {10, 20, 25}

-- Initialization
function onLoad()
    log("Loading Epic Enhancement Mod v" .. MOD_VERSION)

    initializeData()
    registerHooks()

    log("Mod loaded successfully")
end

-- Initialize persistent data
function initializeData()
    if not spd.getModDataValue("initialized") then
        spd.setModData("version", MOD_VERSION)
        spd.setModData("totalRuns", 0)
        spd.setModData("totalKills", 0)
        spd.setModData("deepestDepth", 0)
        spd.setModData("initialized", true)
        log("Initialized persistent data")
    end
end

-- Register all hooks
function registerHooks()
    spd.registerHook("GAME_START", "onGameStart")
    spd.registerHook("DAMAGE_CALCULATE", "onDamageCalculate")
    spd.registerHook("MOB_DEATH", "onMobDeath")
    spd.registerHook("DEPTH_CHANGE", "onDepthChange")
    spd.registerHook("BOSS_DEFEATED", "onBossDefeated")
    spd.registerHook("GAME_WIN", "onGameWin")
end

-- Game start handler
function onGameStart(context)
    -- Increment run counter
    local runs = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", runs + 1)

    log("Starting run #" .. (runs + 1))
    spd.playSound("ITEM")
end

-- Damage calculation handler
function onDamageCalculate(context)
    local depth = spd.getCurrentDepth()
    if depth == 0 then return end

    -- Get base damage
    local damage = context:getData("damage")
    if not damage then return end

    -- Check if already modified
    if context:hasModification("damage") then
        damage = context:getModification("damage")
    end

    -- Apply depth-based bonus
    local bonus = 1 + (depth * DAMAGE_BONUS_PER_DEPTH)
    local modifiedDamage = damage * bonus

    context:setModification("damage", modifiedDamage)

    debug("Damage: " .. damage .. " -> " .. modifiedDamage .. " (depth " .. depth .. ")")
end

-- Mob death handler
function onMobDeath(context)
    -- Track kills
    local kills = spd.getModDataValue("totalKills") or 0
    spd.setModData("totalKills", kills + 1)

    debug("Total kills: " .. (kills + 1))
end

-- Depth change handler
function onDepthChange(context)
    local depth = spd.getCurrentDepth()

    -- Update deepest depth
    local deepest = spd.getModDataValue("deepestDepth") or 0
    if depth > deepest then
        spd.setModData("deepestDepth", depth)
        log("New deepest depth: " .. depth)
    end

    -- Check for achievements
    for _, achievementDepth in ipairs(ACHIEVEMENT_DEPTHS) do
        if depth == achievementDepth then
            local key = "achievement_depth_" .. achievementDepth
            if not spd.getModDataValue(key) then
                spd.setModData(key, true)
                log("Achievement unlocked: Reached depth " .. achievementDepth .. "!")
                spd.playSound("BADGE")
            end
        end
    end
end

-- Boss defeated handler
function onBossDefeated(context)
    local goldDrop = context:getData("goldDrop") or 0

    if goldDrop > 0 then
        local bonusGold = goldDrop * BOSS_GOLD_MULTIPLIER
        context:setModification("goldDrop", bonusGold)
        log("Boss gold bonus: " .. goldDrop .. " -> " .. bonusGold)
        spd.playSound("GOLD")
    end
end

-- Game win handler
function onGameWin(context)
    log("Congratulations on winning!")

    -- Display statistics
    local runs = spd.getModDataValue("totalRuns") or 0
    local kills = spd.getModDataValue("totalKills") or 0
    local deepest = spd.getModDataValue("deepestDepth") or 0

    log("=== Statistics ===")
    log("Total runs: " .. runs)
    log("Total kills: " .. kills)
    log("Deepest depth: " .. deepest)
    log("==================")

    spd.playSound("BADGE")
end

-- Logging helpers
function log(message)
    spd.logMessage(message)
end

function debug(message)
    if DEBUG_MODE then
        spd.logMessage("[DEBUG] " .. message)
    end
end

-- Initialize the mod
onLoad()
```

This example demonstrates:
- Proper structure and organization
- Persistent data management
- Multiple hook types
- Error-safe code
- Configuration constants
- Logging and debugging
- Achievement system
- Statistics tracking

---

## Conclusion

You now have all the tools and knowledge to create amazing mods for Shattered Pixel Dungeon!

**Next Steps:**
1. Review the [Hook Reference](HOOK_REFERENCE.md) for all available hooks
2. Check the [API Reference](API_REFERENCE.md) for complete API documentation
3. Use the [Mod Template](../examples/mod-template.zip) as a starting point
4. Join the community and share your creations!

**Happy Modding!**
