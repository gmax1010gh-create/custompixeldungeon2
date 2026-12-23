package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.watabou.utils.Bundle;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Represents a single mod that can be installed, enabled/disabled, and executed.
 * Mods are stored as .zip / .c2mod archives containing:
 * - metadata.json (required)
 * - code.lua (optional Lua script)
 * - assets/ (optional replacement sprites, tiles, music, SFX, data)
 */
public class Mod {
    // Mod identification
    public String id;
    public String name;
    public String author;
    public String version;
    public String description;

    // Mod state
    public boolean enabled;
    public long installDate;
    public String installPath;

    // Dependencies and conflicts
    public List<ModDependency> dependencies;
    public List<String> conflicts;
    public List<String> incompatibleVersions;

    // Mod capabilities
    public List<ModHook> hooks;
    public List<AssetReplacement> assets;
    public String codeTemplate;

    // Permissions
    public Set<ModPermission> permissions;

    // Metadata
    public ModMetadata metadata;

    public Mod() {
        this.id = "";
        this.name = "";
        this.author = "";
        this.version = "1.0.0";
        this.description = "";
        this.enabled = false;
        this.installDate = 0;
        this.installPath = "";
        this.dependencies = new ArrayList<>();
        this.conflicts = new ArrayList<>();
        this.incompatibleVersions = new ArrayList<>();
        this.hooks = new ArrayList<>();
        this.assets = new ArrayList<>();
        this.codeTemplate = "";
        this.permissions = new HashSet<>();
        this.metadata = new ModMetadata();
    }

    /**
     * Load a mod from a .zip or .c2mod file.
     */
    public static Mod loadFromFile(String zipPath) throws IOException, ModValidationException {
        Mod mod = new Mod();
        mod.installPath = zipPath;
        mod.installDate = System.currentTimeMillis();

        try {
            ModPackageValidator validator = new ModPackageValidator();
            mod.metadata = validator.validateAndLoadMetadata(zipPath);

            mod.id = mod.metadata.id;
            mod.name = mod.metadata.name;
            mod.author = mod.metadata.author;
            mod.version = mod.metadata.version;
            mod.description = mod.metadata.description;
            mod.dependencies = mod.metadata.dependencies != null ? new ArrayList<>(mod.metadata.dependencies) : new ArrayList<>();
            mod.conflicts = mod.metadata.conflicts != null ? new ArrayList<>(mod.metadata.conflicts) : new ArrayList<>();
            mod.incompatibleVersions = mod.metadata.incompatibleVersions != null ? new ArrayList<>(mod.metadata.incompatibleVersions) : new ArrayList<>();
            mod.permissions = mod.metadata.permissions != null ? new HashSet<>(mod.metadata.permissions) : new HashSet<>();
            mod.hooks = mod.metadata.hooks != null ? new ArrayList<>(mod.metadata.hooks) : new ArrayList<>();
            mod.assets = mod.metadata.assets != null ? new ArrayList<>(mod.metadata.assets) : new ArrayList<>();

            mod.codeTemplate = loadCodeTemplate(zipPath);
            return mod;
        } catch (IOException e) {
            throw new ModValidationException("Failed to load mod from " + zipPath + ": " + e.getMessage(), e);
        }
    }

    private static String loadCodeTemplate(String zipPath) {
        try (java.util.zip.ZipFile zipFile = new java.util.zip.ZipFile(zipPath)) {
            java.util.zip.ZipEntry entry = zipFile.getEntry("code.lua");
            if (entry == null) {
                // Fallback: look for main.lua if someone authored with that name
                entry = zipFile.getEntry("main.lua");
            }
            if (entry != null) {
                try (InputStream stream = zipFile.getInputStream(entry);
                     BufferedReader reader = new BufferedReader(
                             new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    return sb.toString();
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    public void enable() {
        this.enabled = true;
    }

    public void disable() {
        this.enabled = false;
    }

    public void toggle() {
        this.enabled = !this.enabled;
    }

    /**
     * Validate game version compatibility and installed dependencies.
     */
    public void validate(ModRegistry registry) throws ModValidationException {
        String gameVersion = null;
        try {
            gameVersion = com.watabou.noosa.Game.version;
        } catch (Throwable ignored) {
            // Headless unit test without Game initialized
        }

        if (gameVersion != null && !gameVersion.isEmpty()) {
            if (incompatibleVersions != null && incompatibleVersions.contains(gameVersion)) {
                throw new ModValidationException(
                        String.format("Mod %s is not compatible with game version %s", id, gameVersion));
            }
        }

        if (registry != null && dependencies != null) {
            for (ModDependency dep : dependencies) {
                if (dep == null || dep.modId == null || dep.modId.isEmpty()) continue;
                Mod requiredMod = registry.getModById(dep.modId);
                if (requiredMod == null) {
                    throw new ModValidationException(
                            String.format("Mod %s requires %s (not installed)", id, dep.modId));
                }
                if (!requiredMod.meetsVersionRequirement(dep.versionConstraint)) {
                    throw new ModValidationException(
                            String.format("Mod %s requires %s version %s (currently %s)",
                                    id, dep.modId, dep.versionConstraint, requiredMod.version));
                }
            }
        }
    }

    public boolean meetsVersionRequirement(String constraint) {
        if (constraint == null || constraint.isEmpty() || constraint.equals("*") || constraint.equalsIgnoreCase("any")) {
            return true;
        }
        if (constraint.endsWith(".*")) {
            String prefix = constraint.substring(0, constraint.length() - 1);
            return this.version.startsWith(prefix);
        }
        if (constraint.startsWith(">=")) {
            return ModMetadata.compareVersions(this.version, constraint.substring(2).trim()) >= 0;
        }
        if (constraint.startsWith(">")) {
            return ModMetadata.compareVersions(this.version, constraint.substring(1).trim()) > 0;
        }
        if (constraint.startsWith("<=")) {
            return ModMetadata.compareVersions(this.version, constraint.substring(2).trim()) <= 0;
        }
        if (constraint.startsWith("<")) {
            return ModMetadata.compareVersions(this.version, constraint.substring(1).trim()) < 0;
        }
        return ModMetadata.normalizeVersion(this.version).equals(ModMetadata.normalizeVersion(constraint));
    }

    /**
     * Resolve a HookPoint from either an enum name ("HERO_TAKE_DAMAGE") or legacy dotted alias ("hero.onTakeDamage").
     */
    public static HookPoint resolveHookPoint(String hookId) {
        if (hookId == null || hookId.trim().isEmpty()) {
            return null;
        }
        String raw = hookId.trim();
        try {
            return HookPoint.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            // Try friendly dotted aliases
        }
        switch (raw.toLowerCase(Locale.ROOT)) {
            case "hero.onlevelup": return HookPoint.HERO_LEVEL_UP;
            case "hero.onleveluppost": return HookPoint.HERO_LEVEL_UP_POST;
            case "hero.ontakedamage": return HookPoint.HERO_TAKE_DAMAGE;
            case "hero.ontakedamagepost": return HookPoint.HERO_TAKE_DAMAGE_POST;
            case "hero.ondeath": return HookPoint.HERO_DEATH;
            case "hero.onattack": return HookPoint.HERO_ATTACK;
            case "hero.onattackpost": return HookPoint.HERO_ATTACK_POST;
            case "hero.onuseitem": return HookPoint.HERO_USE_ITEM;
            case "hero.onequipitem": return HookPoint.HERO_EQUIP_ITEM;
            case "hero.onspendturn": return HookPoint.HERO_SPEND_TURN;
            case "mob.onspawn":
            case "enemy.onspawn": return HookPoint.MOB_SPAWN;
            case "mob.ontakedamage":
            case "enemy.ontakedamage": return HookPoint.MOB_TAKE_DAMAGE;
            case "mob.ondeath":
            case "enemy.ondeath": return HookPoint.MOB_DEATH;
            case "mob.onattack":
            case "enemy.onattack": return HookPoint.MOB_ATTACK;
            case "mob.onaistep": return HookPoint.MOB_AI_STEP;
            case "item.ondrop": return HookPoint.ITEM_DROP;
            case "item.onpickup": return HookPoint.ITEM_PICKUP;
            case "item.onidentify": return HookPoint.ITEM_IDENTIFY;
            case "item.onupgrade": return HookPoint.ITEM_UPGRADE;
            case "item.ondegrade": return HookPoint.ITEM_DEGRADE;
            case "level.ongenerate": return HookPoint.LEVEL_GENERATE;
            case "level.ongeneratepost": return HookPoint.LEVEL_GENERATE_POST;
            case "level.onenter": return HookPoint.LEVEL_ENTER;
            case "level.onexit": return HookPoint.LEVEL_EXIT;
            case "combat.damage": return HookPoint.DAMAGE_CALCULATE;
            case "combat.accuracy": return HookPoint.ACCURACY_CALCULATE;
            case "combat.evasion": return HookPoint.EVASION_CALCULATE;
            case "game.onstart": return HookPoint.GAME_START;
            case "game.onload": return HookPoint.GAME_LOAD;
            case "game.onsave": return HookPoint.GAME_SAVE;
            case "game.ondepthchange": return HookPoint.DEPTH_CHANGE;
            case "game.onbossdefeated": return HookPoint.BOSS_DEFEATED;
            case "game.onwin": return HookPoint.GAME_WIN;
            default: return null;
        }
    }

    public void storeInBundle(Bundle bundle) {
        bundle.put("id", id);
        bundle.put("name", name);
        bundle.put("author", author);
        bundle.put("version", version);
        bundle.put("description", description);
        bundle.put("enabled", enabled);
        bundle.put("installDate", installDate);
        bundle.put("installPath", installPath);
    }

    public void restoreFromBundle(Bundle bundle) {
        String bId = bundle.getString("id");
        if (bId != null && !bId.isEmpty()) id = bId;
        String bName = bundle.getString("name");
        if (bName != null && !bName.isEmpty()) name = bName;
        String bAuthor = bundle.getString("author");
        if (bAuthor != null && !bAuthor.isEmpty()) author = bAuthor;
        String bVersion = bundle.getString("version");
        if (bVersion != null && !bVersion.isEmpty()) version = bVersion;
        String bDesc = bundle.getString("description");
        if (bDesc != null && !bDesc.isEmpty()) description = bDesc;
        enabled = bundle.getBoolean("enabled");
        long bDate = bundle.getLong("installDate");
        if (bDate > 0) installDate = bDate;
        // Preserve a valid on-disk installPath discovered from the package scan,
        // otherwise restore the serialized path from the bundle.
        String bPath = bundle.getString("installPath");
        if (bPath != null && !bPath.isEmpty()) {
            if (installPath == null || installPath.isEmpty() || (!new File(installPath).exists() && new File(bPath).exists())) {
                installPath = bPath;
            }
        }
    }

    @Override
    public String toString() {
        return String.format("%s v%s by %s [%s]", name, version, author, enabled ? "ENABLED" : "DISABLED");
    }

    public static class ModValidationException extends Exception {
        public ModValidationException(String message) {
            super(message);
        }

        public ModValidationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static class ModDependency {
        public String modId;
        public String versionConstraint;

        public ModDependency(String modId, String versionConstraint) {
            this.modId = modId;
            this.versionConstraint = versionConstraint != null ? versionConstraint : "*";
        }
    }

    public static class ModHook {
        public String hookId;
        public String luaFunction;
        public int priority;

        public ModHook(String hookId, String luaFunction, int priority) {
            this.hookId = hookId;
            this.luaFunction = luaFunction;
            this.priority = priority;
        }
    }

    public static class AssetReplacement {
        public String originalAsset;
        public String replacementPath;
        public String type;

        public AssetReplacement(String originalAsset, String replacementPath) {
            this(originalAsset, replacementPath, null);
        }

        public AssetReplacement(String originalAsset, String replacementPath, String type) {
            this.originalAsset = originalAsset;
            this.replacementPath = replacementPath;
            this.type = type;
        }
    }

    public enum ModPermission {
        MODIFY_HERO("Can modify hero stats and abilities"),
        MODIFY_ENEMIES("Can modify enemy behavior and stats"),
        MODIFY_ITEMS("Can modify item properties"),
        MODIFY_LEVELS("Can modify dungeon generation"),
        MODIFY_UI("Can modify user interface"),
        FILE_READ("Can read game data files"),
        FILE_WRITE("Can write mod-specific data files"),
        NETWORK("Can make network requests");

        private final String description;

        ModPermission(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
