# Hook Reference
## Complete Reference for All Game Event Hooks

**Version:** 1.0.0
**Compatible with:** Shattered Pixel Dungeon v3.2.4
**Last Updated:** November 2025

---

## Table of Contents

1. [Introduction](#introduction)
2. [Hook Execution Model](#hook-execution-model)
3. [Game State Hooks](#game-state-hooks)
4. [Level Hooks](#level-hooks)
5. [Hero Hooks](#hero-hooks)
6. [Mob Hooks](#mob-hooks)
7. [Item Hooks](#item-hooks)
8. [Combat Hooks](#combat-hooks)
9. [UI Hooks](#ui-hooks)
10. [Custom Run Hooks](#custom-run-hooks)
11. [Quick Reference Table](#quick-reference-table)

---

## Introduction

**Hooks** are predefined points in the game code where mods can execute custom logic. Each hook:
- Fires at a specific game event
- Receives a **context** with event data
- Can modify game behavior through context modifications
- May be cancellable (preventing the event)

### Context Object

Every hook receives a `context` object with these methods:

```lua
-- Reading data
local value = context:getData("keyName")
local allData = context:getAllData()

-- Modifying behavior
context:setModification("keyName", newValue)
local modValue = context:getModification("keyName")
local hasModification = context:hasModification("keyName")

-- Cancelling events (if supported)
context:cancel()
local isCancelled = context:isCancelled()
```

### Hook Priority

Multiple mods can register the same hook. Execution order:
- **Priority 90-100**: Highest priority (runs first)
- **Priority 50-89**: Normal priority (default is 50)
- **Priority 0-49**: Low priority (runs last)

Higher priority hooks run first and can override lower priority hooks.

---

## Hook Execution Model

### Execution Flow

1. Game event occurs
2. All registered hooks are collected
3. Hooks sorted by priority (high to low)
4. Each hook executes in order
5. If any hook cancels, remaining hooks are skipped
6. Modifications are applied to game state

### Example Execution

```
Event: HERO_LEVEL_UP
Registered hooks:
  - ModA priority 90
  - ModB priority 50
  - ModC priority 50

Execution order: ModA → ModB → ModC

If ModA cancels:
  - ModB and ModC are skipped
  - Hero does not level up
```

### Performance Notes

- **Fast path**: If no hooks registered, zero overhead
- **Timeout**: Hooks exceeding 100ms are terminated
- **Error handling**: Errors don't crash game, mod is disabled after 5 errors

---

## Game State Hooks

### GAME_START

**Description:** Fires when a new game begins (before first level generation).

**When it fires:**
- New game created from main menu
- After hero and class selection
- Before level 1 is generated

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `heroClass` | string | Selected hero class ("WARRIOR", "MAGE", "ROGUE", "HUNTRESS") |
| `difficulty` | string | Game difficulty ("NORMAL", "CUSTOM") |
| `seed` | number | Random seed for this run |

**Can cancel:** No

**Can modify:** No (informational only)

**Example:**

```lua
function onGameStart(context)
    local heroClass = context:getData("heroClass")
    local seed = context:getData("seed")

    spd.logMessage("Starting new " .. heroClass .. " run (seed: " .. seed .. ")")

    -- Initialize mod-specific run data
    spd.setModData("currentRunKills", 0)
    spd.setModData("currentRunDamage", 0)

    -- Track total runs
    local totalRuns = spd.getModDataValue("totalRuns") or 0
    spd.setModData("totalRuns", totalRuns + 1)
end

spd.registerHook("GAME_START", "onGameStart")
```

---

### GAME_LOAD

**Description:** Fires when a saved game is loaded from disk.

**When it fires:**
- Player selects "Continue" from main menu
- Game restored from save file
- After all game state is deserialized

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Saved depth |
| `heroLevel` | number | Saved hero level |
| `playTime` | number | Total play time in minutes |
| `version` | string | Game version that created the save |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onGameLoad(context)
    local depth = context:getData("depth")
    local playTime = context:getData("playTime")

    spd.logMessage("Loaded save at depth " .. depth .. " (" .. playTime .. " minutes)")

    -- Migrate old mod data if needed
    local modVersion = spd.getModDataValue("version")
    if not modVersion or modVersion < "2.0.0" then
        migrateOldData()
    end
end

spd.registerHook("GAME_LOAD", "onGameLoad")
```

---

### GAME_SAVE

**Description:** Fires when the game is being saved to disk.

**When it fires:**
- Auto-save on depth change
- Manual save & quit
- Before game closes

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Current depth |
| `heroLevel` | number | Current hero level |
| `playTime` | number | Total play time in minutes |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onGameSave(context)
    local depth = context:getData("depth")

    -- Save mod statistics
    local kills = spd.getModDataValue("currentRunKills") or 0
    spd.setModData("lastDepthSaved", depth)
    spd.setModData("lastKillsSaved", kills)

    spd.logMessage("Game saved at depth " .. depth)
end

spd.registerHook("GAME_SAVE", "onGameSave")
```

---

### DEPTH_CHANGE

**Description:** Fires when the hero changes dungeon depth (goes up or down stairs).

**When it fires:**
- Hero descends to next level
- Hero ascends to previous level
- After new level is generated (if descending)

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `oldDepth` | number | Previous depth |
| `newDepth` | number | New depth |
| `ascending` | boolean | true if going up, false if going down |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onDepthChange(context)
    local oldDepth = context:getData("oldDepth")
    local newDepth = context:getData("newDepth")
    local ascending = context:getData("ascending")

    if ascending then
        spd.logMessage("Ascending from " .. oldDepth .. " to " .. newDepth)
    else
        spd.logMessage("Descending from " .. oldDepth .. " to " .. newDepth)

        -- Grant bonus on every 5th floor
        if newDepth % 5 == 0 then
            spd.playSound("BADGE")
            spd.logMessage("Milestone floor! Bonus activated.")
        end
    end
end

spd.registerHook("DEPTH_CHANGE", "onDepthChange")
```

---

### BOSS_DEFEATED

**Description:** Fires when a boss enemy is killed.

**When it fires:**
- Boss mob's HP reaches 0
- Before boss death animation
- After boss loot is generated

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `bossName` | string | Name of the boss ("Goo", "Tengu", "DM-300", "King", "Yog") |
| `depth` | number | Boss floor depth |
| `goldDrop` | number | Gold dropped by boss |
| `damageTaken` | number | Total damage hero took during fight |

**Can cancel:** No

**Can modify:**
- `goldDrop` (number): Modify gold reward

**Example:**

```lua
function onBossDefeated(context)
    local bossName = context:getData("bossName")
    local goldDrop = context:getData("goldDrop")
    local damageTaken = context:getData("damageTaken")

    spd.logMessage(bossName .. " defeated!")
    spd.playSound("BADGE")

    -- Bonus gold for flawless victory
    if damageTaken == 0 then
        local bonusGold = goldDrop * 2
        context:setModification("goldDrop", bonusGold)
        spd.logMessage("Flawless victory! Gold doubled: " .. bonusGold)
    end
end

spd.registerHook("BOSS_DEFEATED", "onBossDefeated")
```

---

### GAME_WIN

**Description:** Fires when the hero wins the game by defeating the final boss.

**When it fires:**
- After final boss (Yog-Dzewa) is defeated
- Before victory screen
- Before statistics are calculated

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `heroLevel` | number | Final hero level |
| `gold` | number | Final gold amount |
| `playTime` | number | Total play time in minutes |
| `kills` | number | Total enemies killed |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onGameWin(context)
    local playTime = context:getData("playTime")
    local kills = context:getData("kills")

    spd.logMessage("Victory! Time: " .. playTime .. " minutes, Kills: " .. kills)
    spd.playSound("BADGE")

    -- Track wins
    local wins = spd.getModDataValue("totalWins") or 0
    spd.setModData("totalWins", wins + 1)

    -- Check for speed run achievement
    if playTime < 60 then
        spd.logMessage("Achievement: Speed Run (< 60 minutes)!")
    end
end

spd.registerHook("GAME_WIN", "onGameWin")
```

---

## Level Hooks

### LEVEL_GENERATE

**Description:** Fires before a new level is procedurally generated.

**When it fires:**
- Before level builder runs
- Before rooms are placed
- Before items/mobs are spawned

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Level depth being generated |
| `branch` | number | Branch ID (0 = main path) |
| `isBossLevel` | boolean | true if this is a boss level |

**Can cancel:** No

**Can modify:**
- `roomCount` (number): Number of rooms to generate
- `mobCount` (number): Number of mobs to spawn
- `itemCount` (number): Number of items to place

**Example:**

```lua
function onLevelGenerate(context)
    local depth = context:getData("depth")
    local isBoss = context:getData("isBossLevel")

    if isBoss then
        spd.logMessage("Generating boss level at depth " .. depth)
    else
        -- Add more mobs in deep levels
        if depth > 15 then
            local baseMobs = context:getData("mobCount") or 10
            context:setModification("mobCount", baseMobs + 3)
            spd.logMessage("Increased mob count for depth " .. depth)
        end
    end
end

spd.registerHook("LEVEL_GENERATE", "onLevelGenerate")
```

---

### LEVEL_GENERATE_POST

**Description:** Fires after level generation is complete.

**When it fires:**
- After all rooms placed
- After all items and mobs spawned
- Before hero enters level

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Generated level depth |
| `roomCount` | number | Actual rooms created |
| `mobCount` | number | Actual mobs spawned |
| `itemCount` | number | Actual items placed |

**Can cancel:** No

**Can modify:** No (generation already complete)

**Example:**

```lua
function onLevelGeneratePost(context)
    local depth = context:getData("depth")
    local mobs = context:getData("mobCount")
    local items = context:getData("itemCount")

    spd.logMessage("Level " .. depth .. " generated: " .. mobs .. " mobs, " .. items .. " items")
end

spd.registerHook("LEVEL_GENERATE_POST", "onLevelGeneratePost")
```

---

### LEVEL_ENTER

**Description:** Fires when the hero enters a level (new or returning).

**When it fires:**
- After level generation (if new)
- After hero is placed on level
- Before first game turn

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Current depth |
| `isNewLevel` | boolean | true if newly generated, false if returning |
| `levelType` | string | Level type ("SEWERS", "PRISON", etc.) |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onLevelEnter(context)
    local depth = context:getData("depth")
    local isNew = context:getData("isNewLevel")
    local type = context:getData("levelType")

    if isNew then
        spd.logMessage("Entered new " .. type .. " level (depth " .. depth .. ")")
        spd.playSound("SECRET")

        -- Apply depth-based bonuses
        if depth > 20 then
            spd.modifyPlayerDamage(1.2)
            spd.logMessage("Deep floor bonus: +20% damage")
        end
    else
        spd.logMessage("Returned to depth " .. depth)
    end
end

spd.registerHook("LEVEL_ENTER", "onLevelEnter")
```

---

### LEVEL_EXIT

**Description:** Fires when the hero is about to leave a level.

**When it fires:**
- Hero uses stairs up/down
- Before depth changes
- Before save (if descending)

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `depth` | number | Current depth being left |
| `turnCount` | number | Turns spent on this level |
| `mobsKilled` | number | Mobs killed on this level |
| `damageDealt` | number | Total damage dealt on this level |
| `damageTaken` | number | Total damage taken on this level |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onLevelExit(context)
    local depth = context:getData("depth")
    local turns = context:getData("turnCount")
    local killed = context:getData("mobsKilled")
    local damaged = context:getData("damageTaken")

    spd.logMessage("Leaving depth " .. depth .. " (turns: " .. turns .. ", kills: " .. killed .. ")")

    -- Check for no-damage achievement
    if damaged == 0 and killed > 0 then
        spd.logMessage("Perfect floor! No damage taken.")
        spd.playSound("BADGE")

        -- Track consecutive perfect floors
        local perfect = spd.getModDataValue("perfectFloors") or 0
        spd.setModData("perfectFloors", perfect + 1)
    else
        spd.setModData("perfectFloors", 0)
    end
end

spd.registerHook("LEVEL_EXIT", "onLevelExit")
```

---

## Hero Hooks

### HERO_LEVEL_UP

**Description:** Fires before the hero gains a level.

**When it fires:**
- Hero gains enough XP for next level
- Before level is incremented
- Before stat increases applied

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `oldLevel` | number | Current level |
| `newLevel` | number | Level after gaining |
| `experience` | number | Total XP |

**Can cancel:** Yes (prevents level up)

**Can modify:**
- `healthBonus` (number): Additional max HP gain

**Example:**

```lua
function onHeroLevelUp(context)
    local oldLevel = context:getData("oldLevel")
    local newLevel = context:getData("newLevel")

    spd.logMessage("Leveling up: " .. oldLevel .. " -> " .. newLevel)

    -- Bonus HP every 5 levels
    if newLevel % 5 == 0 then
        context:setModification("healthBonus", 10)
        spd.logMessage("Milestone bonus: +10 max HP")
        spd.playSound("BADGE")
    end
end

spd.registerHook("HERO_LEVEL_UP", "onHeroLevelUp")
```

---

### HERO_LEVEL_UP_POST

**Description:** Fires after the hero has gained a level.

**When it fires:**
- After level is incremented
- After stats are increased
- After talent points awarded

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `newLevel` | number | New hero level |
| `maxHealth` | number | New max HP |
| `strength` | number | Current strength |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onHeroLevelUpPost(context)
    local level = context:getData("newLevel")
    local hp = context:getData("maxHealth")

    spd.logMessage("Now level " .. level .. " with " .. hp .. " max HP")
    spd.playSound("LEVELUP")

    if level == 30 then
        spd.logMessage("Max level reached! You are legendary!")
        spd.playSound("BADGE")
    end
end

spd.registerHook("HERO_LEVEL_UP_POST", "onHeroLevelUpPost")
```

---

### HERO_TAKE_DAMAGE

**Description:** Fires before the hero takes damage.

**When it fires:**
- Hero hit by enemy
- Environmental damage (fire, poison, etc.)
- Before armor reduction applied

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `damage` | number | Incoming damage |
| `damageType` | string | Type ("PHYSICAL", "MAGICAL", "FIRE", "POISON") |
| `source` | string | Damage source (mob name or "ENVIRONMENT") |
| `currentHealth` | number | Hero's current HP |

**Can cancel:** Yes (negates damage completely)

**Can modify:**
- `damage` (number): Modify damage amount

**Example:**

```lua
function onHeroTakeDamage(context)
    local damage = context:getData("damage")
    local source = context:getData("source")
    local currentHP = context:getData("currentHealth")

    spd.logMessage("Taking " .. damage .. " damage from " .. source)

    -- One-time "save from death" ability
    if currentHP - damage <= 0 then
        local hasRevive = spd.getModDataValue("hasRevive")

        if not hasRevive then
            -- Negate lethal damage
            context:cancel()
            spd.logMessage("Death prevented by special ability!")
            spd.playSound("ALERT")
            spd.setModData("hasRevive", true)
            return
        end
    end

    -- Reduce damage if low health
    if currentHP < 20 then
        context:setModification("damage", damage * 0.5)
        spd.logMessage("Low health protection: damage halved")
    end
end

spd.registerHookWithPriority("HERO_TAKE_DAMAGE", "onHeroTakeDamage", 80)
```

---

### HERO_TAKE_DAMAGE_POST

**Description:** Fires after the hero has taken damage.

**When it fires:**
- After damage applied
- After HP reduced
- After buffs/effects triggered

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `damageDealt` | number | Actual damage dealt (after armor) |
| `currentHealth` | number | Hero's current HP after damage |
| `damageType` | string | Type of damage |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onHeroTakeDamagePost(context)
    local damaged = context:getData("damageDealt")
    local hp = context:getData("currentHealth")

    -- Reset "no damage" streak
    spd.setModData("damagelessTurns", 0)

    if hp < 30 then
        spd.logWarning("Critical health: " .. hp .. " HP!")
    end
end

spd.registerHook("HERO_TAKE_DAMAGE_POST", "onHeroTakeDamagePost")
```

---

### HERO_DEATH

**Description:** Fires when the hero dies.

**When it fires:**
- Hero's HP reaches 0
- Before death is finalized
- Can be cancelled to prevent death

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `killedBy` | string | What killed the hero |
| `depth` | number | Depth of death |
| `level` | number | Hero's level at death |
| `gold` | number | Gold at death |

**Can cancel:** Yes (resurrects hero)

**Can modify:**
- `reviveHealth` (number): HP to restore if revived

**Example:**

```lua
function onHeroDeath(context)
    local killer = context:getData("killedBy")
    local depth = context:getData("depth")

    spd.logMessage("Killed by " .. killer .. " at depth " .. depth)

    -- Ankh-like revive (one time)
    local hasAnkh = spd.getModDataValue("modAnkh")

    if hasAnkh then
        context:cancel()
        context:setModification("reviveHealth", 50)
        spd.setModData("modAnkh", false)
        spd.logMessage("Revived by Mod Ankh!")
        spd.playSound("ALERT")
    end
end

spd.registerHookWithPriority("HERO_DEATH", "onHeroDeath", 90)
```

---

### HERO_ATTACK

**Description:** Fires before the hero attacks.

**When it fires:**
- Hero targets enemy
- Before accuracy check
- Before damage calculation

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `target` | string | Target enemy name |
| `weaponName` | string | Equipped weapon |
| `baseDamage` | number | Base damage before modifiers |

**Can cancel:** Yes (prevents attack)

**Can modify:**
- `baseDamage` (number): Modify damage
- `accuracy` (number): Modify hit chance

**Example:**

```lua
function onHeroAttack(context)
    local target = context:getData("target")
    local damage = context:getData("baseDamage")

    -- Bonus damage against bosses
    if string.find(target, "Boss") or string.find(target, "King") then
        context:setModification("baseDamage", damage * 1.5)
        spd.logMessage("Boss slayer bonus: +50% damage")
    end

    -- Guaranteed hit on first attack
    local firstAttack = spd.getModDataValue("firstAttack")
    if not firstAttack then
        context:setModification("accuracy", 999)
        spd.setModData("firstAttack", true)
    end
end

spd.registerHook("HERO_ATTACK", "onHeroAttack")
```

---

### HERO_ATTACK_POST

**Description:** Fires after hero's attack completes.

**When it fires:**
- After hit/miss determined
- After damage dealt (if hit)
- After on-hit effects

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `target` | string | Target name |
| `hit` | boolean | true if attack hit |
| `damageDealt` | number | Actual damage (0 if missed) |
| `killed` | boolean | true if target died |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onHeroAttackPost(context)
    local hit = context:getData("hit")
    local damage = context:getData("damageDealt")
    local killed = context:getData("killed")

    if hit then
        if killed then
            spd.logMessage("Killed enemy with " .. damage .. " damage!")
            spd.playSound("HIT")
        else
            spd.logMessage("Hit for " .. damage .. " damage")
        end
    else
        spd.logMessage("Attack missed!")
        spd.playSound("MISS")
    end
end

spd.registerHook("HERO_ATTACK_POST", "onHeroAttackPost")
```

---

### HERO_USE_ITEM

**Description:** Fires before the hero uses a consumable item.

**When it fires:**
- Player activates item (potion, scroll, food)
- Before item effect applies
- Before item is consumed

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemType` | string | Item class name |
| `itemName` | string | Display name |
| `identified` | boolean | true if item is identified |

**Can cancel:** Yes (prevents item use, doesn't consume)

**Can modify:**
- `effectMultiplier` (number): Multiply item effect strength

**Example:**

```lua
function onHeroUseItem(context)
    local itemName = context:getData("itemName")
    local itemType = context:getData("itemType")

    spd.logMessage("Using: " .. itemName)

    -- Double healing potion effectiveness
    if itemType == "PotionOfHealing" then
        context:setModification("effectMultiplier", 2.0)
        spd.logMessage("Healing bonus: 2x effectiveness!")
    end

    -- Prevent using last health potion (safety)
    if itemType == "PotionOfHealing" then
        local count = spd.getItemCount("PotionOfHealing")
        local safetyMode = spd.getModDataValue("safetyMode")

        if count == 1 and safetyMode then
            context:cancel()
            spd.logWarning("Safety mode: Can't use last healing potion")
        end
    end
end

spd.registerHook("HERO_USE_ITEM", "onHeroUseItem")
```

---

### HERO_EQUIP_ITEM

**Description:** Fires before the hero equips an item.

**When it fires:**
- Player equips weapon/armor/ring/artifact
- Before item is equipped
- Before previous item is unequipped

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemType` | string | Item class name |
| `itemName` | string | Display name |
| `upgradeLevel` | number | Item upgrade level |
| `slot` | string | Equipment slot ("WEAPON", "ARMOR", "RING", "ARTIFACT", "MISC") |

**Can cancel:** Yes (prevents equipping)

**Can modify:** No

**Example:**

```lua
function onHeroEquip(context)
    local name = context:getData("itemName")
    local slot = context:getData("slot")
    local upgrade = context:getData("upgradeLevel")

    spd.logMessage("Equipping " .. name .. " (+" .. upgrade .. ") to " .. slot)

    -- Prevent equipping cursed items (if detected)
    local cursed = context:getData("cursed")
    if cursed then
        local allowCursed = spd.getModDataValue("allowCursed")
        if not allowCursed then
            context:cancel()
            spd.logWarning("Prevented equipping cursed item!")
        end
    end

    -- Sound effect for high-level gear
    if upgrade >= 10 then
        spd.playSound("BADGE")
    end
end

spd.registerHook("HERO_EQUIP_ITEM", "onHeroEquip")
```

---

### HERO_SPEND_TURN

**Description:** Fires at the end of the hero's turn.

**When it fires:**
- After hero action completes
- Before next actor's turn
- Every hero turn

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `actionType` | string | Action taken ("MOVE", "ATTACK", "WAIT", "ITEM") |
| `turnNumber` | number | Total turns elapsed |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onHeroSpendTurn(context)
    local action = context:getData("actionType")
    local turn = context:getData("turnNumber")

    -- Every 100 turns, grant bonus
    if turn % 100 == 0 then
        spd.logMessage("100 turn milestone!")
        spd.playSound("BADGE")
    end

    -- Track turns without taking damage
    local noHitTurns = spd.getModDataValue("damagelessTurns") or 0
    spd.setModData("damagelessTurns", noHitTurns + 1)
end

spd.registerHook("HERO_SPEND_TURN", "onHeroSpendTurn")
```

**Warning:** This hook fires VERY frequently. Keep logic minimal and fast.

---

## Mob Hooks

### MOB_SPAWN

**Description:** Fires when an enemy is spawned on a level.

**When it fires:**
- During level generation
- Random enemy spawns
- Before mob is placed

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `mobType` | string | Enemy class name |
| `mobName` | string | Display name |
| `depth` | number | Current depth |
| `health` | number | Base health |

**Can cancel:** Yes (prevents spawn)

**Can modify:**
- `health` (number): Modify HP
- `damage` (number): Modify damage
- `accuracy` (number): Modify hit chance
- `evasion` (number): Modify dodge chance

**Example:**

```lua
function onMobSpawn(context)
    local name = context:getData("mobName")
    local depth = context:getData("depth")
    local hp = context:getData("health")

    -- Scale enemy HP with depth
    local multiplier = 1 + (depth * 0.05)  -- +5% per depth
    context:setModification("health", hp * multiplier)

    spd.logMessage("Spawned " .. name .. " with " .. (hp * multiplier) .. " HP")

    -- Rare "elite" enemies (10% chance)
    if math.random() < 0.1 then
        context:setModification("health", hp * 2)
        context:setModification("damage", context:getData("damage") * 1.5)
        spd.logMessage("Elite enemy spawned!")
        spd.playSound("ALERT")
    end
end

spd.registerHook("MOB_SPAWN", "onMobSpawn")
```

---

### MOB_TAKE_DAMAGE

**Description:** Fires before an enemy takes damage.

**When it fires:**
- Enemy hit by hero or environment
- Before armor reduction
- Before damage applied

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `mobName` | string | Enemy name |
| `damage` | number | Incoming damage |
| `damageType` | string | Damage type |
| `currentHealth` | number | Enemy's current HP |
| `source` | string | Damage source ("HERO", "ENVIRONMENT", etc.) |

**Can cancel:** Yes (negates damage)

**Can modify:**
- `damage` (number): Modify damage amount

**Example:**

```lua
function onMobTakeDamage(context)
    local mobName = context:getData("mobName")
    local damage = context:getData("damage")
    local hp = context:getData("currentHealth")

    -- Bosses take less damage when low HP
    if string.find(mobName, "Boss") and hp < 50 then
        local reducedDamage = damage * 0.7
        context:setModification("damage", reducedDamage)
        spd.logMessage("Boss enraged: reduced damage")
    end
end

spd.registerHook("MOB_TAKE_DAMAGE", "onMobTakeDamage")
```

---

### MOB_DEATH

**Description:** Fires when an enemy dies.

**When it fires:**
- Enemy HP reaches 0
- Before loot drop
- Before XP awarded

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `mobName` | string | Enemy name |
| `mobType` | string | Enemy class |
| `depth` | number | Current depth |
| `experience` | number | XP to award |
| `goldDrop` | number | Gold to drop (may be 0) |
| `killedBy` | string | What killed it ("HERO", mob name, "ENVIRONMENT") |

**Can cancel:** No

**Can modify:**
- `experience` (number): Modify XP reward
- `goldDrop` (number): Modify gold reward

**Example:**

```lua
function onMobDeath(context)
    local name = context:getData("mobName")
    local xp = context:getData("experience")
    local gold = context:getData("goldDrop")

    spd.logMessage(name .. " killed! +" .. xp .. " XP")

    -- Bonus gold from all kills
    if gold > 0 then
        context:setModification("goldDrop", gold * 1.5)
        spd.playSound("GOLD")
    end

    -- Track kills
    local kills = spd.getModDataValue("totalKills") or 0
    spd.setModData("totalKills", kills + 1)

    -- Achievement: 100 kills
    if kills + 1 == 100 then
        spd.logMessage("Achievement: 100 enemies slain!")
        spd.playSound("BADGE")
    end
end

spd.registerHook("MOB_DEATH", "onMobDeath")
```

---

### MOB_ATTACK

**Description:** Fires before an enemy attacks the hero.

**When it fires:**
- Enemy targets hero
- Before accuracy check
- Before damage calculation

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `mobName` | string | Attacker name |
| `baseDamage` | number | Base damage |
| `accuracy` | number | Hit chance |

**Can cancel:** Yes (prevents attack)

**Can modify:**
- `baseDamage` (number): Modify damage
- `accuracy` (number): Modify hit chance

**Example:**

```lua
function onMobAttack(context)
    local mobName = context:getData("mobName")
    local damage = context:getData("damage")

    -- Weaken first enemy attack of each floor
    local firstAttack = spd.getModDataValue("enemyFirstAttack_" .. spd.getCurrentDepth())

    if not firstAttack then
        context:setModification("baseDamage", damage * 0.5)
        spd.logMessage("First attack of floor: damage reduced")
        spd.setModData("enemyFirstAttack_" .. spd.getCurrentDepth(), true)
    end
end

spd.registerHook("MOB_ATTACK", "onMobAttack")
```

---

### MOB_AI_STEP

**Description:** Fires during enemy AI processing each turn.

**When it fires:**
- Every enemy, every turn
- During AI decision making
- Before enemy takes action

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `mobName` | string | Enemy name |
| `state` | string | AI state ("HUNTING", "WANDERING", "FLEEING", "SLEEPING", "PASSIVE") |
| `canSeeHero` | boolean | true if hero is visible |
| `distanceToHero` | number | Distance to hero in tiles |

**Can cancel:** No

**Can modify:**
- `state` (string): Force different AI state

**Example:**

```lua
function onMobAIStep(context)
    local name = context:getData("mobName")
    local state = context:getData("state")
    local canSee = context:getData("canSeeHero")

    -- Make enemies more aggressive
    if state == "WANDERING" and canSee then
        context:setModification("state", "HUNTING")
    end
end

spd.registerHook("MOB_AI_STEP", "onMobAIStep")
```

**Warning:** This hook fires EXTREMELY frequently (every enemy, every turn). Keep logic minimal.

---

## Item Hooks

### ITEM_DROP

**Description:** Fires when an item is generated as loot.

**When it fires:**
- Random item generation
- Enemy death loot
- Chest/room rewards

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemType` | string | Item class name |
| `itemCategory` | string | Category ("WEAPON", "ARMOR", "POTION", "SCROLL", "FOOD", etc.) |
| `quantity` | number | Stack size |
| `upgradeLevel` | number | Upgrade level (weapons/armor) |
| `depth` | number | Current depth |

**Can cancel:** Yes (prevents drop)

**Can modify:**
- `quantity` (number): Modify stack size
- `upgradeLevel` (number): Modify upgrade level
- `itemType` (string): Change to different item (same category)

**Example:**

```lua
function onItemDrop(context)
    local itemType = context:getData("itemType")
    local category = context:getData("itemCategory")
    local depth = context:getData("depth")

    -- Better items in deep floors
    if depth > 15 and category == "WEAPON" then
        local upgrade = context:getData("upgradeLevel") or 0
        context:setModification("upgradeLevel", upgrade + 1)
        spd.logMessage("Deep floor bonus: +1 weapon upgrade")
    end

    -- Double potion drops
    if category == "POTION" then
        local qty = context:getData("quantity") or 1
        context:setModification("quantity", qty * 2)
        spd.playSound("ITEM")
    end
end

spd.registerHook("ITEM_DROP", "onItemDrop")
```

---

### ITEM_IDENTIFY

**Description:** Fires when an item is identified.

**When it fires:**
- Scroll of Identify used
- Item auto-identified (by upgrade, etc.)
- Before item properties revealed

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemType` | string | Item class |
| `itemName` | string | Item name |
| `cursed` | boolean | true if cursed |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onItemIdentify(context)
    local name = context:getData("itemName")
    local cursed = context:getData("cursed")

    if cursed then
        spd.logWarning("Identified cursed item: " .. name)
    else
        spd.logMessage("Identified: " .. name)
    end

    -- Track identifications
    local identified = spd.getModDataValue("itemsIdentified") or 0
    spd.setModData("itemsIdentified", identified + 1)
end

spd.registerHook("ITEM_IDENTIFY", "onItemIdentify")
```

---

### ITEM_UPGRADE

**Description:** Fires when an item is upgraded.

**When it fires:**
- Scroll of Upgrade used
- Blacksmith upgrade
- Before upgrade applied

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemName` | string | Item name |
| `oldLevel` | number | Current upgrade level |
| `newLevel` | number | New upgrade level |

**Can cancel:** No (upgrade already consumed)

**Can modify:**
- `newLevel` (number): Modify final upgrade level

**Example:**

```lua
function onItemUpgrade(context)
    local name = context:getData("itemName")
    local oldLevel = context:getData("oldLevel")
    local newLevel = context:getData("newLevel")

    spd.logMessage(name .. " upgraded: +" .. oldLevel .. " -> +" .. newLevel)

    -- Bonus: every 3rd upgrade gets +1 extra
    local upgrades = spd.getModDataValue("upgradeCount") or 0

    if (upgrades + 1) % 3 == 0 then
        context:setModification("newLevel", newLevel + 1)
        spd.logMessage("Bonus upgrade: +" .. (newLevel + 1) .. "!")
        spd.playSound("BADGE")
    end

    spd.setModData("upgradeCount", upgrades + 1)
end

spd.registerHook("ITEM_UPGRADE", "onItemUpgrade")
```

---

### ITEM_DEGRADE

**Description:** Fires when an item degrades (loses upgrade levels).

**When it fires:**
- Scroll of Degradation cursed effect
- Certain enemy attacks
- Before degradation applied

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `itemName` | string | Item name |
| `oldLevel` | number | Current level |
| `newLevel` | number | Level after degradation |

**Can cancel:** Yes (prevents degradation)

**Can modify:**
- `newLevel` (number): Modify degradation amount

**Example:**

```lua
function onItemDegrade(context)
    local name = context:getData("itemName")
    local oldLevel = context:getData("oldLevel")
    local newLevel = context:getData("newLevel")

    spd.logWarning(name .. " degraded: +" .. oldLevel .. " -> +" .. newLevel)

    -- One-time protection from degradation
    local hasProtection = spd.getModDataValue("degradeProtection")

    if hasProtection then
        context:cancel()
        spd.logMessage("Degradation prevented by protection!")
        spd.setModData("degradeProtection", false)
    end
end

spd.registerHook("ITEM_DEGRADE", "onItemDegrade")
```

---

## Combat Hooks

### DAMAGE_CALCULATE

**Description:** Fires when damage is being calculated (hero or enemy).

**When it fires:**
- Before armor reduction
- Before random variance
- For all damage types

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `attacker` | string | Who's attacking |
| `defender` | string | Who's being attacked |
| `damage` | number | Base damage |
| `damageType` | string | Damage type |
| `isHeroAttacking` | boolean | true if hero is attacker |

**Can cancel:** No

**Can modify:**
- `damage` (number): Modify damage amount

**Example:**

```lua
function onDamageCalculate(context)
    local attacker = context:getData("attacker")
    local defender = context:getData("defender")
    local damage = context:getData("damage")
    local isHero = context:getData("isHeroAttacking")

    -- Check if already modified
    if context:hasModification("damage") then
        damage = context:getModification("damage")
    end

    if isHero then
        -- Hero damage bonus based on depth
        local depth = spd.getCurrentDepth()
        local bonus = 1 + (depth * 0.03)  -- 3% per depth
        context:setModification("damage", damage * bonus)
    else
        -- Reduce enemy damage
        context:setModification("damage", damage * 0.9)
    end
end

spd.registerHook("DAMAGE_CALCULATE", "onDamageCalculate")
```

---

### ACCURACY_CALCULATE

**Description:** Fires when hit chance is calculated.

**When it fires:**
- Before attack roll
- For hero and enemy attacks
- Before luck modifiers

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `attacker` | string | Attacker name |
| `defender` | string | Defender name |
| `baseAccuracy` | number | Base hit chance |
| `isHeroAttacking` | boolean | true if hero attacking |

**Can cancel:** No

**Can modify:**
- `baseAccuracy` (number): Modify hit chance

**Example:**

```lua
function onAccuracyCalculate(context)
    local accuracy = context:getData("baseAccuracy")
    local isHero = context:getData("isHeroAttacking")

    if isHero then
        -- Hero accuracy bonus
        context:setModification("baseAccuracy", accuracy * 1.2)
    end
end

spd.registerHook("ACCURACY_CALCULATE", "onAccuracyCalculate")
```

---

### EVASION_CALCULATE

**Description:** Fires when evasion chance is calculated.

**When it fires:**
- During attack resolution
- Before hit/miss determined
- For hero and enemies

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `attacker` | string | Attacker name |
| `defender` | string | Defender name |
| `baseEvasion` | number | Base evasion |
| `isHeroDefending` | boolean | true if hero is defender |

**Can cancel:** No

**Can modify:**
- `baseEvasion` (number): Modify evasion

**Example:**

```lua
function onEvasionCalculate(context)
    local evasion = context:getData("baseEvasion")
    local isHero = context:getData("isHeroDefending")

    if isHero then
        local depth = spd.getCurrentDepth()

        -- Bonus evasion in early game
        if depth < 5 then
            context:setModification("baseEvasion", evasion * 1.5)
        end
    end
end

spd.registerHook("EVASION_CALCULATE", "onEvasionCalculate")
```

---

## UI Hooks

### UI_OPEN_WINDOW

**Description:** Fires before a game window opens.

**When it fires:**
- Before any dialog/window displays
- Inventory, settings, info windows
- Before window is rendered

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `windowType` | string | Window class name |
| `windowName` | string | Display name/title |

**Can cancel:** Yes (prevents window opening)

**Can modify:** No

**Example:**

```lua
function onUIOpenWindow(context)
    local windowType = context:getData("windowType")

    -- Log all window opens
    spd.logMessage("Opening window: " .. windowType)

    -- Disable certain windows in specific modes
    local hardcoreMode = spd.getModDataValue("hardcoreMode")
    if hardcoreMode and windowType == "WndSettings" then
        context:cancel()
        spd.logWarning("Settings disabled in hardcore mode")
    end
end

spd.registerHook("UI_OPEN_WINDOW", "onUIOpenWindow")
```

---

### UI_CLOSE_WINDOW

**Description:** Fires before a window closes.

**When it fires:**
- User closes window
- Window dismissed automatically
- Before window is destroyed

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `windowType` | string | Window class |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onUICloseWindow(context)
    local windowType = context:getData("windowType")
    spd.logMessage("Closed window: " .. windowType)
end

spd.registerHook("UI_CLOSE_WINDOW", "onUICloseWindow")
```

---

## Custom Run Hooks

### CUSTOM_RUN_START

**Description:** Fires when a custom run begins.

**When it fires:**
- Custom run started from menu
- After modifiers selected
- Before first level generation

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `modifierCount` | number | Number of modifiers active |
| `difficulty` | string | Difficulty rating |

**Can cancel:** No

**Can modify:** No

**Example:**

```lua
function onCustomRunStart(context)
    local modCount = context:getData("modifierCount")
    local difficulty = context:getData("difficulty")

    spd.logMessage("Starting custom run with " .. modCount .. " modifiers")
    spd.logMessage("Difficulty: " .. difficulty)

    -- Track custom runs
    local customRuns = spd.getModDataValue("customRuns") or 0
    spd.setModData("customRuns", customRuns + 1)
end

spd.registerHook("CUSTOM_RUN_START", "onCustomRunStart")
```

---

### CUSTOM_RUN_END

**Description:** Fires when a custom run ends (win or death).

**When it fires:**
- After game ends
- Before score calculated
- Before results screen

**Context Data:**

| Key | Type | Description |
|-----|------|-------------|
| `won` | boolean | true if player won |
| `depth` | number | Final depth reached |
| `score` | number | Final score |

**Can cancel:** No

**Can modify:**
- `score` (number): Modify final score

**Example:**

```lua
function onCustomRunEnd(context)
    local won = context:getData("won")
    local depth = context:getData("depth")
    local score = context:getData("score")

    if won then
        spd.logMessage("Custom run victory! Score: " .. score)

        -- Bonus score for low-depth win (speedrun)
        local playTime = context:getData("playTime")
        if playTime < 30 then
            local bonusScore = score * 1.5
            context:setModification("score", bonusScore)
            spd.logMessage("Speed bonus: score increased to " .. bonusScore)
        end
    else
        spd.logMessage("Custom run ended at depth " .. depth)
    end
end

spd.registerHook("CUSTOM_RUN_END", "onCustomRunEnd")
```

---

## Quick Reference Table

| Hook | Cancellable | Can Modify | Frequency | Performance Impact |
|------|-------------|------------|-----------|-------------------|
| GAME_START | No | No | Once per run | None |
| GAME_LOAD | No | No | Once per load | None |
| GAME_SAVE | No | No | Per save | None |
| DEPTH_CHANGE | No | No | ~25 times per run | None |
| BOSS_DEFEATED | No | goldDrop | 5 times per run | None |
| GAME_WIN | No | No | Once per run | None |
| LEVEL_GENERATE | No | counts | ~25 times per run | Low |
| LEVEL_GENERATE_POST | No | No | ~25 times per run | None |
| LEVEL_ENTER | No | No | ~25 times per run | None |
| LEVEL_EXIT | No | No | ~25 times per run | None |
| HERO_LEVEL_UP | Yes | healthBonus | ~30 times per run | None |
| HERO_LEVEL_UP_POST | No | No | ~30 times per run | None |
| HERO_TAKE_DAMAGE | Yes | damage | Frequent | Low |
| HERO_TAKE_DAMAGE_POST | No | No | Frequent | Low |
| HERO_DEATH | Yes | reviveHealth | Once per run | None |
| HERO_ATTACK | Yes | damage, accuracy | Very frequent | Medium |
| HERO_ATTACK_POST | No | No | Very frequent | Low |
| HERO_USE_ITEM | Yes | effectMultiplier | Frequent | Low |
| HERO_EQUIP_ITEM | Yes | No | Occasional | None |
| HERO_SPEND_TURN | No | No | Every turn | High |
| MOB_SPAWN | Yes | stats | Frequent | Medium |
| MOB_TAKE_DAMAGE | Yes | damage | Very frequent | Medium |
| MOB_DEATH | No | xp, gold | Frequent | Low |
| MOB_ATTACK | Yes | damage, accuracy | Very frequent | Medium |
| MOB_AI_STEP | No | state | Extremely frequent | Very High |
| ITEM_DROP | Yes | quantity, upgrade | Frequent | Low |
| ITEM_IDENTIFY | No | No | Occasional | None |
| ITEM_UPGRADE | No | newLevel | Occasional | None |
| ITEM_DEGRADE | Yes | newLevel | Rare | None |
| DAMAGE_CALCULATE | No | damage | Extremely frequent | High |
| ACCURACY_CALCULATE | No | baseAccuracy | Very frequent | Medium |
| EVASION_CALCULATE | No | baseEvasion | Very frequent | Medium |
| UI_OPEN_WINDOW | Yes | No | Frequent | Low |
| UI_CLOSE_WINDOW | No | No | Frequent | Low |
| CUSTOM_RUN_START | No | No | Once per custom run | None |
| CUSTOM_RUN_END | No | score | Once per custom run | None |

**Performance Impact Guide:**
- **None**: No noticeable impact
- **Low**: Minimal impact, safe for complex logic
- **Medium**: Noticeable if logic is complex, keep simple
- **High**: Significant impact, minimize operations
- **Very High**: Extreme impact, only use if absolutely necessary

---

## Best Practices Summary

1. **Use appropriate priorities**: High priority (80-90) for critical modifications, default (50) for most uses
2. **Check for existing modifications**: Use `hasModification()` before setting
3. **Handle nil values**: Always check if context data exists
4. **Minimize high-frequency hook logic**: Keep `HERO_SPEND_TURN`, `MOB_AI_STEP`, `DAMAGE_CALCULATE` as simple as possible
5. **Use cancellation sparingly**: Only cancel events when absolutely necessary
6. **Log important events**: Help with debugging and player feedback
7. **Document your hooks**: Comment what each hook does and why

For implementation examples, see [Mod Developer Guide](MOD_DEVELOPER_GUIDE.md).

For API details, see [API Reference](API_REFERENCE.md).
