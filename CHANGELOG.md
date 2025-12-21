# Changelog

All notable changes to Custom Pixel Dungeon 2 will be documented in this file.

## [Unreleased]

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
