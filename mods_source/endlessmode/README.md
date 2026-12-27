# Endless Mode (v1.0.0)

100% free and open-source gameplay mod for **Custom Pixel Dungeon 2 (v3.0.0+)**.

## Features
- **Endless Descent**: Descend past floor 25/26 indefinitely (no Yog-Dzewa / Amulet hard ending).
- **No Floor Theme**: Unified neutral endless dungeon atmosphere across every floor.
- **No Hero Level Cap**: Level past 30 endlessly with scaling XP curves and stats.
- **No Boss Floors**: Boss arenas and boss fights are disabled on every floor.
- **Endless Scaling**: Floor size and room counts grow progressively (safely bounded for mobile memory), and enemies scale continuously with both **floor depth** and **hero level**.
- **Strictly Mod-Isolated**: Normal, Custom, Randomizer, and non-Endless Modded runs stay 100% untouched.

## Required Permissions
- `MODIFY_HERO` — Uncaps hero level progression past level 30.
- `MODIFY_ENEMIES` — Scales enemy stats by depth & hero level and disables bosses.
- `MODIFY_LEVELS` — Removes floor theming and scales dungeon floor layouts.

## How to Play
1. Open **Modifications -> Free Community Mods** and install **Endless Mode** (free online or offline via the bundled package).
2. Enable **Endless Mode** in **Manage Mods**.
3. Start a **Modded Mode** run (save slots 301-305).

## Package Layout
This archive follows CustomPD2's `ModPackageValidator` and `Mod` loader specification:
- `metadata.json` — Mod manifest, version constraints, permissions, and hook bindings.
- `code.lua` — Sandboxed Lua script enabling Endless Mode via `spd.setEndlessMode(...)`.
- `readme.txt` — This documentation.

## License
Free for everyone — no paid tiers, DRM, or licensing restrictions. Licensed under GPLv3 with Custom Pixel Dungeon 2.
