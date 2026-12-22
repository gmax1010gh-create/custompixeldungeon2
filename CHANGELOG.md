# Changelog

All notable changes to Custom Pixel Dungeon 2 will be documented in this file.

## [Unreleased]

### Changed

- Updated Shattered Pixel Dungeon base from v3.2.4 (`875`) to v4.0.4 (`937`)
  - Merged upstream gameplay, content (including the Vault quest, new enchantments, and the Skeleton Key artifact / Worn Key rename), UI, asset, and translation updates
  - Upgraded libGDX to `1.14.2` and bumped `appVersionCode` to `937` / `appVersionName` to `2.3.0`
  - Kept AGP `8.11.1`, Gradle `8.14.3`, Java `17`, and Firebase/mod/customizer/randomizer support
  - Raised Android `compileSdk` to `36` (required by `androidx.core:1.17.0`) while keeping `targetSdk` at `35` and `minSdk` at `23`
  - Updated Android and Desktop crash handling to match v4.0.4 (`AndroidCrashHandler` and `DesktopCrashHandler`, plus `appDevEmail`)
  - Removed deprecated `NoosaScriptNoLighting` usages in favor of `NoosaScript.get()` while preserving `Visual.isGlobalInvert()` and custom theme/fog support
  - Commented out hardcoded Windows `org.gradle.java.home` in `gradle.properties` for cross-platform and CI builds

### Added

- Separate save files for Randomizer mode
  - Randomizer runs now use dedicated save slots (201-205) distinct from normal and customizer saves
  - "Start Randomized Game" button now shows game-in-progress selection if saves exist
  - Randomizer saves stored in `randomizer_game%d` folder to prevent conflicts
- In-app update notification system
  - Game now checks for updates on launch via a hosted version.json file
  - Shows a notification on the title screen when an update is available
  - Click the notification to open the download page
- Redesigned CustomizerScene UI for better mobile portrait layout
  - Standardized "Achievements" button and improved background title visibility
  - Optimized layout for better navigation and resolved button overlaps
- Modernized Mod Marketplace functionality
  - Completely removed hardcoded sample mods
  - Ensured real connectivity to the production server
  - Improved UI feedback for "Loading" and "No results" states

### Fixed

- Snakes and other high-evasion mobs are now correctly attackable
  - Removed an unnecessary invisibility check in the attack initiation logic that was blocking standard attacks
- Fixed unattackable mobs in custom runs with low health multipliers
  - Enforced a minimum max health of 1 to prevent rounding errors
- Restored original Field of View (radius 8) by removing Halloween theme vision reductions
- Mobile settings menu now displays properly with correctly sized elements
  - Reduced oversized touch targets (44px → 24px) that were causing menu overflow
  - All sliders and checkboxes now fit within the visible window
- Fixed typo in RenderedTextBlock.maxWidth() that was causing compilation errors
- EXE and MSI installers now install a game that properly launches
  - Updated bundled Java runtime from Java 16 to Java 17 to match compilation target
- Resolved "ItemRandomizer cannot be resolved" compilation errors in `Generator.java`
- Added `getType()` method to `OptionSlider` class to resolve undefined method error in `WndCharacters.java`
- Corrected method signature applicability issues in `WndPerformance.java` by providing missing `key` arguments
- Fixed incorrect constant name `KEY_RANDOM_CONSUMABLE_EFFECTS` to `KEY_SHUFFLE_CONSUMABLE_EFFECTS` in `WndRandomizations.java`
- Resolved Gradle build completion issues and verified successful compilation
- **Comprehensive Customization Menu Overhaul (All 134 Options Wired End-to-End)**
  - **Unified Frontend (`WndCustomizationBase`)**: Rebuilt `WndCharacters`, `WndItems`, `WndMechanics`, `WndVisuals`, `WndAudio`, `WndPerformance`, `WndPresets`, and `WndCustomRunConfig` on a new shared responsive base window with fixed header/tabs/footer, safe-inset portrait (stacked) & desktop (2-column) layouts, live modified-count badges, clickable `SettingMetadata` tooltips & danger warnings, and safe `showModal()` (eliminating all broken `GameScene.show()` calls outside active runs)
  - **Shared UI & Navigation Polish**: Overhauled `OptionSlider` (vanilla-safe `SliderType.NONE` default, `ValueFormatter`/`LiveValueListener` live drag readouts, capped ticks, `CANCEL` snap-back, non-overlapping header/track), fixed `Window` modal input blocking (`ALWAYS_BLOCK`), `ScrollPane` vertical drag cancellation, `CheckBox` shrink-loop floor, and `AccessibilityConstants` touch targets; redesigned `CustomizationScene` (1x6 portrait / 2x3 desktop category cards with live badges, `Presets` & `Reset All` quick bar, `Enter Custom Dungeon` CTA) and `CustomizerScene` (stripped dead debug/legacy code, inset-safe layout, live status pill); fixed `HeroSelectScene`, `StartScene` sorting/routing, `ExitButton` randomizer routing, `RandomizerScene` (2x2 portrait presets, chaos meter 18 options, slider formatters), and added `onBackPressed()` + safe insets across `ModificationsScene`, `AchievementsScene`, and `SupportScene`
  - **Canonical Settings, Presets & Share Codes**: Unified all keys, defaults, types, and metadata in `CustomizationKeys`/`CustomizationDefaults`/`SettingMetadata`/`CustomizerSettings`; fixed `custom_text_color` `0xFFFFFFFF` snapshot default and normal-mode isolation (`SPDSettings.customMode()` gating + `ThemeManager.refresh()`); excluded global `custom_audio_*`/`custom_perf_*` prefs from per-run save snapshots; fixed `SettingsValidator` and `AtomicPresetApplier`; upgraded `DifficultyPreset` + `WndPresets` with 8 curated presets, custom saved user presets, and `CPD2:` Base64 share codes; removed dead `WndCustomization.java`
  - **Characters, Mechanics, Items, Visuals, Audio & Performance Wiring**:
    - Wired all Character, Ally, Enemy & Boss options (incl. Starting Level/STR/EXP, Vision, Gold `0–5000`, See All, No Trap Damage, Max Allies, Spawn Rate, Disable/Passive Enemies, Boss HP/DMG, Hero Defense, Enemy Evasion/Magic Damage, Champion Frequency) and Mechanics options (incl. Crit System, Surprise-based Stealth, Knockback, Hunger Rate, Food Restoration, Resurrection/Death Penalty, Auto-Pickup/Equip/Waterskin/Quickslot Refill, Visual-only Animation Speed, Turn Count/Limit, Time Trial, Pacifist, No Upgrades, No Items, One HP, Permablind, Traps Always Visible, Vault Stealth Difficulty); deleted stray `actors/temp_*.txt` files
    - Wired all 42 Item & Economy options (gear/weapon/armor/wand/ring/artifact/trinket multipliers, infinite charges/consumables/keys/ankhs/stones/stylus, auto-identify, crit chance %, never lose enchant, curse-free loot, drop rate, shop price, bonus upgrade levels, starting bonus gear/bags); updated `ItemRandomizer` to pull live v4.0.4 pools (`Crystal`/`Eldritch`/`Venomous`/`Vorpal`, `Pressurized`/`Wondrous`, `SkeletonKey` artifact, `RingOfArcana`, `CrackedSpyglass`)
    - Fixed `NoosaScript` inversion polarity & `FogOfWar` invert suppression, v4.0.4 Arabic black-fill font cache collision (`PlatformSupport`/`RenderedText`), `DefaultTheme` white-out & dark-theme chrome `hardlight()` tinting, `ThemeManager` ordering/Valentine precedence/Auto mode, removed dead `EasterTheme.java`, added live `WndColorPicker` RGB/hex modal, HUD/fog opacity, flash intensity, reduce motion, floating damage toggle, live `Music`/`Sample` volume/pitch/UI-click/jukebox/custom-pack controls, and particle density (`Emitter`)
    - Rebuilt `WndPerformance` & `InterlevelScene` with real runtime `FPS Cap`, `VSync`, `Particle Density`, `Screen Shake`, `Water Ripples`, `Clear Cache Every Floor`, `Show FPS`/`Memory`, `Performance Logging`, and `System Info & Live Benchmark`; fixed `FPSIndicator`, `TurnTimerIndicator`, `DangerLevelIndicator`, `HolidayIndicator`, `CustomRunScoreIndicator`, `WindowLifecycleTracker`, and `FloatPrecisionMonitor`
  - **SPD v4.0.4 Integration Fixes**: Restored `VaultLevel` hunger pause in `Hunger.act()`, blocked cursed `SkeletonKey` hunger drain under No Hunger, wired `INFINITE_KEYS` across `WornKey` and `SkeletonKey` artifact, respected `surprisedBy()` for v4.0.4 Vault stealth `INVESTIGATING` mobs, removed Halloween gameplay spawn/brightness hacks, and exempted quest/key/`EscapeCrystal`/`DwarfToken` items from `No Items` challenges

