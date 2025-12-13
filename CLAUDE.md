# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**Shattered Pixel Dungeon** is a cross-platform Java roguelike dungeon crawler game with:
- Turn-based tactical combat powered by an actor-based turn queue system
- Procedurally generated levels using builder/painter architecture
- Lua-based mod system with 36+ extension hooks and safe sandboxed execution
- Desktop (Java), Android, and iOS platform support via unified core module
- Deterministic gameplay with seeded randomization for reproducibility

**Current Version:** 3.2.4 (build 875) | **License:** GPLv3 | **No PR policy** - code is for reference only

**Custom Version Note:** This is a custom modification of Shattered Pixel Dungeon. See the parent directory documentation (AUDIT_SUMMARY.md, RACE_CONDITION_ANALYSIS.md, etc.) for detailed analysis of custom features and modifications.

---

## Build Commands

### Desktop (Development & Release)

```bash
# Run game in debug mode (main development workflow)
./gradlew desktop:debug

# Build release JAR with all dependencies
./gradlew desktop:release

# Create native installers (.msi, .deb, .dmg)
./gradlew desktop:jpackageImage

# Run single test class
./gradlew test --tests ModValidationTest

# Run all tests
./gradlew test
```

### Android

```bash
# Debug APK (package: com.shatteredpixel.shatteredpixeldungeon.indev)
./gradlew android:assembleDebug

# Release APK (requires signing key)
./gradlew android:assembleRelease
```

### iOS

```bash
# Build iOS app via RoboVM (requires macOS + Xcode)
./gradlew ios:build
```

### General

```bash
# Clean build artifacts
./gradlew clean

# View all available tasks
./gradlew tasks
```

---

## High-Level Architecture

### Core Design: Turn-Based Roguelike

The game uses an **actor-based turn queue system** rather than real-time, enabling:
- Deterministic/reproducible gameplay (important for roguelikes)
- Network-friendly architecture
- Well-defined turn execution order

```
User Input (CellSelector)
         ↓
    GameScene (UI)
         ↓
   Dungeon.observe() ← Central game state singleton
         ↓
   Actor.schedule() ← Turn queue management
    ├── Hero (player)
    ├── Mobs (enemies/NPCs)
    └── Processes (effects, environment)
         ↓
   Combat/Mechanics/Effects
         ↓
   Rendering (Noosa/LibGDX)
```

### Key Architectural Components

#### 1. **Game State Singleton: `Dungeon.java`** (1348 lines)
- Central authority for all game state
- Manages current level, hero, dungeon depth, item generation
- Handles save/load serialization via Bundle pattern
- Entry point for understanding game flow

#### 2. **Actor System: `Actor.java`** + `Char.java`
- Turn-based execution queue
- `Hero.java` extends Char (player character)
- Mobs extend Char (enemies/NPCs)
- All entities inherit turn timing and action framework
- Buffs (status effects) as components on actors

#### 3. **Level Generation Pipeline**
- **Level.java:** Base level class containing cells, objects, mobs, traps
- **Specific Levels:** SewerLevel, PrisonLevel, CavesLevel, CityLevel, HallsLevel, LastLevel
- **Builders:** Procedural algorithms (RoomsBuilder, LoopsBuilder, CaveBuilder, etc.)
- **Painters:** Visual theming applied after building
- **Rooms:** Room type templates (SpecialRoom, SecretRoom, StandardRoom)

#### 4. **Item System**
- **Item.java:** Base class with serialization
- **EquipableItem.java:** Armor, Weapon, Ring, Artifact hierarchy
- **Generator.java:** Procedural item generation with quality tiers
- All items use Bundle serialization for persistence

#### 5. **Scene-Based UI Architecture**
- Scene-based state management (17+ scene types)
- Main gameplay: `GameScene.java` (manages grid, toolbar, messages)
- Scenes: TitleScene, HeroSelectScene, GameScene, AlchemyScene, etc.
- Windows: Pop-up dialogs (WndInventory, WndHeroInfo, etc.)

#### 6. **Lua Mod System** (Most Complex Subsystem)
- **HookManager.java:** Event dispatcher (36 extension points)
- **LuaSandbox.java:** Safe Lua execution with restricted API
- **LuaGameAPI.java:** ~30 API methods exposed to mods
- **ModRegistry.java:** Mod loading, validation, dependency resolution
- **Hook Types:** Game state, level, hero, mob, item, combat, UI hooks
- **Phase 5:** Dynamic class generation support for advanced modders

#### 7. **Platform Abstraction**
- **PlatformSupport:** Abstract service interface
- **DesktopPlatformSupport.java:** File I/O, window management
- **AndroidPlatformSupport.java:** Android-specific APIs
- Allows sharing 100% of game logic across platforms

#### 8. **Serialization Pattern: Bundle**
- Custom key-value format for save data
- Used throughout for persistence (items, levels, actors)
- Handles version compatibility

---

## Project Structure

```
core/                           # Main game logic (1,226 Java files)
├── src/main/java/.../
│   ├── Dungeon.java           # Game state singleton - START HERE
│   ├── ShatteredPixelDungeon.java  # Game lifecycle
│   ├── actors/                # Actor system (Hero, Char, Mobs, Buffs)
│   ├── items/                 # Item system (all item types + Generator)
│   ├── levels/                # Level system (generation, features, rooms)
│   ├── scenes/                # UI scenes (GameScene is main gameplay)
│   ├── mods/                  # Lua mod system (HookManager, ModRegistry)
│   ├── ui/                    # UI components (40+ classes)
│   ├── mechanics/             # Game mechanics modules
│   ├── effects/               # Visual/particle effects
│   ├── journal/               # Lore notes system
│   ├── sprites/               # Sprite rendering
│   ├── tiles/                 # Tile rendering
│   ├── windows/               # Pop-up dialogs
│   ├── messages/              # i18n localization
│   └── utils/                 # Utilities (pathfinding, math)
└── src/main/assets/           # Game assets (723 files)
    ├── effects/, environment/, fonts/, interfaces/
    ├── messages/              # i18n translation files
    ├── sprites/, music/, sounds/

SPD-classes/                    # Graphics library (80 Java files)
├── noosa/                     # LibGDX wrapper framework
├── glwrap/, glscripts/        # OpenGL abstraction
└── input/, utils/

desktop/                        # Desktop platform module
├── src/main/java/.../DesktopLauncher.java  # MAIN ENTRY POINT
└── build.gradle               # Desktop-specific build config

android/                        # Android platform module
├── src/main/java/.../AndroidLauncher.java
└── build.gradle               # Android-specific build config

ios/                           # iOS platform module (RoboVM)
├── robovm.xml                 # iOS build config
└── build.gradle

services/                      # Service modules (updates, news)
├── updates/githubUpdates/     # Update checking
└── news/shatteredNews/        # News feed

docs/                          # Developer documentation
├── MOD_DEVELOPER_GUIDE.md     # Complete mod creation guide
├── HOOK_REFERENCE.md          # All 36 hooks documented
├── API_REFERENCE.md           # Game API for mods
├── MOD_SYSTEM_DOCUMENTATION_INDEX.md
├── getting-started-*.md       # Platform setup guides
└── recommended-changes.md     # Customization guide
```

---

## Common Development Workflows

### 1. Making Core Game Changes
Edit files in `core/src/main/java/...` and run:
```bash
./gradlew desktop:debug
```
Game recompiles and runs immediately.

### 2. Modifying Game Balance/Mechanics
- **Combat:** `items/` and `mechanics/` packages
- **Level Generation:** `levels/builders/` and `levels/painters/`
- **Item Generation:** `items/Generator.java`
- **Enemy Behavior:** `actors/mobs/` (individual mob classes)
- Recompile with `./gradlew desktop:debug`

### 3. Changing UI/Scenes
- **Main gameplay UI:** `scenes/GameScene.java`
- **Menus/dialogs:** `scenes/` and `windows/`
- **Status displays:** `ui/` components
- Test changes with `./gradlew desktop:debug`

### 4. Creating a Mod
See `docs/MOD_DEVELOPER_GUIDE.md` for complete guide. Quick start:
```
your-mod.zip
├── metadata.json        # Mod metadata (name, version, permissions)
└── code.lua            # Lua script using hook system
```
Register hooks in `code.lua`:
```lua
HookManager.addHook("HERO_TAKE_DAMAGE", 90, function(context)
  -- Modify damage before hero takes it
  context:setModification("damage", context:getData("damage") * 0.5)
end)
```

### 5. Testing Mods
- Place .zip mod file in Shattered PD mods folder
- Load via menu: Settings → Mods
- Check game log for hook execution and errors
- Mods are sandboxed; errors won't crash game

### 6. Running Tests
```bash
./gradlew test              # All tests
./gradlew test --tests ModValidationTest  # Single test
```
Test coverage: Mod system (validation, integration, compliance)

---

## Key Concepts & Patterns

### Turn-Based Actor System
Every game entity (hero, mob, trap, effect) extends `Actor` and participates in the turn queue:
```java
actor.act()  // Called each turn
actor.spend(time)  // Consumes turn time
Dungeon.observe()  // Processes next actor in queue
```
This ensures deterministic turn order and is core to gameplay.

### Hook System & Modding
Game fires 36 named hooks at specific points; mods can register handlers:
```lua
HookManager.addHook("HERO_LEVEL_UP", priority, function(context) end)
```
Hooks are cancellable, prioritized, and executed in sandbox. See `HOOK_REFERENCE.md`.

### Bundle Serialization
Custom key-value format for persistence (used instead of JSON/XML):
```java
Bundle bundle = new Bundle();
bundle.put("key", value);
bundle.getInt("key");
```
Used throughout for item, actor, level, and game saves.

### Generator Pattern
Procedural item/mob generation uses seeded randomness:
```java
Item item = Generator.randomItem();     // Based on depth + RNG
Mob mob = Generator.randomMob(depth);   // Scaled to depth
```
Seeded RNG ensures reproducible dungeon layout.

### Platform Abstraction
`PlatformSupport` interface hides platform differences:
```java
PlatformSupport support = ShatteredPixelDungeon.platformSupport;
support.openURL(url);  // Works on all platforms
```
Each platform (desktop, android, ios) implements this interface.

---

## Important Files to Know

| File | Purpose | Notes |
|------|---------|-------|
| `Dungeon.java` | Game state singleton | Start here to understand state management |
| `GameScene.java` | Main gameplay UI | Handles grid, toolbar, input |
| `Hero.java` | Player character | Extends Char, implements player mechanics |
| `Actor.java` | Turn queue base | Core of turn-based system |
| `Level.java` | Level structure | Base class for all levels |
| `Item.java` | Item base class | All items extend this |
| `Generator.java` | Procedural generation | Items, mobs, levels |
| `HookManager.java` | Mod hook dispatcher | How mods extend game |
| `LuaGameAPI.java` | Lua API exposed to mods | ~30 methods for modders |
| `ShatteredPixelDungeon.java` | Game lifecycle | Implements libGDX Game |
| `DesktopLauncher.java` | Desktop entry point | main() method for desktop |

---

## Configuration & Customization

### App Identity (build.gradle)
```gradle
appName = "Shattered Pixel Dungeon"
appPackageName = "com.shatteredpixel.shatteredpixeldungeon"
appVersionCode = 875
appVersionName = "3.2.4"
```
Change these when creating a custom version.

### Key Build Properties (gradle.properties)
```
# JVM memory and parallelization
org.gradle.jvmargs=-Xmx2048m -XX:MaxMetaspaceSize=512m
org.gradle.parallel=false
org.gradle.workers.max=1
org.gradle.daemon=false

# R8 optimization (disabled for stability)
android.enableR8.fullMode=false
android.useAndroidX=true

# Java version (currently 17, planning upgrade to 21 LTS)
# Uncomment and set to enable JDK 21:
# org.gradle.java.home=C:\\Program Files\\Eclipse Adoptium\\jdk-21.x.x.x-hotspot
```

### Platform-Specific Icons & Assets
- **Desktop:** `desktop/src/main/assets/icons/`
- **Android:** `android/src/main/res/` (multiple resolutions)
- **iOS:** `ios/assets/Assets.xcassets/`

### Branding Changes (recommended-changes.md)
- Title screen graphic: `core/src/main/assets/interfaces/banners.png`
- Credits: `AboutScene.java`, `SupporterScene.java`
- Update checker: `services/updates/githubUpdates/GitHubUpdates.java`
- News feed: `services/news/shatteredNews/ShatteredNews.java`

---

## Custom Mode Implementation (Critical for This Version)

This custom version includes significant modifications related to **custom mode isolation** and **mode-specific settings**. Key areas to understand:

### Custom Mode Isolation
- Custom mode features must be isolated from standard game code to prevent state pollution
- See parent directory documentation: `CUSTOM_MODE_ISOLATION_COMPREHENSIVE_AUDIT.md`
- Critical issue: Race conditions in settings windows (documented in `RACE_CONDITION_ANALYSIS.md`)

### Mode-Specific Settings
- **Masochist Mode:** Enhanced difficulty settings (see `MASOCHIST_MODE_REDESIGN.md`)
- **Settings Windows:** Complex synchronization required between UI and game state
- Known issue: Settings changes may not apply correctly in all contexts (see `SETTINGS_WINDOWS_TECHNICAL_AUDIT.md`)

### Recent Improvements
- Isolation flow diagrams available in parent directory documentation
- Fix implementation documented in `ISOLATION_FIX_IMPLEMENTATION.md`
- Ready-to-apply fixes in `READY_TO_APPLY_FIX.md`

**When working on settings, modes, or difficulty customization:**
1. Review relevant audit documents in parent directory
2. Test changes across all game modes and difficulty settings
3. Watch for race conditions in settings application
4. Ensure custom mode changes don't leak into standard gameplay

---

## Gradle Modules & Dependencies

```
4 Core Modules:
├── core           # Game logic (main development)
├── SPD-classes    # Graphics library (noosa/LibGDX wrapper)
├── services       # Update/news services
└── Platform modules: desktop, android, ios

Key Dependencies:
- LibGDX 1.13.6-SNAPSHOT (rendering framework)
- LuaJ 3.0.1 (Lua scripting)
- JUnit 4.13.2 + Mockito (testing)
- RoboVM 2.3.23 (iOS compilation)
- GDX Controllers 2.2.4 (input)

Java Target: Java 17 (planning Java 21 LTS)
Android: Min SDK 21, Target SDK 35 (Android 5.0-15)
```

---

## Mod System Details

### Hook Execution Model
1. Game event fires (e.g., "hero takes damage")
2. All registered hooks collected and sorted by priority
3. Each hook executes in order (high priority first)
4. Modifications applied to context
5. If hook cancels, remaining hooks skipped

### Permissions System
Mods declare permissions in metadata.json:
```json
"permissions": ["MODIFY_ITEMS", "MODIFY_MOBS", "MODIFY_LEVELS"]
```
Restricts API access based on declared permissions.

### Sandbox Security
- Lua execution limited to 100ms per hook
- No access to Java reflection or system APIs
- Only whitelisted LuaGameAPI methods available
- Mods disabled after 5 consecutive errors

### 36 Available Hooks
Organized by category:
- **Game State:** GAME_START, GAME_LOADED, GAME_OVER, HERO_DEATH
- **Level:** LEVEL_CREATE, LEVEL_POPULATE, LEVEL_SWITCH
- **Hero:** HERO_LEVEL_UP, HERO_TAKE_DAMAGE, HERO_RESTORE_HP
- **Combat:** ATTACK_CALCULATE, HERO_ATTACK, MOB_ATTACK
- **Items:** ITEM_EQUIP, ITEM_UNEQUIP, ITEM_CONSUME
- **UI:** UI_RENDER, MESSAGE_LOG_ADD
- Plus 18+ more (see HOOK_REFERENCE.md)

---

## Testing & Quality

### Unit Tests
Located in `core/src/test/java/...mods/`:
- `ModValidationTest.java` - Mod package structure validation
- `ModSystemTests.java` - Core mod system functionality
- `ModIntegrationTests.java` - Mod/game integration
- `TestModLoading.java` - Mock mod loading

### Running Tests
```bash
./gradlew test                          # All tests
./gradlew test --tests ModValidationTest  # Single test
./gradlew test --tests "*Integration*"    # Pattern match
```

### Manual Testing Workflow
1. Make changes in `core/`
2. Run `./gradlew desktop:debug`
3. Test in game
4. Check game logs for errors
5. For mods: Load via Settings → Mods

---

## Documentation

- **MOD_DEVELOPER_GUIDE.md** - Complete guide to creating mods (Lua, metadata, hooks, API)
- **HOOK_REFERENCE.md** - Complete reference for all 36 game hooks
- **API_REFERENCE.md** - LuaGameAPI method documentation
- **getting-started-*.md** - Platform-specific setup (Android, Desktop, iOS)
- **recommended-changes.md** - Branding, credits, updates, translations

---

## Development Tips

### Finding Code
- **Search by class name:** `Dungeon`, `GameScene`, `Hero`, `Level`
- **Search by concept:** "hero damage" → `Hero.java` damage methods, `HookManager` damage hooks
- **Search by UI element:** `GameLog`, `Toolbar`, `HealthBar` in `ui/` package

### Common Modifications
1. **Change enemy stats:** Edit `Mob` subclass in `actors/mobs/`
2. **Change item properties:** Edit `Item` subclass in `items/`
3. **Change dungeon depth:** Edit `Dungeon.java` constants
4. **Change UI layout:** Edit `GameScene.java` and `ui/` components
5. **Change difficulty:** Edit damage formulas in `mechanics/`

### Debugging
- Game logs available in console when running `desktop:debug`
- Mods print to game log via `HookManager.log()`
- Check `GameLog.java` for in-game message system
- Errors don't crash game (safety first)

### Performance
- Actor queue processes one actor per turn (deterministic)
- Level generation happens once per level creation
- Mods have 100ms timeout per hook execution
- Rendering handled by LibGDX (batched)

### Troubleshooting Custom Mode Issues
- **Settings not applying:** Check for race conditions in settings window initialization
- **Mode isolation failures:** Ensure custom mode state is not shared with standard game state
- **Masochist mode conflicts:** Verify difficulty settings are isolated per mode
- **Build failures:** Run `./gradlew clean` if incremental build caches are stale

---

## No PR Policy

This codebase does not accept pull requests. The code is provided for:
- Learning roguelike architecture
- Creating custom game versions
- Writing mods via Lua
- Understanding game design

See `README.md` for official distribution channels.

---

## Quick Links to Key Sections

### Core Engine
- **Entry point:** `DesktopLauncher.java` / `ShatteredPixelDungeon.java`
- **Game state:** `Dungeon.java`
- **Main gameplay:** `GameScene.java`
- **Turn system:** `Actor.java`, `Dungeon.observe()`
- **Mods:** `HookManager.java`, `LuaSandbox.java`, `LuaGameAPI.java`

### Custom Mode Components
- **Mode handling:** Search for "custom mode" and "masochist" in `core/src/main/java/`
- **Settings windows:** `windows/` directory (especially SettingsWindow and related)
- **Difficulty settings:** `mechanics/` and `items/Generator.java` for mode-aware generation

### Project Navigation
- **Tests:** `core/src/test/java/.../mods/`
- **Docs:** `docs/` folder
- **Custom version analysis:** Parent directory `*.md` files

---

## Reference: Custom Version Audit Documents

The parent directory contains detailed analysis of this custom version:
- **AUDIT_SUMMARY.md** - Executive summary of modifications
- **CUSTOM_MODE_ISOLATION_COMPREHENSIVE_AUDIT.md** - Deep dive into mode isolation architecture
- **RACE_CONDITION_ANALYSIS.md** - Known race conditions and their fixes
- **SETTINGS_WINDOWS_TECHNICAL_AUDIT.md** - UI/state synchronization issues
- **MASOCHIST_MODE_REDESIGN.md** - Difficulty enhancement system design
- **ISOLATION_FIX_IMPLEMENTATION.md** - Remediation strategies
- **READY_TO_APPLY_FIX.md** - Concrete fix implementations

**When starting work:** Review the AUDIT_SUMMARY.md to understand what's been analyzed and what remains to be addressed.

---

*Last Updated: November 2025 | Compatible with: Shattered Pixel Dungeon v3.2.4 (Custom Version)*
