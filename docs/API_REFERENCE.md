# API Reference
## Complete Lua Game API Documentation

**Version:** 1.0.0
**API Object:** `spd` (global)
**Compatible with:** Shattered Pixel Dungeon v3.2.4
**Last Updated:** November 2025

---

## Table of Contents

1. [Overview](#overview)
2. [Hero Methods](#hero-methods)
3. [Dungeon Methods](#dungeon-methods)
4. [Inventory Methods](#inventory-methods)
5. [Game State Methods](#game-state-methods)
6. [Action Methods](#action-methods)
7. [Persistence Methods](#persistence-methods)
8. [Utility Methods](#utility-methods)
9. [Complete Example](#complete-example)

---

## Overview

All mod functionality is accessed through the global `spd` object. This object provides safe, validated access to game data and limited modification capabilities.

### API Design Principles

- **Read-only by default**: Most methods only read game state
- **Validated inputs**: All parameters are checked for safety
- **Defensive returns**: Methods return safe defaults on error
- **No crashes**: Errors are logged, not thrown
- **Sandboxed**: Cannot access unauthorized game internals

### Error Handling

All API methods handle errors gracefully:
- Invalid parameters return safe defaults (0, empty string, false, etc.)
- Errors are logged to console
- Mod continues running after errors
- After 5 errors, mod is automatically disabled

### Naming Conventions

- **get***: Read-only data retrieval
- **is***: Boolean checks
- **set***: Modify persistent data
- **register***: Register hooks or callbacks
- **modify***: Change game behavior
- **log***: Output to console

---

## Hero Methods

### getHeroLevel()

Returns the hero's current level.

**Signature:**
```lua
spd.getHeroLevel() -> number
```

**Returns:**
- `number`: Hero's current level (1-30+), or 0 if hero not available

**Description:**
Gets the hero's current experience level. Level increases when hero gains enough XP. Each level grants stat improvements and talent points.

**Example:**
```lua
local level = spd.getHeroLevel()

if level == 0 then
    spd.logWarning("Hero not available")
    return
end

spd.logMessage("Hero is level " .. level)

-- Scale rewards by level
local goldReward = level * 10
spd.logMessage("Reward: " .. goldReward .. " gold")

-- Check for milestones
if level % 5 == 0 then
    spd.logMessage("Milestone reached!")
    spd.playSound("BADGE")
end
```

**Use Cases:**
- Scale difficulty/rewards by level
- Track leveling achievements
- Conditional abilities at certain levels
- Level-gated features

**Related Methods:**
- `getHeroExperience()` - Get total XP
- `getHeroMaxHealth()` - Get max HP (scales with level)

---

### getHeroHealth()

Returns the hero's current hit points.

**Signature:**
```lua
spd.getHeroHealth() -> number
```

**Returns:**
- `number`: Current HP (0 to max HP), or 0 if hero not available

**Description:**
Gets the hero's current health. When HP reaches 0, the hero dies (unless prevented by hook).

**Example:**
```lua
local hp = spd.getHeroHealth()
local maxHP = spd.getHeroMaxHealth()

if hp == 0 then
    spd.logMessage("Hero is dead")
    return
end

-- Calculate health percentage
local hpPercent = (hp / maxHP) * 100

if hpPercent < 25 then
    spd.logWarning("Critical health: " .. hp .. "/" .. maxHP)
    spd.playSound("ALERT")
elseif hpPercent < 50 then
    spd.logMessage("Low health: " .. hp .. "/" .. maxHP)
end

-- Different strategies based on health
if hpPercent < 30 then
    spd.logMessage("Consider using healing potion")
end
```

**Use Cases:**
- Health monitoring and warnings
- Conditional abilities based on HP
- Risk assessment
- Achievement tracking (low HP victories)

**Related Methods:**
- `getHeroMaxHealth()` - Get maximum HP
- Hook: `HERO_TAKE_DAMAGE` - Monitor damage

---

### getHeroMaxHealth()

Returns the hero's maximum hit points.

**Signature:**
```lua
spd.getHeroMaxHealth() -> number
```

**Returns:**
- `number`: Maximum HP, or 0 if hero not available

**Description:**
Gets the hero's maximum health capacity. Max HP increases with level and certain items/effects.

**Example:**
```lua
local maxHP = spd.getHeroMaxHealth()

spd.logMessage("Max health: " .. maxHP)

-- Check if hero is at full health
local currentHP = spd.getHeroHealth()
if currentHP == maxHP then
    spd.logMessage("At full health")
else
    local missing = maxHP - currentHP
    spd.logMessage("Missing " .. missing .. " HP")
end

-- Estimate survivability
if maxHP > 100 then
    spd.logMessage("High survivability")
elseif maxHP < 50 then
    spd.logWarning("Low survivability")
end
```

**Use Cases:**
- Health percentage calculations
- Survivability assessment
- Heal amount calculations
- Tank vs glass cannon strategies

**Related Methods:**
- `getHeroHealth()` - Get current HP
- Hook: `HERO_LEVEL_UP` - Max HP increases on level up

---

### getHeroExperience()

Returns the hero's total experience points.

**Signature:**
```lua
spd.getHeroExperience() -> number
```

**Returns:**
- `number`: Total accumulated XP, or 0 if hero not available

**Description:**
Gets the total XP the hero has earned. XP is gained from killing enemies and progresses the hero toward the next level.

**Example:**
```lua
local xp = spd.getHeroExperience()

spd.logMessage("Total XP: " .. xp)

-- Track XP milestones
if xp >= 1000 then
    local milestone = spd.getModDataValue("xp_1000")
    if not milestone then
        spd.logMessage("Achievement: 1000 XP earned!")
        spd.playSound("BADGE")
        spd.setModData("xp_1000", true)
    end
end

-- Estimate XP per depth
local depth = spd.getCurrentDepth()
local xpPerDepth = xp / depth
spd.logMessage("Average XP per depth: " .. math.floor(xpPerDepth))
```

**Use Cases:**
- Progress tracking
- XP rate analysis
- Leveling predictions
- Achievement systems

**Related Methods:**
- `getHeroLevel()` - Current level
- Hook: `MOB_DEATH` - XP is awarded on kills

---

### getHeroStrength()

Returns the hero's strength stat.

**Signature:**
```lua
spd.getHeroStrength() -> number
```

**Returns:**
- `number`: Strength stat (typically 10-20), or 0 if hero not available

**Description:**
Gets the hero's strength. Strength determines what weapons and armor can be equipped. Increased by Potions of Strength.

**Example:**
```lua
local str = spd.getHeroStrength()

spd.logMessage("Strength: " .. str)

-- Check equipment requirements
local requiredStr = 13

if str >= requiredStr then
    spd.logMessage("Can equip tier 3 items")
else
    local needed = requiredStr - str
    spd.logMessage("Need " .. needed .. " more strength for tier 3")
end

-- Strength milestones
if str >= 20 then
    spd.logMessage("High strength build")
elseif str < 12 then
    spd.logWarning("Low strength - limit equipment options")
end
```

**Use Cases:**
- Equipment requirement checks
- Build analysis
- Potion of Strength tracking
- Strategy recommendations

**Related Methods:**
- `getEquippedWeapon()` - Check equipped weapon
- `getEquippedArmor()` - Check equipped armor

---

### getHeroGold()

Returns the hero's current gold amount.

**Signature:**
```lua
spd.getHeroGold() -> number
```

**Returns:**
- `number`: Gold in inventory (0+), or 0 if hero not available

**Description:**
Gets the total gold the hero is carrying. Gold is used to purchase items from shops.

**Example:**
```lua
local gold = spd.getHeroGold()

spd.logMessage("Gold: " .. gold)

-- Wealth categories
if gold > 2000 then
    spd.logMessage("Rich! Can afford most items")
elseif gold > 1000 then
    spd.logMessage("Comfortable amount of gold")
elseif gold > 500 then
    spd.logMessage("Moderate gold reserves")
else
    spd.logMessage("Low on gold")
end

-- Track gold earnings
local previousGold = spd.getModDataValue("previousGold") or 0
local earned = gold - previousGold

if earned > 0 then
    spd.logMessage("Earned " .. earned .. " gold since last check")
end

spd.setModData("previousGold", gold)

-- Achievement: hoarder
if gold > 5000 then
    local hoarder = spd.getModDataValue("achievement_hoarder")
    if not hoarder then
        spd.logMessage("Achievement: Gold Hoarder!")
        spd.playSound("BADGE")
        spd.setModData("achievement_hoarder", true)
    end
end
```

**Use Cases:**
- Wealth tracking
- Purchase recommendations
- Gold farming efficiency
- Economic achievements

**Related Methods:**
- Hook: `MOB_DEATH` - Gold drops from enemies
- Hook: `BOSS_DEFEATED` - Boss gold rewards

---

## Dungeon Methods

### getCurrentDepth()

Returns the current dungeon depth.

**Signature:**
```lua
spd.getCurrentDepth() -> number
```

**Returns:**
- `number`: Current depth (1-26 for main game, 27+ for extended), or 0 if not in dungeon

**Description:**
Gets the current floor depth. Depth 1 is the entrance, depth 26 is the final boss.

**Depth Guide:**
- 1-5: Sewers
- 6-10: Prison
- 11-15: Caves
- 16-20: City
- 21-25: Demon Halls
- 26: Final Boss (Yog-Dzewa)

**Example:**
```lua
local depth = spd.getCurrentDepth()

if depth == 0 then
    spd.logMessage("Not in dungeon")
    return
end

spd.logMessage("Current depth: " .. depth)

-- Determine dungeon region
local region = ""
if depth <= 5 then
    region = "Sewers"
elseif depth <= 10 then
    region = "Prison"
elseif depth <= 15 then
    region = "Caves"
elseif depth <= 20 then
    region = "City"
elseif depth <= 25 then
    region = "Demon Halls"
elseif depth == 26 then
    region = "Final Boss"
end

spd.logMessage("Region: " .. region)

-- Boss floor detection
if depth % 5 == 0 and depth <= 25 then
    spd.logMessage("Boss floor!")
    spd.playSound("ALERT")
end

-- Difficulty scaling
local difficultyMultiplier = 1 + (depth * 0.1)
spd.logMessage("Difficulty: " .. (difficultyMultiplier * 100) .. "%")
```

**Use Cases:**
- Region-specific behavior
- Difficulty scaling
- Boss floor detection
- Progress tracking
- Depth-based rewards/penalties

**Related Methods:**
- `getCurrentBranch()` - Get branch ID
- `getCurrentLevelType()` - Get level type name
- `isBossLevel()` - Check if boss floor
- Hook: `DEPTH_CHANGE` - Detect depth changes

---

### getCurrentBranch()

Returns the current dungeon branch ID.

**Signature:**
```lua
spd.getCurrentBranch() -> number
```

**Returns:**
- `number`: Branch ID (0 = main path, 1+ = alternate branches)

**Description:**
Gets the current branch. Main dungeon is branch 0. Special areas (demon halls branches, etc.) have different IDs.

**Example:**
```lua
local branch = spd.getCurrentBranch()

if branch == 0 then
    spd.logMessage("On main path")
else
    spd.logMessage("In branch " .. branch)
end

-- Branch-specific logic
if branch == 0 then
    -- Standard dungeon rules
    spd.logMessage("Normal dungeon mechanics")
else
    -- Special branch rules
    spd.logMessage("Special branch mechanics active")
end
```

**Use Cases:**
- Branch detection
- Special area handling
- Branch-specific rules
- Navigation tracking

**Related Methods:**
- `getCurrentDepth()` - Current floor depth
- `getCurrentLevelType()` - Level type

---

### getCurrentLevelType()

Returns the current level type as a string.

**Signature:**
```lua
spd.getCurrentLevelType() -> string
```

**Returns:**
- `string`: Level type ("SEWERS", "PRISON", "CAVES", "CITY", "HALLS", "MINING", "DEAD_END", etc.) or "UNKNOWN"

**Description:**
Gets a readable name for the current level type.

**Example:**
```lua
local levelType = spd.getCurrentLevelType()

spd.logMessage("Level type: " .. levelType)

-- Type-specific behavior
if levelType == "SEWERS" then
    spd.logMessage("Early game - expect rats and crabs")
elseif levelType == "HALLS" then
    spd.logMessage("Demon Halls - dangerous enemies!")
elseif levelType == "MINING" then
    spd.logMessage("Special mining level")
end

-- Difficulty rating by type
local difficultyRatings = {
    SEWERS = 1,
    PRISON = 2,
    CAVES = 3,
    CITY = 4,
    HALLS = 5
}

local difficulty = difficultyRatings[levelType] or 0
spd.logMessage("Difficulty rating: " .. difficulty .. "/5")
```

**Use Cases:**
- Level-specific mechanics
- Enemy type predictions
- Strategy recommendations
- Difficulty assessment

**Related Methods:**
- `getCurrentDepth()` - Current depth
- `isBossLevel()` - Check if boss

---

### isBossLevel()

Checks if the current level is a boss floor.

**Signature:**
```lua
spd.isBossLevel() -> boolean
```

**Returns:**
- `boolean`: true if current depth has a boss, false otherwise

**Description:**
Determines if the current floor is a boss level. Boss levels occur at depths 5, 10, 15, 20, and 25.

**Example:**
```lua
local isBoss = spd.isBossLevel()

if isBoss then
    spd.logMessage("BOSS FLOOR - Prepare for battle!")
    spd.playSound("ALERT")

    -- Boss-specific preparations
    local depth = spd.getCurrentDepth()
    local bossNames = {
        [5] = "Goo",
        [10] = "Tengu",
        [15] = "DM-300",
        [20] = "Dwarf King",
        [25] = "Yog-Dzewa"
    }

    local bossName = bossNames[depth] or "Unknown Boss"
    spd.logMessage("Expect: " .. bossName)

    -- Check preparedness
    local hp = spd.getHeroHealth()
    local maxHP = spd.getHeroMaxHealth()
    local potions = spd.getItemCount("PotionOfHealing")

    if hp < maxHP * 0.8 then
        spd.logWarning("Low health before boss!")
    end

    if potions == 0 then
        spd.logWarning("No healing potions!")
    end
else
    spd.logMessage("Regular floor")
end
```

**Use Cases:**
- Boss preparation warnings
- Boss-specific strategies
- Difficulty spikes
- Reward predictions

**Related Methods:**
- `getCurrentDepth()` - Get depth
- Hook: `BOSS_DEFEATED` - Boss kill event

---

## Inventory Methods

### getItemCount(itemType)

Returns the count of a specific item type in the hero's inventory.

**Signature:**
```lua
spd.getItemCount(itemType: string) -> number
```

**Parameters:**
- `itemType` (string): Simple class name of the item (e.g., "PotionOfHealing", "Torch")

**Returns:**
- `number`: Total quantity of that item type (0 if none), or 0 on error

**Description:**
Counts all items of a specific type in the hero's inventory. Counts stacks correctly.

**Common Item Types:**

**Potions:**
- `"PotionOfHealing"` - Restores HP
- `"PotionOfStrength"` - Permanent +1 STR
- `"PotionOfMindVision"` - Reveals map
- `"PotionOfInvisibility"` - Grants invisibility
- `"PotionOfLiquidFlame"` - Fire damage
- `"PotionOfFrost"` - Freeze enemies
- `"PotionOfToxicGas"` - Poison gas
- `"PotionOfParalyticGas"` - Paralyze gas
- `"PotionOfPurity"` - Cleanse effects
- `"PotionOfExperience"` - Grant XP
- `"PotionOfHaste"` - Increase speed
- `"PotionOfLevitation"` - Float over chasms

**Scrolls:**
- `"ScrollOfUpgrade"` - Upgrade item
- `"ScrollOfIdentify"` - Identify item
- `"ScrollOfRemoveCurse"` - Uncurse items
- `"ScrollOfMagicMapping"` - Reveal map
- `"ScrollOfTeleportation"` - Random teleport
- `"ScrollOfRecharging"` - Recharge wands/artifacts
- `"ScrollOfMirrorImage"` - Create copies
- `"ScrollOfTerror"` - Fear enemies
- `"ScrollOfRage"` - Enrage enemies
- `"ScrollOfRetribution"` - Damage nearby
- `"ScrollOfTransmutation"` - Transform item

**Food:**
- `"Food"` - Standard ration
- `"Pasty"` - Small meal
- `"MysteryMeat"` - Raw meat

**Misc:**
- `"Torch"` - Light source
- `"Bomb"` - Explosive
- `"Ankh"` - Revive on death
- `"Gold"` - Currency (use `getHeroGold()` instead)

**Example:**
```lua
-- Check for healing potions
local healingPots = spd.getItemCount("PotionOfHealing")

spd.logMessage("Healing potions: " .. healingPots)

if healingPots == 0 then
    spd.logWarning("Out of healing potions!")
elseif healingPots < 3 then
    spd.logMessage("Running low on healing")
end

-- Inventory analysis
local upgrades = spd.getItemCount("ScrollOfUpgrade")
local identifies = spd.getItemCount("ScrollOfIdentify")
local food = spd.getItemCount("Food")

spd.logMessage("=== Inventory ===")
spd.logMessage("Upgrades: " .. upgrades)
spd.logMessage("Identify: " .. identifies)
spd.logMessage("Food: " .. food)

-- Check for specific strategies
if spd.getItemCount("PotionOfInvisibility") > 0 then
    spd.logMessage("Can use stealth approach")
end

if spd.getItemCount("Bomb") > 2 then
    spd.logMessage("Can use bomb strategy")
end

-- Warning system
local totalPotions = healingPots +
                     spd.getItemCount("PotionOfStrength") +
                     spd.getItemCount("PotionOfMindVision")

if totalPotions == 0 then
    spd.logWarning("No potions in inventory!")
end
```

**Use Cases:**
- Resource monitoring
- Strategy planning
- Warning systems
- Consumable tracking

**Related Methods:**
- `getEquippedWeapon()` - Check weapon
- `getEquippedArmor()` - Check armor
- Hook: `HERO_USE_ITEM` - Item usage

**Notes:**
- Item names are case-sensitive
- Returns total quantity (counts stacks)
- Returns 0 if item type not found
- Returns 0 on invalid input

---

### getEquippedWeapon()

Returns the name of the equipped weapon.

**Signature:**
```lua
spd.getEquippedWeapon() -> string
```

**Returns:**
- `string`: Weapon name, or "None" if no weapon equipped

**Description:**
Gets the display name of the currently equipped weapon. Returns "None" if fighting unarmed.

**Example:**
```lua
local weapon = spd.getEquippedWeapon()

spd.logMessage("Weapon: " .. weapon)

if weapon == "None" then
    spd.logWarning("Fighting unarmed - equip a weapon!")
else
    spd.logMessage("Armed with: " .. weapon)

    -- Weapon-specific logic
    if string.find(weapon, "Sword") then
        spd.logMessage("Using a sword - balanced weapon")
    elseif string.find(weapon, "Mace") then
        spd.logMessage("Using a mace - good vs armor")
    elseif string.find(weapon, "Glaive") then
        spd.logMessage("Using a glaive - reach weapon")
    end

    -- Check for upgrades (if name includes +)
    if string.find(weapon, "+") then
        spd.logMessage("Weapon is upgraded")
    end
end

-- Combat readiness check
local armor = spd.getEquippedArmor()
if weapon == "None" and armor == "None" then
    spd.logWarning("No equipment! Very dangerous.")
end
```

**Use Cases:**
- Equipment checks
- Combat readiness
- Weapon-specific strategies
- Upgrade tracking

**Related Methods:**
- `getEquippedArmor()` - Check armor
- `getHeroStrength()` - Check if can equip better gear
- Hook: `HERO_EQUIP_ITEM` - Equipment changes

---

### getEquippedArmor()

Returns the name of the equipped armor.

**Signature:**
```lua
spd.getEquippedArmor() -> string
```

**Returns:**
- `string`: Armor name, or "None" if no armor equipped

**Description:**
Gets the display name of the currently equipped armor. Returns "None" if unarmored.

**Example:**
```lua
local armor = spd.getEquippedArmor()

spd.logMessage("Armor: " .. armor)

if armor == "None" then
    spd.logWarning("No armor equipped - vulnerable!")
else
    spd.logMessage("Protected by: " .. armor)

    -- Armor tier detection
    if string.find(armor, "Cloth") then
        spd.logMessage("Tier 1 armor - upgrade soon")
    elseif string.find(armor, "Leather") then
        spd.logMessage("Tier 2 armor")
    elseif string.find(armor, "Mail") then
        spd.logMessage("Tier 3 armor")
    elseif string.find(armor, "Scale") then
        spd.logMessage("Tier 4 armor - good defense")
    elseif string.find(armor, "Plate") then
        spd.logMessage("Tier 5 armor - excellent defense")
    end
end

-- Survivability assessment
local hp = spd.getHeroMaxHealth()
if armor == "None" and hp < 50 then
    spd.logWarning("Critical: No armor and low HP!")
end
```

**Use Cases:**
- Defense assessment
- Equipment tracking
- Survivability checks
- Upgrade priorities

**Related Methods:**
- `getEquippedWeapon()` - Check weapon
- `getHeroMaxHealth()` - Max HP (affected by armor)

---

### getEquippedArtifact()

Returns the name of the equipped artifact.

**Signature:**
```lua
spd.getEquippedArtifact() -> string
```

**Returns:**
- `string`: Artifact name, or "None" if no artifact equipped

**Description:**
Gets the name of the equipped artifact. Artifacts provide special abilities and can be leveled up.

**Example:**
```lua
local artifact = spd.getEquippedArtifact()

if artifact == "None" then
    spd.logMessage("No artifact equipped")
else
    spd.logMessage("Artifact: " .. artifact)

    -- Artifact-specific logic
    if string.find(artifact, "Hourglass") then
        spd.logMessage("Time control available")
    elseif string.find(artifact, "Chains") then
        spd.logMessage("Grappling available")
    elseif string.find(artifact, "Horn") then
        spd.logMessage("Ally summoning available")
    end
end
```

**Use Cases:**
- Ability availability checks
- Strategy planning
- Artifact tracking

**Related Methods:**
- `getEquippedRings()` - Check rings
- Hook: `HERO_EQUIP_ITEM` - Equipment changes

---

### getEquippedRings()

Returns a comma-separated list of equipped rings.

**Signature:**
```lua
spd.getEquippedRings() -> string
```

**Returns:**
- `string`: Ring names separated by commas, or "None" if no rings equipped

**Description:**
Gets all equipped rings. Heroes can equip up to 2 rings (in ring and misc slots).

**Example:**
```lua
local rings = spd.getEquippedRings()

spd.logMessage("Rings: " .. rings)

if rings == "None" then
    spd.logMessage("No rings equipped")
else
    -- Check for specific rings
    if string.find(rings, "Wealth") then
        spd.logMessage("Gold bonus active")
    end

    if string.find(rings, "Haste") then
        spd.logMessage("Speed bonus active")
    end

    if string.find(rings, "Force") then
        spd.logMessage("Damage bonus active")
    end

    if string.find(rings, "Accuracy") then
        spd.logMessage("Hit bonus active")
    end

    if string.find(rings, "Evasion") then
        spd.logMessage("Dodge bonus active")
    end

    -- Count equipped rings
    local ringCount = 1
    if string.find(rings, ",") then
        ringCount = 2
    end

    spd.logMessage("Rings equipped: " .. ringCount .. "/2")
end
```

**Use Cases:**
- Ring bonus tracking
- Build analysis
- Strategy optimization

**Related Methods:**
- `getEquippedArtifact()` - Check artifact
- Hook: `HERO_EQUIP_ITEM` - Equipment changes

---

## Game State Methods

### isCustomRun()

Checks if the current game is a custom run.

**Signature:**
```lua
spd.isCustomRun() -> boolean
```

**Returns:**
- `boolean`: true if custom run active, false otherwise

**Description:**
Determines if the player is using the custom run system with modifiers.

**Example:**
```lua
local isCustom = spd.isCustomRun()

if isCustom then
    spd.logMessage("Custom run active")

    -- Custom run specific behavior
    spd.logMessage("Custom modifiers may be active")

    -- Different scoring/rewards
    spd.logMessage("Custom run scoring enabled")
else
    spd.logMessage("Standard run")
end

-- Conditional features
if isCustom then
    -- Enable custom run features
    spd.logMessage("Custom run mod features enabled")
end
```

**Use Cases:**
- Mode detection
- Conditional features
- Different rule sets
- Scoring systems

**Related Methods:**
- `getModConfig()` - Get mod configuration
- Hook: `CUSTOM_RUN_START` - Custom run begins
- Hook: `CUSTOM_RUN_END` - Custom run ends

---

### getModConfig()

Returns configuration data for this mod.

**Signature:**
```lua
spd.getModConfig() -> table
```

**Returns:**
- `table`: Configuration data with fields:
  - `id` (string): Mod ID
  - `name` (string): Mod name
  - `version` (string): Mod version
  - `enabled` (boolean): true if enabled

**Description:**
Gets metadata about the currently running mod.

**Example:**
```lua
local config = spd.getModConfig()

spd.logMessage("=== Mod Info ===")
spd.logMessage("ID: " .. config.id)
spd.logMessage("Name: " .. config.name)
spd.logMessage("Version: " .. config.version)
spd.logMessage("Enabled: " .. tostring(config.enabled))

-- Version checking
if config.version ~= "1.0.0" then
    spd.logWarning("Running different version!")
end

-- Logging with mod name
local function log(message)
    spd.logMessage("[" .. config.name .. "] " .. message)
end

log("Mod initialized")
```

**Use Cases:**
- Version detection
- Mod identification
- Debug logging
- Configuration validation

**Related Methods:**
- `getAPIVersion()` - Get API version
- `getModId()` - Get mod ID

---

## Action Methods

### playSound(soundId)

Plays a whitelisted sound effect.

**Signature:**
```lua
spd.playSound(soundId: string) -> boolean
```

**Parameters:**
- `soundId` (string): Sound asset path (must be whitelisted)

**Returns:**
- `boolean`: true if sound played successfully, false if blocked or error

**Description:**
Plays a game sound effect. Only whitelisted sounds can be played for security.

**Allowed Sounds:**

| Sound ID | Description |
|----------|-------------|
| `"CLICK"` | UI click sound |
| `"BADGE"` | Achievement unlock |
| `"GOLD"` | Gold pickup |
| `"ITEM"` | Item pickup |
| `"STEP"` | Footstep |
| `"DEWDROP"` | Dew collection |
| `"HIT"` | Successful attack |
| `"MISS"` | Missed attack |
| `"LEVELUP"` | Level up |
| `"READ"` | Scroll read |
| `"EAT"` | Food eaten |
| `"DRINK"` | Potion drunk |
| `"SHATTER"` | Potion shatter |
| `"EVOKE"` | Wand/artifact use |
| `"SECRET"` | Secret discovered |
| `"ALERT"` | Warning/danger |
| `"TELEPORT"` | Teleportation |
| `"BLAST"` | Explosion |
| `"PUFF"` | Magic effect |
| `"ROCKS"` | Falling rocks |
| `"BURNING"` | Fire damage |

**Example:**
```lua
-- Achievement sound
local success = spd.playSound("BADGE")

if success then
    spd.logMessage("Achievement sound played")
else
    spd.logWarning("Failed to play sound")
end

-- Context-appropriate sounds
function onHeroLevelUp(context)
    spd.playSound("LEVELUP")
    spd.logMessage("Level up!")
end

function onGoldFound(amount)
    spd.playSound("GOLD")
    spd.logMessage("Found " .. amount .. " gold")
end

function onDanger()
    spd.playSound("ALERT")
    spd.logWarning("Danger detected!")
end

-- Attempt non-whitelisted sound (will fail)
local blocked = spd.playSound("CUSTOM_SOUND")
-- Returns false, logs warning

-- Multiple sounds for emphasis
function bigAchievement()
    spd.playSound("BADGE")
    spd.playSound("BADGE")
    spd.logMessage("MAJOR ACHIEVEMENT!")
end
```

**Use Cases:**
- Feedback for events
- Achievement notifications
- Warning sounds
- UI feedback

**Related Methods:**
- `getAllowedSounds()` - Get list of allowed sounds
- `logMessage()` - Log without sound

**Notes:**
- Only whitelisted sounds allowed
- Non-whitelisted sounds fail silently
- Returns false if sound blocked
- Multiple calls queue sounds

---

### logMessage(message)

Logs an informational message to the game console.

**Signature:**
```lua
spd.logMessage(message: string) -> void
```

**Parameters:**
- `message` (string): Message to log

**Returns:**
- void

**Description:**
Outputs a message to the game log. Messages appear in-game (if log visible) and in log files.

**Example:**
```lua
spd.logMessage("This is an info message")

-- Variable interpolation
local level = spd.getHeroLevel()
spd.logMessage("Hero is level " .. level)

-- Multi-line logging
spd.logMessage("=== Status Report ===")
spd.logMessage("Level: " .. spd.getHeroLevel())
spd.logMessage("Depth: " .. spd.getCurrentDepth())
spd.logMessage("Gold: " .. spd.getHeroGold())
spd.logMessage("====================")

-- Conditional logging
local DEBUG = true

function debug(msg)
    if DEBUG then
        spd.logMessage("[DEBUG] " .. msg)
    end
end

debug("Debug info here")
```

**Use Cases:**
- Debugging
- Status updates
- Event logging
- User feedback

**Related Methods:**
- `logWarning()` - Warning messages
- `playSound()` - Audio feedback

---

### logWarning(message)

Logs a warning message (highlighted).

**Signature:**
```lua
spd.logWarning(message: string) -> void
```

**Parameters:**
- `message` (string): Warning message

**Returns:**
- void

**Description:**
Outputs a warning message. Warnings are visually distinct (yellow) from normal messages.

**Example:**
```lua
spd.logWarning("Low health!")

-- Conditional warnings
local hp = spd.getHeroHealth()
if hp < 20 then
    spd.logWarning("Critical health: " .. hp .. " HP!")
end

-- Resource warnings
local potions = spd.getItemCount("PotionOfHealing")
if potions == 0 then
    spd.logWarning("Out of healing potions!")
end

-- Danger warnings
if spd.isBossLevel() then
    local hp = spd.getHeroHealth()
    local maxHP = spd.getHeroMaxHealth()

    if hp < maxHP * 0.5 then
        spd.logWarning("Low HP before boss fight!")
    end
end
```

**Use Cases:**
- Danger alerts
- Resource warnings
- Error conditions
- Important notifications

**Related Methods:**
- `logMessage()` - Normal messages
- `playSound("ALERT")` - Warning sound

---

### modifyPlayerDamage(multiplier)

Sets a damage multiplier for the player.

**Signature:**
```lua
spd.modifyPlayerDamage(multiplier: number) -> void
```

**Parameters:**
- `multiplier` (number): Damage multiplier (0.1 to 10.0)
  - 1.0 = normal damage
  - 2.0 = double damage
  - 0.5 = half damage

**Returns:**
- void

**Description:**
Modifies all player damage by a multiplier. Effects persist until changed.

**Example:**
```lua
-- Double damage
spd.modifyPlayerDamage(2.0)
spd.logMessage("Damage doubled!")

-- Half damage (hard mode)
spd.modifyPlayerDamage(0.5)
spd.logMessage("Hard mode: 50% damage")

-- Reset to normal
spd.modifyPlayerDamage(1.0)

-- Depth-based scaling
local depth = spd.getCurrentDepth()
local multiplier = 1 + (depth * 0.05)  -- +5% per depth
spd.modifyPlayerDamage(multiplier)
spd.logMessage("Damage: " .. (multiplier * 100) .. "%")

-- Conditional bonuses
function onLevelEnter(context)
    local depth = spd.getCurrentDepth()

    if depth > 20 then
        spd.modifyPlayerDamage(1.5)
        spd.logMessage("Deep floor bonus: +50% damage")
    elseif depth > 10 then
        spd.modifyPlayerDamage(1.25)
        spd.logMessage("Mid-game bonus: +25% damage")
    else
        spd.modifyPlayerDamage(1.0)
    end
end

spd.registerHook("LEVEL_ENTER", "onLevelEnter")
```

**Use Cases:**
- Difficulty modifiers
- Progressive bonuses
- Challenge modes
- Power-ups

**Related Methods:**
- Hook: `DAMAGE_CALCULATE` - Fine-grained damage control
- `getHeroLevel()` - For level-based scaling

**Notes:**
- Multiplier must be 0.1-10.0
- Outside range logged as warning
- Persists until changed
- Affects all player damage

---

### registerHook(hookPoint, functionName)

Registers a hook with default priority (50).

**Signature:**
```lua
spd.registerHook(hookPoint: string, functionName: string) -> boolean
```

**Parameters:**
- `hookPoint` (string): Hook point name (see Hook Reference)
- `functionName` (string): Name of Lua function to call

**Returns:**
- `boolean`: true if registered successfully, false on error

**Description:**
Registers a function to be called at specific game events. Default priority is 50.

**Example:**
```lua
-- Define hook function
function onHeroLevelUp(context)
    local level = context:getData("newLevel")
    spd.logMessage("Leveled up to " .. level)
end

-- Register the hook
local success = spd.registerHook("HERO_LEVEL_UP", "onHeroLevelUp")

if success then
    spd.logMessage("Hook registered")
else
    spd.logWarning("Failed to register hook")
end

-- Multiple hooks
function onLoad()
    spd.registerHook("GAME_START", "onGameStart")
    spd.registerHook("HERO_LEVEL_UP", "onHeroLevelUp")
    spd.registerHook("MOB_DEATH", "onMobDeath")
    spd.registerHook("DEPTH_CHANGE", "onDepthChange")

    spd.logMessage("All hooks registered")
end

onLoad()
```

**Use Cases:**
- Event handling
- Game state monitoring
- Conditional logic
- Statistics tracking

**Related Methods:**
- `registerHookWithPriority()` - Custom priority
- `getAvailableHooks()` - List all hooks

**Notes:**
- Hook function must exist
- Hook name must be valid
- Default priority is 50
- See Hook Reference for all hooks

---

### registerHookWithPriority(hookPoint, functionName, priority)

Registers a hook with custom priority.

**Signature:**
```lua
spd.registerHookWithPriority(hookPoint: string, functionName: string, priority: number) -> boolean
```

**Parameters:**
- `hookPoint` (string): Hook point name
- `functionName` (string): Lua function name
- `priority` (number): Priority (0-100, higher = executes first)

**Returns:**
- `boolean`: true if registered successfully

**Description:**
Registers a hook with specific priority. Higher priority hooks run first.

**Example:**
```lua
-- High priority (runs first)
function criticalDamageModifier(context)
    local damage = context:getData("damage")
    context:setModification("damage", damage * 2)
end

spd.registerHookWithPriority("DAMAGE_CALCULATE", "criticalDamageModifier", 90)

-- Low priority (runs last)
function loggingHandler(context)
    spd.logMessage("Damage calculated")
end

spd.registerHookWithPriority("DAMAGE_CALCULATE", "loggingHandler", 10)

-- Execution order: criticalDamageModifier (90) → loggingHandler (10)
```

**Priority Guidelines:**
- **90-100**: Critical, must run first
- **50-89**: Normal priority (default 50)
- **0-49**: Low priority, can be overridden

**Use Cases:**
- Priority-based execution
- Override other mods
- Logging (low priority)
- Critical modifications (high priority)

**Related Methods:**
- `registerHook()` - Default priority

---

## Persistence Methods

### setModData(key, value)

Stores persistent data for this mod.

**Signature:**
```lua
spd.setModData(key: string, value: any) -> boolean
```

**Parameters:**
- `key` (string): Data key (identifier)
- `value` (string | number | boolean | nil): Value to store (nil to delete)

**Returns:**
- `boolean`: true if stored successfully, false on error

**Description:**
Saves mod-specific data that persists across game sessions. Only supports String, Number, and Boolean types.

**Example:**
```lua
-- Store different types
spd.setModData("highScore", 1000)  -- Number
spd.setModData("playerName", "Hero")  -- String
spd.setModData("hardMode", true)  -- Boolean

-- Delete data (set to nil)
spd.setModData("tempData", nil)

-- Track statistics
function onGameStart(context)
    local runs = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", runs + 1)

    spd.logMessage("Total runs: " .. (runs + 1))
end

-- Save preferences
function savePreferences()
    spd.setModData("soundEnabled", true)
    spd.setModData("difficulty", 2)
    spd.setModData("playerClass", "Warrior")

    spd.logMessage("Preferences saved")
end

-- Achievement tracking
function unlockAchievement(name)
    local key = "achievement_" .. name

    if not spd.getModDataValue(key) then
        spd.setModData(key, true)
        spd.logMessage("Achievement unlocked: " .. name)
        spd.playSound("BADGE")
    end
end

unlockAchievement("first_boss")
```

**Use Cases:**
- Statistics tracking
- Achievements
- Preferences
- Progress tracking
- High scores

**Related Methods:**
- `getModDataValue()` - Retrieve value
- `getModData()` - Get all data
- `clearModData()` - Delete all data

**Notes:**
- Persists across game restarts
- Per-mod storage (isolated)
- Types: String, Number, Boolean only
- nil value deletes key
- Returns false if invalid type

---

### getModDataValue(key)

Retrieves a specific persistent data value.

**Signature:**
```lua
spd.getModDataValue(key: string) -> any
```

**Parameters:**
- `key` (string): Data key

**Returns:**
- `any`: Stored value, or nil if not found

**Description:**
Gets a single value from mod storage.

**Example:**
```lua
-- Retrieve values
local highScore = spd.getModDataValue("highScore")
local playerName = spd.getModDataValue("playerName")
local hardMode = spd.getModDataValue("hardMode")

-- Check if exists
if highScore then
    spd.logMessage("High score: " .. highScore)
else
    spd.logMessage("No high score saved")
end

-- Default values
local runs = spd.getModDataValue("totalRuns") or 0
local difficulty = spd.getModDataValue("difficulty") or 1

-- Increment counters
function incrementCounter(key)
    local count = spd.getModDataValue(key) or 0
    spd.setModData(key, count + 1)
    return count + 1
end

local kills = incrementCounter("totalKills")
spd.logMessage("Total kills: " .. kills)
```

**Use Cases:**
- Load saved data
- Check achievements
- Read preferences
- Counter retrieval

**Related Methods:**
- `setModData()` - Store value
- `getModData()` - Get all data

---

### getModData()

Returns all persistent data as a table.

**Signature:**
```lua
spd.getModData() -> table
```

**Returns:**
- `table`: All stored data (defensive copy)

**Description:**
Gets all mod data in a single table. Returns a copy, so modifications don't affect storage.

**Example:**
```lua
local data = spd.getModData()

-- Iterate all data
for key, value in pairs(data) do
    spd.logMessage(key .. " = " .. tostring(value))
end

-- Check if empty
if next(data) == nil then
    spd.logMessage("No data stored")
else
    spd.logMessage("Data entries: " .. #data)
end

-- Export/backup
function backupData()
    local data = spd.getModData()
    local backup = ""

    for key, value in pairs(data) do
        backup = backup .. key .. "=" .. tostring(value) .. "\n"
    end

    spd.logMessage("=== Backup ===")
    spd.logMessage(backup)
end
```

**Use Cases:**
- Data inspection
- Debugging
- Backup/export
- Full data iteration

**Related Methods:**
- `getModDataValue()` - Get single value
- `clearModData()` - Delete all

---

### clearModData()

Deletes all persistent data for this mod.

**Signature:**
```lua
spd.clearModData() -> void
```

**Returns:**
- void

**Description:**
Permanently deletes all stored mod data. Cannot be undone.

**Example:**
```lua
-- Clear all data
spd.clearModData()
spd.logMessage("All mod data cleared")

-- Reset with confirmation
function resetModData()
    local confirm = true  -- In real mod, get user confirmation

    if confirm then
        spd.clearModData()
        spd.logMessage("Mod data reset")
    end
end

-- Selective clear (manual)
function clearAchievements()
    local data = spd.getModData()

    for key, value in pairs(data) do
        if string.find(key, "achievement_") then
            spd.setModData(key, nil)
        end
    end

    spd.logMessage("Achievements cleared")
end
```

**Use Cases:**
- Factory reset
- Testing
- Data corruption recovery
- Mod uninstall cleanup

**Related Methods:**
- `setModData()` - Store data
- `getModData()` - View data before clearing

**Warning:** This is permanent and cannot be undone!

---

## Utility Methods

### getModId()

Returns this mod's unique ID.

**Signature:**
```lua
spd.getModId() -> string
```

**Returns:**
- `string`: Mod ID from metadata.json

**Description:**
Gets the unique identifier for this mod.

**Example:**
```lua
local modId = spd.getModId()
spd.logMessage("Mod ID: " .. modId)

-- Namespace data keys
function getNamespacedKey(key)
    return spd.getModId() .. "_" .. key
end

local key = getNamespacedKey("score")
-- Result: "com.example.mymod_score"
```

**Use Cases:**
- Logging/identification
- Namespacing
- Debug output

**Related Methods:**
- `getModConfig()` - Full config
- `getAPIVersion()` - API version

---

### getAPIVersion()

Returns the API version.

**Signature:**
```lua
spd.getAPIVersion() -> string
```

**Returns:**
- `string`: API version (e.g., "1.0.0")

**Description:**
Gets the game API version. Use for compatibility checks.

**Example:**
```lua
local apiVersion = spd.getAPIVersion()
spd.logMessage("API version: " .. apiVersion)

-- Version check
if apiVersion ~= "1.0.0" then
    spd.logWarning("Expected API v1.0.0, got " .. apiVersion)
end

-- Compatibility function
function checkCompatibility()
    local version = spd.getAPIVersion()
    local major = tonumber(string.sub(version, 1, 1))

    if major ~= 1 then
        spd.logWarning("Incompatible API version!")
        return false
    end

    return true
end

if checkCompatibility() then
    spd.logMessage("API compatible")
end
```

**Use Cases:**
- Compatibility checking
- Version detection
- Feature availability

**Related Methods:**
- `getModConfig()` - Mod version

---

### getAvailableHooks()

Returns a comma-separated list of all hook points.

**Signature:**
```lua
spd.getAvailableHooks() -> string
```

**Returns:**
- `string`: All hook names, comma-separated

**Description:**
Gets a list of all available hooks for registration.

**Example:**
```lua
local hooks = spd.getAvailableHooks()
spd.logMessage("Available hooks:")
spd.logMessage(hooks)

-- Parse and count
local count = 1
for match in string.gmatch(hooks, ",") do
    count = count + 1
end

spd.logMessage("Total hooks: " .. count)

-- Validate hook name
function isValidHook(hookName)
    local hooks = spd.getAvailableHooks()
    return string.find(hooks, hookName) ~= nil
end

if isValidHook("HERO_LEVEL_UP") then
    spd.logMessage("Valid hook")
end
```

**Use Cases:**
- Hook discovery
- Validation
- Documentation
- Debugging

**Related Methods:**
- `registerHook()` - Register hooks

---

### getAllowedSounds()

Returns a list of sounds mods can play.

**Signature:**
```lua
spd.getAllowedSounds() -> table
```

**Returns:**
- `table`: Array of sound ID strings

**Description:**
Gets all whitelisted sound IDs that can be played via `playSound()`.

**Example:**
```lua
local sounds = spd.getAllowedSounds()

spd.logMessage("Allowed sounds:")
for i, sound in ipairs(sounds) do
    spd.logMessage(i .. ". " .. sound)
end

-- Random sound
function playRandomSound()
    local sounds = spd.getAllowedSounds()
    local index = math.random(#sounds)
    spd.playSound(sounds[index])
end

-- Check if sound allowed
function isSoundAllowed(soundId)
    local sounds = spd.getAllowedSounds()

    for _, sound in ipairs(sounds) do
        if sound == soundId then
            return true
        end
    end

    return false
end
```

**Use Cases:**
- Sound discovery
- Validation
- Random effects

**Related Methods:**
- `playSound()` - Play sound

---

## Complete Example

Here's a complete mod demonstrating all API categories:

```lua
--[[
  Complete API Demo Mod
  Demonstrates all API methods
]]

local MOD_VERSION = "1.0.0"

-- Initialize
function onLoad()
    spd.logMessage("=== API Demo Mod v" .. MOD_VERSION .. " ===")

    -- Utility methods
    spd.logMessage("Mod ID: " .. spd.getModId())
    spd.logMessage("API Version: " .. spd.getAPIVersion())

    -- Initialize persistent data
    if not spd.getModDataValue("initialized") then
        spd.setModData("initialized", true)
        spd.setModData("totalRuns", 0)
        spd.setModData("totalKills", 0)
        spd.logMessage("Data initialized")
    end

    -- Register hooks
    spd.registerHook("GAME_START", "onGameStart")
    spd.registerHook("HERO_LEVEL_UP", "onLevelUp")
    spd.registerHook("MOB_DEATH", "onMobDeath")
    spd.registerHook("DEPTH_CHANGE", "onDepthChange")
    spd.registerHookWithPriority("DAMAGE_CALCULATE", "onDamage", 75)

    spd.logMessage("Hooks registered")
end

-- Game start
function onGameStart(context)
    spd.logMessage("=== Game Started ===")

    -- Hero info
    spd.logMessage("Level: " .. spd.getHeroLevel())
    spd.logMessage("HP: " .. spd.getHeroHealth() .. "/" .. spd.getHeroMaxHealth())
    spd.logMessage("STR: " .. spd.getHeroStrength())
    spd.logMessage("Gold: " .. spd.getHeroGold())

    -- Equipment
    spd.logMessage("Weapon: " .. spd.getEquippedWeapon())
    spd.logMessage("Armor: " .. spd.getEquippedArmor())

    -- Dungeon info
    spd.logMessage("Depth: " .. spd.getCurrentDepth())
    spd.logMessage("Type: " .. spd.getCurrentLevelType())

    -- Game state
    spd.logMessage("Custom run: " .. tostring(spd.isCustomRun()))

    -- Persistence
    local runs = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", runs + 1)
    spd.logMessage("Total runs: " .. (runs + 1))

    -- Sound
    spd.playSound("BADGE")
end

-- Level up
function onLevelUp(context)
    local level = context:getData("newLevel")

    spd.logMessage("Level up: " .. level)
    spd.playSound("LEVELUP")

    -- Every 5 levels
    if level % 5 == 0 then
        spd.modifyPlayerDamage(1.1)
        spd.logMessage("Damage bonus!")
        spd.playSound("BADGE")
    end
end

-- Mob death
function onMobDeath(context)
    local name = context:getData("mobName")
    local gold = context:getData("goldDrop") or 0

    -- Track kills
    local kills = spd.getModDataValue("totalKills") or 0
    spd.setModData("totalKills", kills + 1)

    spd.logMessage(name .. " killed (" .. (kills + 1) .. " total)")

    -- Bonus gold
    if gold > 0 then
        context:setModification("goldDrop", gold * 1.5)
        spd.playSound("GOLD")
    end
end

-- Depth change
function onDepthChange(context)
    local newDepth = context:getData("newDepth")

    spd.logMessage("Depth " .. newDepth)

    if spd.isBossLevel() then
        spd.logWarning("BOSS FLOOR!")
        spd.playSound("ALERT")

        -- Check preparedness
        local hp = spd.getHeroHealth()
        local potions = spd.getItemCount("PotionOfHealing")

        spd.logMessage("HP: " .. hp)
        spd.logMessage("Potions: " .. potions)

        if hp < 50 then
            spd.logWarning("Low HP before boss!")
        end
    end
end

-- Damage calculation
function onDamage(context)
    local isHero = context:getData("isHeroAttacking")

    if isHero then
        local depth = spd.getCurrentDepth()
        local damage = context:getData("damage")

        -- Depth scaling
        local multiplier = 1 + (depth * 0.05)
        context:setModification("damage", damage * multiplier)
    end
end

-- Initialize mod
onLoad()
```

This example demonstrates:
- All API categories
- Proper error handling
- Persistent data management
- Hook registration and usage
- Sound effects
- Logging
- Context data access and modification

---

For hook details, see [Hook Reference](HOOK_REFERENCE.md).

For mod creation guide, see [Mod Developer Guide](MOD_DEVELOPER_GUIDE.md).
