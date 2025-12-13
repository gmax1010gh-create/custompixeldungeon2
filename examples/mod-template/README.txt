================================================================================
MOD TEMPLATE
Shattered Pixel Dungeon Mod Template
================================================================================

OVERVIEW
--------
This template provides a complete starting point for creating Shattered Pixel
Dungeon mods. It includes:

- metadata.json: Properly formatted mod metadata
- code.lua: Comprehensive Lua template with examples
- This README: Instructions for customization

QUICK START
-----------
1. Extract this template to a new folder
2. Customize metadata.json (change id, name, author, description)
3. Edit code.lua to implement your mod's features
4. Test by packaging as ZIP and installing
5. Distribute to community

CUSTOMIZING metadata.json
--------------------------
Required changes:

1. id: Change to unique identifier (reverse domain notation)
   Example: "com.yourname.yourmod"

2. name: Your mod's display name
   Example: "Epic Enhancement Mod"

3. author: Your name or username
   Example: "ModMaster2000"

4. version: Semantic version (start at 1.0.0)
   Format: MAJOR.MINOR.PATCH

5. description: What your mod does (max 500 characters)
   Example: "Adds progressive difficulty scaling and bonus rewards"

Optional fields:

- gameVersions: Specific game versions supported
- permissions: What your mod can modify (remove unused ones)
- dependencies: Other mods required
- conflicts: Mods incompatible with yours
- website: Your mod's homepage/repository

CUSTOMIZING code.lua
--------------------
The template includes:

1. CONFIGURATION section:
   - MOD_VERSION: Update when you release new versions
   - DEBUG_MODE: Set to false for production
   - SETTINGS: Customize for your mod's options

2. Hook functions:
   - Pre-configured with common hooks
   - Remove hooks you don't need
   - Add hooks for your specific features

3. Utility functions:
   - log(), debug(), warn() for output
   - Add your own helper functions

Steps to customize:

1. Update MOD_VERSION to match metadata.json
2. Configure SETTINGS for your mod
3. Modify hook functions for your features
4. Remove unused hooks
5. Add new hooks as needed (see Hook Reference)
6. Add custom functions for your logic
7. Test thoroughly

PACKAGING YOUR MOD
------------------
1. Ensure metadata.json and code.lua are ready
2. Select both files
3. Create ZIP archive named "yourmod.zip"
4. Verify files are at ZIP root (not in subfolder)

Correct structure:
  yourmod.zip
  ├── metadata.json
  └── code.lua

Incorrect structure:
  yourmod.zip
  └── mod-template/
      ├── metadata.json
      └── code.lua

TESTING YOUR MOD
----------------
1. Copy your ZIP to the game's mods folder:
   - Windows: %APPDATA%/.shatteredpixel/mods/
   - macOS: ~/Library/Application Support/Shattered Pixel Dungeon/mods/
   - Linux: ~/.local/share/shatteredpixel/mods/

2. Launch game and go to Mods menu
3. Enable your mod
4. Start new game to test
5. Check logs for errors (see Log Locations below)

Log locations:
- Windows: %APPDATA%/.shatteredpixel/logs/
- macOS: ~/Library/Application Support/Shattered Pixel Dungeon/logs/
- Linux: ~/.local/share/shatteredpixel/logs/

COMMON PATTERNS
---------------

1. Stat Modifiers:
   - Use DAMAGE_CALCULATE hook
   - Modify damage based on conditions

2. Item Bonuses:
   - Use ITEM_DROP hook
   - Modify quantity or upgrade level

3. Enemy Scaling:
   - Use MOB_SPAWN hook
   - Scale stats based on depth

4. Achievements:
   - Track in persistent data
   - Check milestones in hooks
   - Play sound on unlock

5. Progressive Difficulty:
   - Use LEVEL_ENTER hook
   - Scale based on depth

HOOK REFERENCE
--------------
Common hooks included in template:

Game State:
- GAME_START: New game begins
- GAME_SAVE: Game is saved
- GAME_LOAD: Save is loaded
- GAME_WIN: Player wins

Hero:
- HERO_LEVEL_UP: Before level up
- HERO_TAKE_DAMAGE: Before taking damage
- HERO_ATTACK: Before attacking

Enemies:
- MOB_SPAWN: Enemy spawns
- MOB_DEATH: Enemy dies

Levels:
- LEVEL_ENTER: Enter level
- DEPTH_CHANGE: Depth changes
- BOSS_DEFEATED: Boss killed

Items:
- ITEM_DROP: Item generated

Combat:
- DAMAGE_CALCULATE: Damage calculated

See docs/HOOK_REFERENCE.md for complete list and details.

API METHODS
-----------
Access all game data through the 'spd' object:

Hero Info:
- spd.getHeroLevel()
- spd.getHeroHealth()
- spd.getHeroMaxHealth()
- spd.getHeroStrength()
- spd.getHeroGold()

Dungeon Info:
- spd.getCurrentDepth()
- spd.getCurrentLevelType()
- spd.isBossLevel()

Inventory:
- spd.getItemCount("ItemName")
- spd.getEquippedWeapon()
- spd.getEquippedArmor()

Actions:
- spd.playSound("SOUND_ID")
- spd.logMessage("message")
- spd.modifyPlayerDamage(1.5)

Persistence:
- spd.setModData("key", value)
- spd.getModDataValue("key")

See docs/API_REFERENCE.md for complete API documentation.

TROUBLESHOOTING
---------------

Mod doesn't appear in game:
- Check ZIP structure (files at root, not in subfolder)
- Validate metadata.json (use JSONLint.com)
- Check for required fields (id, name, version)

Hooks not firing:
- Verify hook registration in onLoad()
- Check hook name spelling
- Ensure function name matches registration
- Check logs for errors

Game crashes:
- Remove infinite loops
- Add error handling with pcall
- Check logs for error messages
- Simplify code to isolate problem

Performance issues:
- Avoid expensive operations in frequent hooks
- Cache computed values
- Use early returns
- Minimize logging in production

DOCUMENTATION
-------------
Complete documentation available in:

- docs/MOD_DEVELOPER_GUIDE.md: Complete modding guide
- docs/HOOK_REFERENCE.md: All hooks with examples
- docs/API_REFERENCE.md: All API methods with examples

BEST PRACTICES
--------------
1. Start simple, add features gradually
2. Test after each change
3. Use version control (Git)
4. Comment your code
5. Handle errors gracefully
6. Check for nil values
7. Use persistent data for statistics
8. Respect player experience
9. Follow semantic versioning
10. Document your changes

DISTRIBUTION
------------
When ready to share:

1. Test thoroughly
2. Update version number
3. Write changelog
4. Create final ZIP
5. Share on:
   - Game's mod repository
   - GitHub/GitLab
   - Community forums
   - Discord servers

SUPPORT
-------
For help:
- Read documentation in docs/ folder
- Check community forums
- Ask in Discord server
- Search for similar mods
- Report bugs with logs

LICENSE
-------
Your mod should follow the same license as Shattered Pixel Dungeon (GPLv3).
Include proper attribution and credit.

CREDITS
-------
- Shattered Pixel Dungeon: Evan Debenham
- Mod system: [Contributors]
- Template: Mod system developers

================================================================================
Good luck with your mod! Happy modding!
================================================================================
