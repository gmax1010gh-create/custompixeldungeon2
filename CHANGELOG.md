# Changelog

All notable changes to Custom Pixel Dungeon 2 will be documented in this file.

## [3.0.1] - 2026-12-27

### Fixed

- **Mod Menu Back Button & Invisible Header Icons**:
  - Fixed `ModAssetManager.reloadAssetOverrides()` unconditionally calling `TextureCache.clear()` and `BitmapCache.clear()` when enabling/disabling Lua-only mods (like Endless Mode), which deleted live `ModificationsScene` `titleIcon` and top-right `ExitButton` textures.
  - Replaced global cache clearing with diff-aware selective per-path invalidation (`TextureCache.remove()` / `BitmapCache.remove()`) keyed by file content CRC32 signatures and `moddedMode` state so unchanged mods/re-extractions trigger zero cache clears.
  - Aligned the top-right `ExitButton` with the title row and added a pinned **`Back to Custom Mode`** footer button outside the scroll pane in `ModificationsScene`.
  - Moved `SPDSettings.moddedMode(true)` before `reloadAssetOverrides()` in `ModificationsScene.launchModdedGame()`.
- **Glitched Title Screen Background After Mod Runs**:
  - Fixed `TitleBackground` reusing deleted OpenGL texture IDs reassigned to UI/tile atlases after `ModAssetManager` cleared `TextureCache` without resetting `TitleBackground`.
  - Reset `Texture.id = -1` inside `Texture.delete()` (with double-delete guard), triggered `TitleBackground.reset()` on `splashes/title/*` overrides, and added `TitleBackground.hasAnyStaleLayers()` self-healing check in `setupObjects()`.

### Tests

- Added `ModEngineRuntimeTests.testSelectiveAssetCacheInvalidation()` verifying zero cache clears for Lua-only mods, per-path sprite invalidation, redundant reload no-ops, `splashes/title/*` resets, and audio-only invalidation (147/147 passing).

## [3.0.0] - 2026-12-27

### Added

- **Seed Finder & Seed Tracker (Customizations & Randomizer)**:
  - Added deterministic background seed scanning with safe local RNG instances so live `Dungeon` state is never mutated.
  - Added persistent local JSON seed tracking (favorites, notes, run stats/history) with responsive 135px portrait and desktop modals accessible from the **Customizations** menu (`CustomizationScene`) and **Randomizer → Seed** menu (`RandomizerScene`).
  - Displays active Custom tweaks or Randomizer settings inside `WndSeedFinder`, adds a 1-tap **Track** banner for the active seed in `WndSeedTracker`, displays the active Custom seed in `CustomizationScene`, and allows seeded Custom Mode runs in `HeroSelectScene` without requiring the Victory badge.
- **Endless Mode Mod (Free Mod Market)**:
  - Added downloadable **Endless Mode** (`endlessmode` v1.0.0) as the featured free mod in the Mod Market (`mods_registry.json`, `mods/EndlessMode-1.0.0.zip`, `mods_source/endlessmode/`), with a bundled offline fallback so players can install it without internet access.
  - Removes floor themes, removes boss floors, continues past depth 26 indefinitely, removes the hero level cap past 30, generates bounded endless scaling floor sizes, and scales enemies continuously with both depth and hero level — strictly isolated when enabled via the Lua API.
- **Windows MSI CI Workflow**:
  - Added `.github/workflows/build-windows-msi.yml` to build and upload Windows MSI installers via `jpackage` and WiX Toolset v3 on GitHub Actions.

### Changed

- **Cleaner Custom Mode Hub (`CustomizerScene`)**: Removed **Seed Finder**, **Seed Tracker**, and **Enter Custom Dungeon** from the main Custom Mode title screen (keeping **Enter Modded Dungeon** only when mods are active). Launch Custom runs and open Seed Finder/Tracker directly from the **Customizations** menu.
- **Randomizer Per-Floor Toggles**: Converted Randomizer hunger rate and level size sliders into seeded per-floor toggles across `CustomRunConfig`, `CustomRunScoring`, `MechanicalRandomizer`, `RandomizationCoordinator`, `Hunger`, `RegularLevel`, `RandomizerScene`, and `WndActiveRandomizations`.
- **Downscaled Custom Splash PNGs**: Optimized `core/src/main/assets/splashes/custom splashes/{sewers,prison,caves,city,halls}.png` from 33.9 MB total (~6.5–6.9 MB each, 2752×1536) down to 2.9 MB total (~552–620 KB each), significantly reducing APK size and mobile VRAM usage.

### Fixed

- **Custom Run Launch & Load Crash**: Fixed a fatal `StackOverflowError` on Custom run launch/load caused by recursive `SPDSettings.*Mode()` ↔ `Customizations.override*()` lookups when `activeSnapshot != null`; added `try/catch` fallback loading for custom splash images in `InterlevelScene`, accurate `"custom"` mode tagging in `AchievementUnlock`, and null-safe bundling/banner guards (`CustomRunCrashRegressionTests`).
- **Randomizer Portrait & Compact UI**: Fixed overlapping category cards in `RandomizerScene` (`CardBuilder` relative coordinates), tightened `SCROLL_GUTTER` and portrait header/pill/CTA spacing, fixed `CheckBox` gold tint and slider header collisions, and tightened compact portrait layouts in `WndActiveRandomizations` and `WndRandomizerPresets`.
- **Adventurer's Guidebook & Original-Game Gating**: Added `Dungeon.isOriginalGame()` and gated `Guidebook`/`ADVENTURERS_GUIDE` spawns, pickups, heap restore, `Document` tracking, catalog badges, tutorial flashes, `WndJournal`/`JournalScene` Guide tabs, intro hunger freeze, and menu locks strictly to Original game runs while keeping `ALCHEMY_GUIDE` and region lore pages accessible (`GuidebookGatingTests`).
- **Mobile In-Game Modal Sizing**: Updated `WndCustomizationBase`, `WndSupport`, and `WndUpdate` to size relative to `PixelScene.uiCamera` instead of zoomed `Camera.main`.
- **UI Rebuild Listener/Slider Leaks**: Added `Group.destroyAll()` and updated `OptionSlider`, `WndCustomizationBase`, `AchievementsScene`, `ModificationsScene`, and `RandomizerScene` to destroy old container children on rebuild, preventing leaked slider NPEs.

## [2.3.0] - 2026-12-23

### In-Game Changelog & Update Delivery

- Added [`WndChangelog`](core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/windows/WndChangelog.java) (4-tab responsive viewer covering v2.3.0 highlights, Custom/Randomizer, Mods/Achievements, and Fixes), accessible from `CustomizerScene` ("Changelog") and by tapping the version label on `TitleScene`, with a once-per-version "What's New" prompt on first visit after updating.
- Fixed `TitleScene.UpdateIndicator.onClick()` so tapping the green update button opens `WndUpdate`, added a once-per-version auto-popup when a newer release is available, upgraded `WndUpdate` with scrollable release notes, and bumped `version.json` to `versionCode: 937` / `versionName: "2.3.0"` pointing to GitHub Releases so all existing installs receive the update notification.

### Achievements & Customizer Background Overhaul

- **Unified Achievement Engine (56 Achievements / 2,210 Points)**:
  - Unified persistent storage into `achievements.dat` with automatic one-time union migration from legacy `custom_achievements.dat` and `randomizer_achievements.dat`, tracking timestamps, mode tags, and lifetime counters across Custom, Randomizer, and Modded runs.
  - Fixed modifier counting (`MODIFIER_NOVICE`/`ADEPT`/`MASTER` now combine `activeCustomizerCount`, `randomization.getActiveCount()`, and non-default `CustomRunConfig` multipliers), aligned chaos tier thresholds (`1/20/40/90%`) with `getChaosTierName()`, guarded challenge flags against false positives on fresh runs, fixed `EXECUTIONER`/`SPEED_RUNNER`/`MISER`/`UNDYING`/`ASCENSION`, added 2-pass `COMPLETIONIST` auto-unlock, and rescaled reward tiers so `"Legendary"` is reachable at 1,800+ points.
  - Added 7 SPD v4.0.4 and mode achievements: `CLERIC_VICTORY`, `VAULT_RAIDER`, `DAILY_CHAOS_WIN`, `CHALLENGE_CONQUEROR`, `TRAP_MASTER`, `BLACK_MARKET_BARGAIN`, and `CHAMPION_SLAYER`; added `Achievement.Progress`, secret achievement masking/hints, live evaluation, and thread-safe notification queueing.
  - Repurposed `MOD_PUBLISHER` for mod package export/sharing, made `CustomRunRewards.awardAchievementPoints()` idempotent, and removed duplicate unlockable reward logic.
- **Gameplay & Statistics Wiring**:
  - Completed `CustomRunStatistics` bundle round-tripping for all previously unbundled fields and metadata, fixed `getCurrentFloorStats()` depth keying, and implemented accurate `onDamageTaken`/`onDamageDealt`, `onMobKilled`, `onBossFightStarted`/`onBossDefeated`, `onConsumableUsed`, `onUpgradeUsed`, `onChestOpened`, `onSecretFound`, `onFloorFullyExplored`, `onGoldSpent`/`onShopItemBought`, `onAnkhUsed`, `onHeroHpChanged`, and `onVaultEntered` hooks across `Dungeon`, `Hero`, `Mob`, items, `Level`, `InterlevelScene`, `AmuletScene`, `SurpriseEvents`, `WndTradeItem`, `WndResurrect`, `ModRegistry`, and `GameScene`.
  - Isolated achievement tracking strictly to Custom (`101–105`), Randomizer (`201–205`), and Modded (`301–305`) runs via `Dungeon.isAchievementTrackedRun()` without touching vanilla saves.
- **Achievements UI & Dynamic Customizer Background**:
  - Rebuilt `AchievementsScene` with live `CustomTitleBackground`, pinned summary card, `All / Unlocked / Locked` + category filter pills, responsive 1-col/2-col dynamic cards, secret masking, inline progress bars, and caller-aware back routing (`returnScene`); overhauled `WndAchievements` and `WndCustomRunResults` (replacing hardcoded fake checks with real `newlyUnlockedAchievementIds`); added `WndAchievementDetail`, `AchievementBanner` slide-down toasts (`PixelScene.showAchievement`), `RandomizerScene` and `WndGame` entry points; and fixed `BadgeBanner` custom atlas lookup.
  - Added `CustomTitleBackground` wrapping `TitleBackground` (fixing the line 109 `smallFars = null` orientation-flip typo) with non-destructive atmospheric washes, contrast vignettes, additive ember sparks, and reduced-motion support; upgraded `CustomizerScene` with a dynamic carved-stone/rune/torch centerpiece and live `"Achievements (X/Y)"` button while preserving mod-lock and donate links.
  - Deleted ~12.4 MB of unused legacy splash/background assets (`splashes/custom.png`, `splashes/customtitle.png`, `interfaces/customizer_bg.png`, `interfaces/achievements_bg.png`).
  - Added `AchievementSystemTests` covering catalog integrity, zero false positives, chaos/modifier thresholds, all 7 new achievements, 2-pass `COMPLETIONIST`, progress snapshots, notifications, mod hooks, reward tiers, and `CustomRunStatistics` bundling/hooks.

### Randomization Menu Audit & Overhaul

- **Backend & Engine**:
  - Unified randomization lifecycle into seed-deterministic `RandomizationCoordinator` with full save/reload bundle persistence and safe cleanup on mode switch (`CustomRunConfig.isRandomizerRun`, `toJson`/`fromJson`, `RND1:` share codes, 8 curated presets).
  - Replaced abstract `Shaman`/`Elemental` mob pool entries with concrete SPD v4.0.4 subclasses, added variant/champion pools and `RipperDemon`/`Necromancer`/`DM100`/`Slime`/`Snake` coverage, excluded `Mimic`/non-aquatic `Piranha`, and fixed `PrisonBossLevel` `ClassCastException` on save/load.
  - Implemented real tier-preserving talent tree shuffling, safe starting-gear randomization with `Preserve Class Identity`, cohesive biome/water/painter/looping-music `ThemeBundle` shuffling (covering Vault & Mining levels), trap randomization, randomized shop inventories and pricing (`0.6x–1.6x`, min 10g), true room-count level scaling (`0.6x–2.0x`), turn-based `SurpriseEvents`, and direct scoring multiplier (fixing 7th-root dilution) with `CHAOS_CURIOUS` and hunger (`1.0f` default) fixes.
  - Protected `PotionOfStrength`/`ScrollOfUpgrade` from consumable shuffling and `MagesStaff`/`Pickaxe` from weapon shuffling; removed unseeded `Collections.shuffle` and global RNG stack leaks.
- **UI & UX Overhaul**:
  - Rebuilt `RandomizerScene` to match `CustomizationScene`/`ModificationsScene` with a pinned Chaos Summary Card, quick action bar (`Presets`/`Seed`/`Reset`), secondary pills (`Board`/`Rewards`/`Ranks`), `ScrollPane` right gutter (zero overlap on 135px portrait), 4 responsive category cards (1-col portrait / 2-col desktop), dependent control dimming, instant `SPDSettings.randomizerDraft()` persistence, and sticky launch CTA.
  - Added `WndRandomizerPresets` (8 curated presets + `RND1:` share code copy/import) and `WndActiveRandomizations` (in-run viewer with seed copy and modifier list); deleted dead legacy `WndRandomizations` and `WndCustomRunConfig`.
  - Rebuilt `WndCustomRunResults` (display-only, wired on victory in `AmuletScene` and death in `WndGame`), `WndLeaderboard` (working config filter, responsive rows), and `WndRewards` (dynamic card heights, centered points); polished and mounted `CustomRunScoreIndicator` in `StatusPane` during Randomizer runs only.
  - Updated `StartScene`, `WndGameInProgress`, `HeroSelectScene`, `RankingsScene`, and `CustomizerScene` with Randomizer badges/tints, smart erase redirects, unlocked seed/daily/challenge options, mode-aware rankings back routing, and standalone mode clarity when mods are active.
  - Re-encoded `randomizer_bg.png` from a 1.1 MB disguised JPEG into a real 512×512 PNG (487 KB).
- **Save & Profile Isolation**:
  - Isolated Randomizer saves (`201–205`), `Badges`, `Journal`, `Rankings`, `CustomRunRewards`, `CustomRunLeaderboard`, and `AchievementUnlock` into dedicated `randomizer_*` files with `loadedFile` reload tracking and strict `!randomizerMode()` guards across `SPDSettings`, `Customizations`, and `ThemeManager`.
  - Added `RandomizerSystemTests` (17 unit tests; 104/104 total `:core:test` passing) covering config round-trips, presets, concrete mob/trap pools, seed determinism, scoring, and save-slot isolation.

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
- **Complete Free Mod System Overhaul (Engine, Creator, Conflict Tracker, Save Isolation & Free Community Hub)**
  - **Real Lua Runtime & Expanded `LuaGameAPI`**: Fixed `LuaSandbox` (`BaseLib`/`PackageLib`/`LoadState`/`LuaC` compiler installation, unblocked `pairs`/`next`, instruction-count timeout abort, `validateSyntax()`), wired `ModInitializer.initializeModSystem()` on app startup with platform-safe `ModStorageManager` (`Gdx.files.local("mods")` with `installed/`, `cache/`, `exports/`, `downloads/` and zip-slip protection), upgraded `ModPackageValidator` to Gson parsing (now parsing `dependencies`, `hooks`, `assets`, `permissions`, `tags`, `category`, and allowing audio/shader assets `.ogg`/`.wav`/`.mp3`/`.frag`/`.vert`/`.ttf`/`.properties`), expanded `LuaGameAPI` v2.0.0 with `spd.*` dot & colon binding (`toLuaTable()`), hero mutators, HUD `glog*`, item/mob spawners, Bundle-backed `saveModData`/`loadModData`, and live aggregated damage/health/drop multipliers; wired `HookManager` (gated strictly on `SPDSettings.moddedMode()`) across `Char`, `Hero`, `Mob`, `GameScene`, `Item`, and `Dungeon` (incl. `ITEM_PICKUP`, `DAMAGE_CALCULATE`, `ACCURACY_CALCULATE`, `EVASION_CALCULATE`, `HERO_ATTACK`, `MOB_SPAWN`, `BOSS_DEFEATED`, `ITEM_DROP`, `GAME_SAVE`, `GAME_LOAD`, `GAME_WIN`)
  - **External Asset Overrides**: Added `Game.AssetFileResolver` backed by `ModAssetManager` (load-order priority, cache reload on toggle) wired into `TextureCache`, `BitmapCache`, `Music`, and `Sample` — enabling real PNG/OGG/MP3/WAV mod overrides on both Desktop and Android without leaking custom-mode assets
  - **Mod Creator, Code Editor, Asset Editor & Importer**: Rebuilt `ModificationsScene`, `WndModManager` (priority reorder `▲`/`▼`, conflict badges, runtime reload, `.zip` export, confirmed remove), `WndModDetails`, `WndModCreator` (3 tabs, 5 working Lua starter templates, real `Validate & Install Locally` + `Export Shareable .zip` + `Submit Free Mod`), `WndCodeEditor` (editable Lua, snippets, live syntax check), `WndAssetEditor` (vanilla target presets + local file attachment), and `WndFilePicker` (portrait-safe + manual path fallback for Android scoped storage) on `WndCustomizationBase` with zero `GameScene.show()` calls; removed dead `WndModifications` and `Phase5TestExample`
  - **6-Category Conflict Tracker & 1-Click Resolution**: Upgraded `ConflictResolver` and rebuilt `WndConflictResolver` to detect and deduplicate `DIRECT` conflicts, `DEPENDENCY` issues (missing/disabled/version constraints), `CIRCULAR_DEPENDENCY` cycles, `VERSION` incompatibilities, overlapping `HOOK` registrations (with same-priority flagging), and overlapping `ASSET` overrides (identifying load-order winner), with 1-click Disable/Enable/Prefer resolution actions and pre-launch gating
  - **Dedicated Modded Saves & Mutual Exclusion**: Added `SPDSettings.moddedMode()` and dedicated save slots `301–305` (`modded_game%d`) with `GamesInProgress.gameFolder()` routing strictly by slot range (`1–6` normal, `101–105` custom, `201–205` randomizer, `301–305` modded), isolated `modded_badges.dat`/`modded_rankings.dat`, per-save `active_mods` manifests with missing/disabled/version-mismatch warnings in `WndGameInProgress`, Ironman disk-delete fix, and automatic Customization Menu + custom modifier deactivation whenever mods are enabled (`CustomizerScene`, `CustomizationScene`, `WndCustomizationBase`, `Customizations`, `Level`, and HUD indicators)
  - **100% Free Community Mods (Zero Paid Mods / Billing / DRM / Firebase)**: Removed all paid-mod, billing, licensing, anti-tamper, dead Firebase, and unused server code (`PurchaseManager`, `LicenseManager`, `AppIntegrityManager`, `FirebaseModManager`, `MarketplaceServer`, `MarketplaceDatabase`, `MarketplaceStatistics`, `ModSubmissionValidator`, `Desktop*`/`Android*` security/billing handlers, `SimpleHttpClient`, `WndMarketplaceBrowser`, Firebase/Billing/Sign-In Gradle deps, unused `okhttp`/`sqlite-jdbc`/`commons-codec`, and dead ProGuard rules; retained optional developer PayPal Donate links); added R8 keep rules for `LuaGameAPI`, `HookContext`, `ModMetadata`, `MarketplaceClient`, and Gson
  - **Free Upload & Download Hub**: Rebuilt `WndModMarketplace` on `WndCustomizationBase` (`Browse`, `Direct URL`, `Share Mod`), backed by Gson `MarketplaceClient` + redirect/full-file SHA-256 `ModDownloadManager` fetching `mods_registry.json` from GitHub (configurable custom registry URL, offline cache, built-in starter catalog), direct HTTPS `.zip` install, `.zip` export + SHA-256 clipboard copy, and pre-filled GitHub Issue submissions via `.github/ISSUE_TEMPLATE/mod-submission.yml`
  - **Tests & Sample Mods**: Updated `temp_mods/{helloworld,damagemod,lootmod}` and test ZIPs to the v2 schema/`spd.*` API, null-guarded `DeviceCompat.log()` for headless JUnit, added `ModEngineRuntimeTests`, and verified **87/87 `:core:test` passing** plus clean Desktop release JAR and Android debug/release compilation & APK assembly


