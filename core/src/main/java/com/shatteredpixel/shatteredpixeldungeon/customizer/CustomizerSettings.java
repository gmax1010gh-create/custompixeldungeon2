package com.shatteredpixel.shatteredpixeldungeon.customizer;

import com.shatteredpixel.shatteredpixeldungeon.CustomizationDefaults;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;

/**
 * Centralized settings accessors for customizer features (mechanics, randomization,
 * performance, and visual settings).
 *
 * All key constants point directly to canonical CustomizationKeys constants so UI,
 * snapshots, presets, and gameplay backends can never drift out of sync.
 * All gameplay-affecting getters are gated on SPDSettings.customMode() / Customizations.hasActive()
 * so Normal Mode stays 100% vanilla.
 */
public class CustomizerSettings {

    // ===== MECHANICS SETTINGS (canonical CustomizationKeys references) =====

    // Combat
    public static final String KEY_FRIENDLY_FIRE      = CustomizationKeys.MECH_FRIENDLY_FIRE;
    public static final String KEY_CRIT_SYSTEM        = CustomizationKeys.MECH_CRIT_SYSTEM;
    public static final String KEY_STEALTH_MULTIPLIER = CustomizationKeys.MECH_STEALTH_MULTIPLIER;
    public static final String KEY_KNOCKBACK_STRENGTH = CustomizationKeys.MECH_KNOCKBACK_STRENGTH;

    // Progression
    public static final String KEY_XP_CURVE           = CustomizationKeys.MECH_XP_CURVE;
    public static final String KEY_TALENT_BONUS       = CustomizationKeys.MECH_TALENT_BONUS;
    public static final String KEY_STRENGTH_CAP       = CustomizationKeys.MECH_STRENGTH_CAP;

    // Death & Resurrection
    public static final String KEY_RESURRECTION_MODE  = CustomizationKeys.MECH_RESURRECTION_MODE;
    public static final String KEY_FULL_HP_RESURRECT  = CustomizationKeys.MECH_FULL_HP_RESURRECT;
    public static final String KEY_DEATH_PENALTY      = CustomizationKeys.MECH_DEATH_PENALTY;

    // Hunger & Regeneration
    public static final String KEY_REGEN_SYSTEM       = CustomizationKeys.MECH_REGEN_SYSTEM;
    public static final String KEY_HUNGER_EFFECT      = CustomizationKeys.MECH_HUNGER_EFFECT;
    public static final String KEY_FOOD_RESTORATION   = CustomizationKeys.MECH_FOOD_RESTORATION;
    public static final String KEY_HUNGER_RATE        = CustomizationKeys.HUNGER_RATE_MULTIPLIER;

    // Quality of Life
    public static final String KEY_AUTO_PICKUP        = CustomizationKeys.MECH_AUTO_PICKUP;
    public static final String KEY_AUTO_EQUIP         = CustomizationKeys.MECH_AUTO_EQUIP;
    public static final String KEY_AUTO_DEW           = CustomizationKeys.MECH_AUTO_DEW;
    public static final String KEY_QUICKSLOT_REFILL   = CustomizationKeys.MECH_QUICKSLOT_REFILL;

    // Interface
    public static final String KEY_ENEMY_HEALTH_BARS  = CustomizationKeys.MECH_ENEMY_HEALTH_BARS;
    public static final String KEY_DANGER_INDICATORS  = CustomizationKeys.MECH_DANGER_INDICATORS;
    public static final String KEY_PATHFIND_WARNING   = CustomizationKeys.MECH_PATHFIND_WARNING;
    public static final String KEY_EXAMINE_TOGGLE     = CustomizationKeys.MECH_EXAMINE_TOGGLE;

    // Time Controls
    public static final String KEY_TURN_TIMER_DISPLAY = CustomizationKeys.MECH_TURN_TIMER_DISPLAY;
    public static final String KEY_PAUSE_BEFORE_ENEMY = CustomizationKeys.MECH_PAUSE_BEFORE_ENEMY;
    public static final String KEY_ANIMATION_SPEED    = CustomizationKeys.MECH_ANIMATION_SPEED;

    // Challenge Variants & Dungeon Rules
    public static final String KEY_IRONMAN_MODE       = CustomizationKeys.MECH_IRONMAN_MODE;
    public static final String KEY_NO_SAVE_MODE       = CustomizationKeys.MECH_NO_SAVE_MODE;
    public static final String KEY_TIME_TRIAL         = CustomizationKeys.MECH_TIME_TRIAL;
    public static final String KEY_TURN_LIMIT         = CustomizationKeys.MECH_TURN_LIMIT;
    public static final String KEY_PACIFIST_CHALLENGE = CustomizationKeys.MECH_PACIFIST_CHALLENGE;
    public static final String KEY_NO_UPGRADES        = CustomizationKeys.MECH_NO_UPGRADES;
    public static final String KEY_ONE_HP             = CustomizationKeys.MECH_ONE_HP;
    public static final String KEY_NO_ITEMS           = CustomizationKeys.MECH_NO_ITEMS;
    public static final String KEY_PERMABLIND         = CustomizationKeys.MECH_PERMABLIND;
    public static final String KEY_TRAPS_VISIBLE      = CustomizationKeys.TRAPS_ALWAYS_VISIBLE;
    public static final String KEY_VAULT_STEALTH      = CustomizationKeys.VAULT_STEALTH_DIFFICULTY;

    // ===== RANDOMIZATION SETTINGS =====

    public static final String KEY_RANDOM_CLASS         = "custom_rand_class";
    public static final String KEY_RANDOM_EQUIPMENT     = "custom_rand_equipment";
    public static final String KEY_RANDOM_TALENTS       = "custom_rand_talents";
    public static final String KEY_RANDOM_HERO_STATS    = "custom_rand_hero_stats";
    public static final String KEY_HERO_STATS_INTENSITY = "custom_rand_hero_intensity";

    public static final String KEY_RANDOM_THEMES        = "custom_rand_themes";
    public static final String KEY_RANDOM_ENEMIES       = "custom_rand_enemies";
    public static final String KEY_RANDOM_BOSSES        = "custom_rand_bosses";
    public static final String KEY_RANDOM_LEVEL_SIZE    = "custom_rand_level_size";

    public static final String KEY_RANDOM_DROPS         = "custom_rand_drops";
    public static final String KEY_RANDOM_ENCHANTS      = "custom_rand_enchants";
    public static final String KEY_RANDOM_CONSUMABLES   = "custom_rand_consumables";
    public static final String KEY_SHUFFLE_ARTIFACTS    = "custom_rand_artifacts";

    public static final String KEY_RANDOM_HUNGER        = "custom_rand_hunger";
    public static final String KEY_SURPRISE_EVENTS      = "custom_rand_events";
    public static final String KEY_LOCK_SEED            = "custom_rand_lock_seed";

    // ===== PERFORMANCE SETTINGS (canonical CustomizationKeys references) =====

    public static final String KEY_PARTICLE_EFFECTS     = CustomizationKeys.PERF_PARTICLES;
    public static final String KEY_SCREEN_SHAKE         = CustomizationKeys.PERF_SCREEN_SHAKE;
    public static final String KEY_WATER_RIPPLES        = CustomizationKeys.PERF_WATER_RIPPLES;
    public static final String KEY_FPS_CAP              = CustomizationKeys.PERF_FPS_CAP;
    public static final String KEY_VSYNC                = CustomizationKeys.PERF_VSYNC;
    public static final String KEY_CLEAR_CACHE_FLOOR    = CustomizationKeys.PERF_CLEAR_CACHE;
    public static final String KEY_SHOW_FPS             = CustomizationKeys.PERF_SHOW_FPS;
    public static final String KEY_SHOW_MEMORY          = CustomizationKeys.PERF_SHOW_MEMORY;
    public static final String KEY_PERF_LOGGING         = CustomizationKeys.PERF_LOGGING;

    // Legacy perf keys kept only so untouched callers compile if referenced
    public static final String KEY_LIGHTING_QUALITY     = "custom_perf_lighting";
    public static final String KEY_BLUR_EFFECT          = "custom_perf_blur";
    public static final String KEY_BLOOM_EFFECT         = "custom_perf_bloom";
    public static final String KEY_FIRE_ANIMATION       = "custom_perf_fire";
    public static final String KEY_OFFSCREEN_CULLING    = "custom_perf_culling";
    public static final String KEY_SPRITE_BATCHING      = "custom_perf_batching";
    public static final String KEY_POST_PROCESSING      = "custom_perf_postprocess";
    public static final String KEY_ANTIALIASING         = "custom_perf_aa";
    public static final String KEY_SPRITE_CACHE         = "custom_perf_cache";
    public static final String KEY_ENEMY_SPRITE_QUALITY = "custom_perf_enemy_quality";
    public static final String KEY_PRELOAD_ASSETS       = "custom_perf_preload";
    public static final String KEY_GC_MODE              = "custom_perf_gc";
    public static final String KEY_LEVEL_UNLOAD         = "custom_perf_level_unload";
    public static final String KEY_SOUND_CHANNELS       = "custom_perf_sound_channels";
    public static final String KEY_AUDIO_SAMPLE_RATE    = "custom_perf_audio_rate";

    // ===== VISUAL SETTINGS (canonical CustomizationKeys references) =====

    public static final String KEY_FLASH_INTENSITY      = CustomizationKeys.FLASH_INTENSITY;
    public static final String KEY_REDUCE_MOTION        = CustomizationKeys.REDUCE_MOTION;
    public static final String KEY_FOG_OPACITY          = CustomizationKeys.FOG_OPACITY;
    public static final String KEY_HUD_OPACITY          = CustomizationKeys.HUD_OPACITY;
    public static final String KEY_FLOATING_DAMAGE      = CustomizationKeys.FLOATING_DAMAGE_TEXT;

    // Legacy visual keys
    public static final String KEY_RESOLUTION_SCALE     = "custom_visual_resolution";
    public static final String KEY_UI_SCALE             = "custom_visual_ui_scale";
    public static final String KEY_PIXEL_PERFECT        = "custom_visual_pixel_perfect";
    public static final String KEY_CONTRAST             = "custom_visual_contrast";
    public static final String KEY_SATURATION           = "custom_visual_saturation";
    public static final String KEY_BRIGHTNESS           = "custom_visual_brightness";
    public static final String KEY_GAMMA                = "custom_visual_gamma";
    public static final String KEY_EDGE_SHARPENING      = "custom_visual_sharpening";
    public static final String KEY_CHROMATIC_ABERRATION = "custom_visual_chromatic";
    public static final String KEY_VIGNETTE             = "custom_visual_vignette";
    public static final String KEY_SCANLINES            = "custom_visual_scanlines";
    public static final String KEY_HIGH_CONTRAST        = "custom_visual_high_contrast";
    public static final String KEY_COLORBLIND_FILTER    = "custom_visual_colorblind";

    // ===== VALIDATION METHODS =====

    public static float getFloatClamped(String key, float defaultValue, float min, float max) {
        if (!Customizations.isActiveCustomGameplay()) {
            return defaultValue;
        }
        float value = SPDSettings.getFloat(key, defaultValue);
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return defaultValue;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static int getIntClamped(String key, int defaultValue, int min, int max) {
        if (!Customizations.isActiveCustomGameplay()) {
            return defaultValue;
        }
        int value = SPDSettings.getInt(key, defaultValue);
        if (value == Integer.MIN_VALUE || value == Integer.MAX_VALUE) {
            return defaultValue;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static boolean getBooleanSafe(String key, boolean defaultValue) {
        if (!Customizations.isActiveCustomGameplay()) {
            return defaultValue;
        }
        return SPDSettings.getBoolean(key, defaultValue);
    }

    // ===== MECHANICS GETTERS (ALL CUSTOM-MODE GATED) =====

    public static boolean isFriendlyFireEnabled() {
        return getBooleanSafe(KEY_FRIENDLY_FIRE, false);
    }

    // Animation Speed (0.5x - 3.0x) - visual animation speed only
    public static float getAnimationSpeed() {
        return getFloatClamped(KEY_ANIMATION_SPEED, 1.0f, 0.5f, 3.0f);
    }

    // Stealth Multiplier (0.5x - 5.0x; vanilla default 1.0x)
    public static float getStealthMultiplier() {
        return getFloatClamped(KEY_STEALTH_MULTIPLIER, 1.0f, 0.5f, 5.0f);
    }

    // Knockback Strength (0.0x - 3.0x)
    public static float getKnockbackStrength() {
        return getFloatClamped(KEY_KNOCKBACK_STRENGTH, 1.0f, 0.0f, 3.0f);
    }

    // Talent Bonus (-5 to +10)
    public static int getTalentBonus() {
        return getIntClamped(KEY_TALENT_BONUS, 0, -5, 10);
    }

    // Strength Cap (10 - 50; unlimited outside custom mode)
    public static int getStrengthCap() {
        if (!Customizations.isActiveCustomGameplay()) {
            return Integer.MAX_VALUE;
        }
        return getIntClamped(KEY_STRENGTH_CAP, 20, 10, 50);
    }

    // XP Curve (0 = Linear, 1 = Normal, 2 = Steep, 3 = Exponential)
    public static int getXPCurveValue() {
        return getIntClamped(KEY_XP_CURVE, XPCurve.NORMAL.value, 0, 3);
    }

    // Crit System (0 = Disabled, 1 = Vanilla, 2 = Enhanced, 3 = Brutal)
    public static int getCritSystemValue() {
        return getIntClamped(KEY_CRIT_SYSTEM, CritSystem.VANILLA.value, 0, 3);
    }

    // Hunger & Regeneration
    public static int getRegenSystem() {
        return getIntClamped(KEY_REGEN_SYSTEM, 0, 0, 4);
    }

    public static int getHungerEffect() {
        return getIntClamped(KEY_HUNGER_EFFECT, 0, 0, 3);
    }

    // 0 = Hunger Only (vanilla), 1 = Hunger + 15% HP, 2 = Hunger + HP + Well Fed/Bless
    public static int getFoodRestorationMode() {
        return getIntClamped(KEY_FOOD_RESTORATION, 0, 0, 2);
    }

    // Backward-compatible float accessor (delegates to Item Food Effect multiplier)
    public static float getFoodRestoration() {
        return getFloatClamped(CustomizationKeys.FOOD_EFFECT, 1.0f, 0.1f, 10.0f);
    }

    public static float getHungerRateMultiplier() {
        return getFloatClamped(KEY_HUNGER_RATE, 1.0f, 0.0f, 3.0f);
    }

    // Resurrection
    // 0 = Disabled (no revives), 1 = Normal (Ankh), 2 = Guaranteed (free), 3 = Limited (3x)
    public static int getResurrectionMode() {
        return getIntClamped(KEY_RESURRECTION_MODE, 1, 0, 3);
    }

    public static boolean shouldFullHPResurrect() {
        return getBooleanSafe(KEY_FULL_HP_RESURRECT, false);
    }

    // 0 = None, 1 = Equipment, 2 = Gold, 3 = Experience
    public static int getDeathPenalty() {
        return getIntClamped(KEY_DEATH_PENALTY, 0, 0, 3);
    }

    // Challenges & Dungeon Rules
    // 0 = Disabled, 1 = No Consumables, 2 = No Gear, 3 = Nothing (quest/key items always exempt)
    public static int getNoItemsMode() {
        return getIntClamped(KEY_NO_ITEMS, 0, 0, 3);
    }

    // Real-time trial limit in seconds (0 = off, 1 = 1h, 2 = 2h, 3 = 4h, 4 = 8h)
    public static long getTimeTrialLimitSeconds() {
        int idx = getIntClamped(KEY_TIME_TRIAL, 0, 0, 4);
        switch (idx) {
            case 1: return 3600L;
            case 2: return 7200L;
            case 3: return 14400L;
            case 4: return 28800L;
            default: return 0L;
        }
    }

    // Turn limit in actual turns (0 = off, 1 = 1000, 2 = 2500, 3 = 5000, 4 = 10000)
    public static int getTurnLimitTurns() {
        int idx = getIntClamped(KEY_TURN_LIMIT, 0, 0, 4);
        switch (idx) {
            case 1: return 1000;
            case 2: return 2500;
            case 3: return 5000;
            case 4: return 10000;
            default: return 0;
        }
    }

    public static boolean areTrapsAlwaysVisible() {
        return getBooleanSafe(KEY_TRAPS_VISIBLE, false);
    }

    public static float getVaultStealthDifficulty() {
        return getFloatClamped(KEY_VAULT_STEALTH, 1.0f, 0.5f, 2.0f);
    }

    // ===== PERFORMANCE GETTERS =====

    // FPS Cap: 0 = unlimited, or 30 / 60 / 120 / 240
    public static int getFPSCap() {
        int value = SPDSettings.getInt(KEY_FPS_CAP, 60);
        if (value <= 0) return 0; // unlimited
        if (value <= 45) return 30;
        if (value <= 90) return 60;
        if (value <= 180) return 120;
        return 240;
    }

    public static boolean isVSyncEnabled() {
        return getBooleanSafe(KEY_VSYNC, true);
    }

    // Particle Effects (0 = Off, 1 = Low, 2 = Normal, 3 = High)
    public static int getParticleEffects() {
        return getIntClamped(KEY_PARTICLE_EFFECTS, 2, 0, 3);
    }

    public static boolean isScreenShakeEnabled() {
        return getBooleanSafe(KEY_SCREEN_SHAKE, true);
    }

    public static boolean isWaterRipplesEnabled() {
        return getBooleanSafe(KEY_WATER_RIPPLES, true);
    }

    public static boolean shouldClearCacheOnFloorChange() {
        return getBooleanSafe(KEY_CLEAR_CACHE_FLOOR, false);
    }

    public static boolean shouldShowFPS() {
        return getBooleanSafe(KEY_SHOW_FPS, false);
    }

    public static boolean shouldShowMemory() {
        return getBooleanSafe(KEY_SHOW_MEMORY, false);
    }

    public static boolean isPerfLoggingEnabled() {
        return getBooleanSafe(KEY_PERF_LOGGING, false);
    }

    // ===== VISUAL GETTERS =====

    public static float getFlashIntensity() {
        return getFloatClamped(KEY_FLASH_INTENSITY, 1.0f, 0.0f, 1.0f);
    }

    public static float getFogOpacity() {
        return getFloatClamped(KEY_FOG_OPACITY, 1.0f, 0.5f, 1.2f);
    }

    public static float getHUDOpacity() {
        return getFloatClamped(KEY_HUD_OPACITY, 1.0f, 0.5f, 1.0f);
    }

    public static boolean shouldShowFloatingDamage() {
        return getBooleanSafe(KEY_FLOATING_DAMAGE, true);
    }

    public static boolean shouldReduceMotion() {
        return getBooleanSafe(KEY_REDUCE_MOTION, false);
    }

    // Legacy visual getters retained for source compatibility
    public static float getResolutionScale() { return getFloatClamped(KEY_RESOLUTION_SCALE, 1.0f, 0.5f, 1.5f); }
    public static float getUIScale() { return getFloatClamped(KEY_UI_SCALE, 1.0f, 0.5f, 2.0f); }
    public static float getContrast() { return getFloatClamped(KEY_CONTRAST, 0f, -1.0f, 1.0f); }
    public static float getSaturation() { return getFloatClamped(KEY_SATURATION, 1.0f, 0f, 2.0f); }
    public static float getBrightness() { return getFloatClamped(KEY_BRIGHTNESS, 0f, -1.0f, 1.0f); }
    public static float getGamma() { return getFloatClamped(KEY_GAMMA, 1.0f, 0.5f, 2.0f); }
    public static float getEdgeSharpening() { return getFloatClamped(KEY_EDGE_SHARPENING, 0.0f, -1.0f, 1.0f); }
    public static float getChromaticAberration() { return getFloatClamped(KEY_CHROMATIC_ABERRATION, 0.0f, 0.0f, 1.0f); }
    public static float getVignette() { return getFloatClamped(KEY_VIGNETTE, 0.0f, 0.0f, 1.0f); }
    public static float getScanlines() { return getFloatClamped(KEY_SCANLINES, 0.0f, 0.0f, 1.0f); }
    public static boolean isHighContrastMode() { return getBooleanSafe(KEY_HIGH_CONTRAST, false); }
    public static int getColorblindFilter() { return getIntClamped(KEY_COLORBLIND_FILTER, 0, 0, 3); }

    // ===== RANDOMIZATION GETTERS =====

    public static boolean isRandomHeroClassEnabled() { return getBooleanSafe(KEY_RANDOM_CLASS, false); }
    public static boolean isRandomEquipmentEnabled() { return getBooleanSafe(KEY_RANDOM_EQUIPMENT, false); }
    public static boolean isRandomTalentsEnabled() { return getBooleanSafe(KEY_RANDOM_TALENTS, false); }
    public static boolean isRandomHeroStatsEnabled() { return getBooleanSafe(KEY_RANDOM_HERO_STATS, false); }
    public static float getHeroStatsIntensity() { return getFloatClamped(KEY_HERO_STATS_INTENSITY, 1.0f, 0.5f, 2.0f); }
    public static boolean isRandomEnemiesEnabled() { return getBooleanSafe(KEY_RANDOM_ENEMIES, false); }
    public static boolean isRandomBossesEnabled() { return getBooleanSafe(KEY_RANDOM_BOSSES, false); }

    // ===== QUALITY OF LIFE GETTERS =====

    public static int getAutoPickupModeValue() {
        return getIntClamped(KEY_AUTO_PICKUP, 0, 0, 3);
    }

    public static boolean isAutoEquipEnabled() {
        return getBooleanSafe(KEY_AUTO_EQUIP, false);
    }

    public static boolean isAutoDewEnabled() {
        return getBooleanSafe(KEY_AUTO_DEW, false);
    }

    public static boolean isQuickslotRefillEnabled() {
        return getBooleanSafe(KEY_QUICKSLOT_REFILL, false);
    }

    public static int getEnemyHealthBarMode() {
        return getIntClamped(KEY_ENEMY_HEALTH_BARS, 0, 0, 3);
    }

    public static boolean isDangerIndicatorsEnabled() {
        return getBooleanSafe(KEY_DANGER_INDICATORS, false);
    }

    public static boolean isPathfindWarningEnabled() {
        return getBooleanSafe(KEY_PATHFIND_WARNING, false);
    }

    // ===== ENUMS FOR DROPDOWN OPTIONS =====

    public enum CritSystem {
        DISABLED(0),
        VANILLA(1),
        ENHANCED(2),
        BRUTAL(3);

        public final int value;
        CritSystem(int value) { this.value = value; }

        public static CritSystem fromInt(int value) {
            for (CritSystem cs : values()) {
                if (cs.value == value) return cs;
            }
            return VANILLA;
        }
    }

    public enum XPCurve {
        LINEAR(0),
        NORMAL(1),
        STEEP(2),
        EXPONENTIAL(3);

        public final int value;
        XPCurve(int value) { this.value = value; }

        public static XPCurve fromInt(int value) {
            for (XPCurve xp : values()) {
                if (xp.value == value) return xp;
            }
            return NORMAL;
        }
    }

    public enum AutoPickupMode {
        DISABLED(0),
        GOLD_ONLY(1),
        CONSUMABLES(2),
        ALL(3);

        public final int value;
        AutoPickupMode(int value) { this.value = value; }

        public static AutoPickupMode fromInt(int value) {
            for (AutoPickupMode mode : values()) {
                if (mode.value == value) return mode;
            }
            return DISABLED;
        }
    }

    public enum HealthBarMode {
        DISABLED(0),
        AFTER_HIT(1),
        ALWAYS(2),
        NUMERIC(3);

        public final int value;
        HealthBarMode(int value) { this.value = value; }

        public static HealthBarMode fromInt(int value) {
            for (HealthBarMode mode : values()) {
                if (mode.value == value) return mode;
            }
            return DISABLED;
        }
    }

    // ===== UTILITY METHODS =====

    public static boolean isAnyChallengeActive() {
        return getBooleanSafe(KEY_IRONMAN_MODE, false) ||
               getBooleanSafe(KEY_NO_SAVE_MODE, false) ||
               getIntClamped(KEY_TIME_TRIAL, 0, 0, 4) > 0 ||
               getIntClamped(KEY_TURN_LIMIT, 0, 0, 4) > 0 ||
               getBooleanSafe(KEY_PACIFIST_CHALLENGE, false) ||
               getBooleanSafe(KEY_NO_UPGRADES, false) ||
               getBooleanSafe(KEY_ONE_HP, false) ||
               getIntClamped(KEY_NO_ITEMS, 0, 0, 3) > 0 ||
               getBooleanSafe(KEY_PERMABLIND, false);
    }

    public static boolean isAnyRandomizationActive() {
        return getBooleanSafe(KEY_RANDOM_CLASS, false) ||
               getBooleanSafe(KEY_RANDOM_EQUIPMENT, false) ||
               getBooleanSafe(KEY_RANDOM_TALENTS, false) ||
               getBooleanSafe(KEY_RANDOM_ENEMIES, false) ||
               getBooleanSafe(KEY_RANDOM_BOSSES, false) ||
               getBooleanSafe(KEY_RANDOM_DROPS, false);
    }

    public static void resetAllSettings() {
        Customizations.resetCategory(CustomizationKeys.CAT_MECHANICS);
        Customizations.resetCategory(CustomizationKeys.CAT_PERFORMANCE);
        Customizations.resetCategory(CustomizationKeys.CAT_VISUALS);

        // Randomization keys
        SPDSettings.put(KEY_RANDOM_CLASS, false);
        SPDSettings.put(KEY_RANDOM_EQUIPMENT, false);
        SPDSettings.put(KEY_RANDOM_TALENTS, false);
        SPDSettings.put(KEY_RANDOM_HERO_STATS, false);
        SPDSettings.put(KEY_HERO_STATS_INTENSITY, 1.0f);
        SPDSettings.put(KEY_RANDOM_THEMES, false);
        SPDSettings.put(KEY_RANDOM_ENEMIES, false);
        SPDSettings.put(KEY_RANDOM_BOSSES, false);
        SPDSettings.put(KEY_RANDOM_LEVEL_SIZE, false);
        SPDSettings.put(KEY_RANDOM_DROPS, false);
        SPDSettings.put(KEY_RANDOM_ENCHANTS, false);
        SPDSettings.put(KEY_RANDOM_CONSUMABLES, false);
        SPDSettings.put(KEY_SHUFFLE_ARTIFACTS, false);
        SPDSettings.put(KEY_RANDOM_HUNGER, false);
        SPDSettings.put(KEY_SURPRISE_EVENTS, false);
        SPDSettings.put(KEY_LOCK_SEED, false);
    }
}
