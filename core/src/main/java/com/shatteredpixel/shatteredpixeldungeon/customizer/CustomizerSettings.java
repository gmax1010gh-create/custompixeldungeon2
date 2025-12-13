package com.shatteredpixel.shatteredpixeldungeon.customizer;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;

/**
 * Centralized settings system for customizer features (150+ modifiers across 4 windows)
 *
 * This class provides:
 * - All setting keys for mechanics, randomization, performance, and visual quality settings
 * - Validation methods with safe range clamping
 * - Enum types for dropdown options
 * - Utility methods for checking active challenges/randomization
 * - Default reset functionality
 *
 * Pattern: Always check if key exists before reading (for backward compatibility)
 */
public class CustomizerSettings {

    // ===== MECHANICS SETTINGS =====

    // Combat
    public static final String KEY_FRIENDLY_FIRE = "custom_mech_friendly_fire";
    public static final String KEY_CRIT_SYSTEM = "custom_mech_crit_system";
    public static final String KEY_STEALTH_MULTIPLIER = "custom_mech_stealth_multiplier";
    public static final String KEY_KNOCKBACK_STRENGTH = "custom_mech_knockback_strength";

    // Progression
    public static final String KEY_XP_CURVE = "custom_mech_xp_curve";
    public static final String KEY_TALENT_BONUS = "custom_mech_talent_bonus";
    public static final String KEY_STRENGTH_CAP = "custom_mech_strength_cap";

    // Death & Resurrection
    public static final String KEY_RESURRECTION_MODE = "custom_mech_resurrection_mode";
    public static final String KEY_FULL_HP_RESURRECT = "custom_mech_full_hp_resurrect";
    public static final String KEY_DEATH_PENALTY = "custom_mech_death_penalty";

    // Hunger & Regeneration
    public static final String KEY_REGEN_SYSTEM = "custom_mech_regen_system";
    public static final String KEY_HUNGER_EFFECT = "custom_mech_hunger_effect";
    public static final String KEY_FOOD_RESTORATION = "custom_mech_food_restoration";

    // Quality of Life
    public static final String KEY_AUTO_PICKUP = "custom_mech_auto_pickup";
    public static final String KEY_AUTO_EQUIP = "custom_mech_auto_equip";
    public static final String KEY_AUTO_DEW = "custom_mech_auto_dew";
    public static final String KEY_QUICKSLOT_REFILL = "custom_mech_quickslot_refill";

    // Interface
    public static final String KEY_ENEMY_HEALTH_BARS = "custom_mech_health_bars";
    public static final String KEY_DANGER_INDICATORS = "custom_mech_danger_indicators";
    public static final String KEY_PATHFIND_WARNING = "custom_mech_pathfind_warning";
    public static final String KEY_EXAMINE_TOGGLE = "custom_mech_examine_toggle";

    // Time Controls
    public static final String KEY_TURN_TIMER_DISPLAY = "custom_mech_turn_timer";
    public static final String KEY_PAUSE_BEFORE_ENEMY = "custom_mech_pause_enemy";
    public static final String KEY_ANIMATION_SPEED = "custom_mech_animation_speed";

    // Challenge Variants
    public static final String KEY_IRONMAN_MODE = "custom_mech_ironman";
    public static final String KEY_NO_SAVE_MODE = "custom_mech_no_save";
    public static final String KEY_TIME_TRIAL = "custom_mech_time_trial";
    public static final String KEY_TURN_LIMIT = "custom_mech_turn_limit";
    public static final String KEY_PACIFIST_CHALLENGE = "custom_mech_pacifist";
    public static final String KEY_NO_UPGRADES = "custom_mech_no_upgrades";
    public static final String KEY_ONE_HP = "custom_mech_one_hp";
    public static final String KEY_NO_ITEMS = "custom_mech_no_items";
    public static final String KEY_PERMABLIND = "custom_mech_permablind";

    // ===== RANDOMIZATION SETTINGS =====

    // Hero Randomization
    public static final String KEY_RANDOM_CLASS = "custom_rand_class";
    public static final String KEY_RANDOM_EQUIPMENT = "custom_rand_equipment";
    public static final String KEY_RANDOM_TALENTS = "custom_rand_talents";
    public static final String KEY_RANDOM_HERO_STATS = "custom_rand_hero_stats";
    public static final String KEY_HERO_STATS_INTENSITY = "custom_rand_hero_intensity";

    // Dungeon Randomization
    public static final String KEY_RANDOM_THEMES = "custom_rand_themes";
    public static final String KEY_RANDOM_ENEMIES = "custom_rand_enemies";
    public static final String KEY_RANDOM_BOSSES = "custom_rand_bosses";
    public static final String KEY_RANDOM_LEVEL_SIZE = "custom_rand_level_size";

    // Item Randomization
    public static final String KEY_RANDOM_DROPS = "custom_rand_drops";
    public static final String KEY_RANDOM_ENCHANTS = "custom_rand_enchants";
    public static final String KEY_RANDOM_CONSUMABLES = "custom_rand_consumables";
    public static final String KEY_SHUFFLE_ARTIFACTS = "custom_rand_artifacts";

    // Mechanical Randomization
    public static final String KEY_RANDOM_HUNGER = "custom_rand_hunger";
    public static final String KEY_SURPRISE_EVENTS = "custom_rand_events";
    public static final String KEY_LOCK_SEED = "custom_rand_lock_seed";

    // ===== PERFORMANCE SETTINGS =====

    // Graphics Performance
    public static final String KEY_PARTICLE_EFFECTS = "custom_perf_particles";
    public static final String KEY_LIGHTING_QUALITY = "custom_perf_lighting";
    public static final String KEY_SCREEN_SHAKE = "custom_perf_shake";
    public static final String KEY_BLUR_EFFECT = "custom_perf_blur";
    public static final String KEY_BLOOM_EFFECT = "custom_perf_bloom";
    public static final String KEY_FIRE_ANIMATION = "custom_perf_fire";
    public static final String KEY_WATER_RIPPLES = "custom_perf_water";

    // Rendering Optimization
    public static final String KEY_FPS_CAP = "custom_perf_fps_cap";
    public static final String KEY_VSYNC = "custom_perf_vsync";
    public static final String KEY_OFFSCREEN_CULLING = "custom_perf_culling";
    public static final String KEY_SPRITE_BATCHING = "custom_perf_batching";
    public static final String KEY_POST_PROCESSING = "custom_perf_postprocess";
    public static final String KEY_ANTIALIASING = "custom_perf_aa";

    // Memory Management
    public static final String KEY_SPRITE_CACHE = "custom_perf_cache";
    public static final String KEY_ENEMY_SPRITE_QUALITY = "custom_perf_enemy_quality";
    public static final String KEY_PRELOAD_ASSETS = "custom_perf_preload";
    public static final String KEY_GC_MODE = "custom_perf_gc";
    public static final String KEY_LEVEL_UNLOAD = "custom_perf_level_unload";
    public static final String KEY_CLEAR_CACHE_FLOOR = "custom_perf_clear_cache";

    // Audio
    public static final String KEY_SOUND_CHANNELS = "custom_perf_sound_channels";
    public static final String KEY_AUDIO_SAMPLE_RATE = "custom_perf_audio_rate";

    // Debug
    public static final String KEY_SHOW_FPS = "custom_perf_show_fps";
    public static final String KEY_SHOW_MEMORY = "custom_perf_show_memory";
    public static final String KEY_PERF_LOGGING = "custom_perf_logging";

    // ===== VISUAL QUALITY SETTINGS =====

    // Display Quality
    public static final String KEY_RESOLUTION_SCALE = "custom_visual_resolution";
    public static final String KEY_UI_SCALE = "custom_visual_ui_scale";
    public static final String KEY_PIXEL_PERFECT = "custom_visual_pixel_perfect";

    // Color & Contrast
    public static final String KEY_CONTRAST = "custom_visual_contrast";
    public static final String KEY_SATURATION = "custom_visual_saturation";
    public static final String KEY_BRIGHTNESS = "custom_visual_brightness";
    public static final String KEY_GAMMA = "custom_visual_gamma";

    // Visual Clarity
    public static final String KEY_EDGE_SHARPENING = "custom_visual_sharpening";
    public static final String KEY_CHROMATIC_ABERRATION = "custom_visual_chromatic";

    // Ambient Effects
    public static final String KEY_FLASH_INTENSITY = "custom_visual_flash";
    public static final String KEY_VIGNETTE = "custom_visual_vignette";
    public static final String KEY_SCANLINES = "custom_visual_scanlines";

    // Accessibility
    public static final String KEY_HIGH_CONTRAST = "custom_visual_high_contrast";
    public static final String KEY_COLORBLIND_FILTER = "custom_visual_colorblind";
    public static final String KEY_REDUCE_MOTION = "custom_visual_reduce_motion";

    // ===== VALIDATION METHODS =====

    /**
     * Validate and clamp a float setting to a range
     */
    public static float getFloatClamped(String key, float defaultValue, float min, float max) {
        float value = SPDSettings.getFloat(key, defaultValue);

        // Phase 5.1: Guard against NaN/Infinity from corrupted saves
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return defaultValue;
        }

        return Math.max(min, Math.min(max, value));
    }

    /**
     * Validate and clamp an integer setting to a range
     */
    public static int getIntClamped(String key, int defaultValue, int min, int max) {
        int value = SPDSettings.getInt(key, defaultValue);

        // Guard against integer overflow/underflow from corrupted saves
        if (value == Integer.MIN_VALUE || value == Integer.MAX_VALUE) {
            return defaultValue;
        }

        return Math.max(min, Math.min(max, value));
    }

    /**
     * Get boolean with safe default
     */
    public static boolean getBooleanSafe(String key, boolean defaultValue) {
        return SPDSettings.getBoolean(key, defaultValue);
    }

    // ===== SPECIFIC GETTERS WITH VALIDATION =====

    // Animation Speed (0.5x - 3.0x)
    public static float getAnimationSpeed() {
        return getFloatClamped(KEY_ANIMATION_SPEED, 1.0f, 0.5f, 3.0f);
    }

    // Stealth Multiplier (1.0x - 5.0x)
    public static float getStealthMultiplier() {
        return getFloatClamped(KEY_STEALTH_MULTIPLIER, 1.5f, 1.0f, 5.0f);
    }

    // Knockback Strength (0.0x - 3.0x)
    public static float getKnockbackStrength() {
        return getFloatClamped(KEY_KNOCKBACK_STRENGTH, 1.0f, 0.0f, 3.0f);
    }

    // Talent Bonus (-5 to +10)
    public static int getTalentBonus() {
        return getIntClamped(KEY_TALENT_BONUS, 0, -5, 10);
    }

    // Strength Cap (10 - 50)
    public static int getStrengthCap() {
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

    // FPS Cap (30/60/120/240/unlimited) - snaps to nearest allowed value
    public static int getFPSCap() {
        int value = SPDSettings.getInt(KEY_FPS_CAP, 60);

        // Snap to nearest allowed value instead of lower value
        if (value <= 45) return 30;      // 0-45 → 30
        if (value <= 90) return 60;      // 46-90 → 60
        if (value <= 180) return 120;    // 91-180 → 120
        if (value <= 240) return 240;    // 181-240 → 240
        return 0; // unlimited
    }

    // Resolution Scale (50% - 150%)
    public static float getResolutionScale() {
        return getFloatClamped(KEY_RESOLUTION_SCALE, 1.0f, 0.5f, 1.5f);
    }

    // ===== PERFORMANCE SETTINGS =====

    // VSync Toggle
    public static boolean isVSyncEnabled() {
        return getBooleanSafe(KEY_VSYNC, true);
    }

    // Particle Effects (0 = Off, 1 = Low, 2 = Normal, 3 = High)
    public static int getParticleEffects() {
        return getIntClamped(KEY_PARTICLE_EFFECTS, 2, 0, 3);
    }

    // Show FPS Display
    public static boolean shouldShowFPS() {
        return getBooleanSafe(KEY_SHOW_FPS, false);
    }

    // ===== VISUAL QUALITY SETTINGS =====

    // UI Scale (50% - 200%)
    public static float getUIScale() {
        return getFloatClamped(KEY_UI_SCALE, 1.0f, 0.5f, 2.0f);
    }

    // Contrast (-1.0 to +1.0, represents -100% to +100%)
    public static float getContrast() {
        return getFloatClamped(KEY_CONTRAST, 0f, -1.0f, 1.0f);
    }

    // Saturation (0 = Grayscale, 1.0 = Normal, 2.0 = Vivid)
    public static float getSaturation() {
        return getFloatClamped(KEY_SATURATION, 1.0f, 0f, 2.0f);
    }

    // Brightness (-1.0 to +1.0, represents -100% to +100%)
    public static float getBrightness() {
        return getFloatClamped(KEY_BRIGHTNESS, 0f, -1.0f, 1.0f);
    }

    // Gamma Correction (0.5 to 2.0)
    public static float getGamma() {
        return getFloatClamped(KEY_GAMMA, 1.0f, 0.5f, 2.0f);
    }

    // Edge Sharpening (-1.0 to +1.0)
    public static float getEdgeSharpening() {
        return getFloatClamped(KEY_EDGE_SHARPENING, 0.0f, -1.0f, 1.0f);
    }

    // Chromatic Aberration (0.0 to 1.0)
    public static float getChromaticAberration() {
        return getFloatClamped(KEY_CHROMATIC_ABERRATION, 0.0f, 0.0f, 1.0f);
    }

    // Flash Intensity (0.0 to 2.0)
    public static float getFlashIntensity() {
        return getFloatClamped(KEY_FLASH_INTENSITY, 1.0f, 0.0f, 2.0f);
    }

    // Vignette (0.0 to 1.0)
    public static float getVignette() {
        return getFloatClamped(KEY_VIGNETTE, 0.0f, 0.0f, 1.0f);
    }

    // Scanlines (0.0 to 1.0)
    public static float getScanlines() {
        return getFloatClamped(KEY_SCANLINES, 0.0f, 0.0f, 1.0f);
    }

    // High Contrast Mode
    public static boolean isHighContrastMode() {
        return getBooleanSafe(KEY_HIGH_CONTRAST, false);
    }

    // Colorblind Filter (0 = None, 1 = Deuteranopia, 2 = Protanopia, 3 = Tritanopia)
    public static int getColorblindFilter() {
        return getIntClamped(KEY_COLORBLIND_FILTER, 0, 0, 3);
    }

    // Reduce Motion
    public static boolean shouldReduceMotion() {
        return getBooleanSafe(KEY_REDUCE_MOTION, false);
    }

    // ===== HUNGER & REGENERATION =====

    // Regen System (0 = Normal, 1 = Fast, 2 = Slow, 3 = Combat Only, 4 = Out of Combat Only)
    public static int getRegenSystem() {
        return getIntClamped(KEY_REGEN_SYSTEM, 0, 0, 4);
    }

    // Hunger Effect (0 = Normal, 1 = Weakness, 2 = Double Damage, 3 = Instant Death)
    public static int getHungerEffect() {
        return getIntClamped(KEY_HUNGER_EFFECT, 0, 0, 3);
    }

    // Food Restoration (0.5x - 2.0x)
    public static float getFoodRestoration() {
        return getFloatClamped(KEY_FOOD_RESTORATION, 1.0f, 0.5f, 2.0f);
    }

    // ===== RESURRECTION =====

    // Resurrection Mode (0 = Disabled, 1 = Normal, 2 = Guaranteed, 3 = Limited 3x)
    public static int getResurrectionMode() {
        return getIntClamped(KEY_RESURRECTION_MODE, 1, 0, 3);
    }

    // Full HP on Resurrect
    public static boolean shouldFullHPResurrect() {
        return getBooleanSafe(KEY_FULL_HP_RESURRECT, false);
    }

    // Death Penalty (0 = None, 1 = Equipment, 2 = Gold, 3 = Experience)
    public static int getDeathPenalty() {
        return getIntClamped(KEY_DEATH_PENALTY, 0, 0, 3);
    }

    // ===== RANDOMIZATION GETTERS =====

    // Random Hero Class
    public static boolean isRandomHeroClassEnabled() {
        return getBooleanSafe(KEY_RANDOM_CLASS, false);
    }

    // Random Equipment
    public static boolean isRandomEquipmentEnabled() {
        return getBooleanSafe(KEY_RANDOM_EQUIPMENT, false);
    }

    // Random Talents
    public static boolean isRandomTalentsEnabled() {
        return getBooleanSafe(KEY_RANDOM_TALENTS, false);
    }

    // Random Hero Stats
    public static boolean isRandomHeroStatsEnabled() {
        return getBooleanSafe(KEY_RANDOM_HERO_STATS, false);
    }

    // Hero Stats Randomization Intensity (0.5 to 2.0)
    public static float getHeroStatsIntensity() {
        return getFloatClamped(KEY_HERO_STATS_INTENSITY, 1.0f, 0.5f, 2.0f);
    }

    // Random Enemy Spawns
    public static boolean isRandomEnemiesEnabled() {
        return getBooleanSafe(KEY_RANDOM_ENEMIES, false);
    }

    // Random Bosses
    public static boolean isRandomBossesEnabled() {
        return getBooleanSafe(KEY_RANDOM_BOSSES, false);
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

    // ===== QUALITY OF LIFE GETTERS =====

    public static boolean isAutoEquipEnabled() {
        return getBooleanSafe(KEY_AUTO_EQUIP, false);
    }

    public static boolean isAutoDewEnabled() {
        return getBooleanSafe(KEY_AUTO_DEW, false);
    }

    public static boolean isQuickslotRefillEnabled() {
        return getBooleanSafe(KEY_QUICKSLOT_REFILL, false);
    }

    public static boolean isDangerIndicatorsEnabled() {
        return getBooleanSafe(KEY_DANGER_INDICATORS, false);
    }

    // ===== UTILITY METHODS =====

    /**
     * Check if any challenge mode is active
     */
    public static boolean isAnyChallengeActive() {
        return getBooleanSafe(KEY_IRONMAN_MODE, false) ||
               getBooleanSafe(KEY_NO_SAVE_MODE, false) ||
               getIntClamped(KEY_TIME_TRIAL, 0, 0, Integer.MAX_VALUE) > 0 ||
               getIntClamped(KEY_TURN_LIMIT, 0, 0, Integer.MAX_VALUE) > 0 ||
               getBooleanSafe(KEY_PACIFIST_CHALLENGE, false) ||
               getBooleanSafe(KEY_NO_UPGRADES, false) ||
               getBooleanSafe(KEY_ONE_HP, false) ||
               getIntClamped(KEY_NO_ITEMS, 0, 0, Integer.MAX_VALUE) > 0 ||
               getBooleanSafe(KEY_PERMABLIND, false);
    }

    /**
     * Check if any randomization is active
     */
    public static boolean isAnyRandomizationActive() {
        return getBooleanSafe(KEY_RANDOM_CLASS, false) ||
               getBooleanSafe(KEY_RANDOM_EQUIPMENT, false) ||
               getBooleanSafe(KEY_RANDOM_TALENTS, false) ||
               getBooleanSafe(KEY_RANDOM_ENEMIES, false) ||
               getBooleanSafe(KEY_RANDOM_BOSSES, false) ||
               getBooleanSafe(KEY_RANDOM_DROPS, false);
    }

    /**
     * Reset all customizer settings to defaults
     */
    public static void resetAllSettings() {
        // ===== MECHANICS =====
        // Combat
        SPDSettings.put(KEY_FRIENDLY_FIRE, false);
        SPDSettings.put(KEY_CRIT_SYSTEM, 1);
        SPDSettings.put(KEY_STEALTH_MULTIPLIER, 1.5f);
        SPDSettings.put(KEY_KNOCKBACK_STRENGTH, 1.0f);

        // Progression
        SPDSettings.put(KEY_XP_CURVE, 1);
        SPDSettings.put(KEY_TALENT_BONUS, 0);
        SPDSettings.put(KEY_STRENGTH_CAP, 20);

        // Death & Resurrection
        SPDSettings.put(KEY_RESURRECTION_MODE, 1);
        SPDSettings.put(KEY_FULL_HP_RESURRECT, false);
        SPDSettings.put(KEY_DEATH_PENALTY, 0);

        // Hunger & Regeneration
        SPDSettings.put(KEY_REGEN_SYSTEM, 0);
        SPDSettings.put(KEY_HUNGER_EFFECT, 0);
        SPDSettings.put(KEY_FOOD_RESTORATION, 1.0f);

        // Quality of Life
        SPDSettings.put(KEY_AUTO_PICKUP, 0);
        SPDSettings.put(KEY_AUTO_EQUIP, false);
        SPDSettings.put(KEY_AUTO_DEW, false);
        SPDSettings.put(KEY_QUICKSLOT_REFILL, false);

        // Interface
        SPDSettings.put(KEY_ENEMY_HEALTH_BARS, 0);
        SPDSettings.put(KEY_DANGER_INDICATORS, false);
        SPDSettings.put(KEY_PATHFIND_WARNING, false);
        SPDSettings.put(KEY_EXAMINE_TOGGLE, false);

        // Time Controls
        SPDSettings.put(KEY_TURN_TIMER_DISPLAY, false);
        SPDSettings.put(KEY_PAUSE_BEFORE_ENEMY, false);
        SPDSettings.put(KEY_ANIMATION_SPEED, 1.0f);

        // Challenge Variants
        SPDSettings.put(KEY_IRONMAN_MODE, false);
        SPDSettings.put(KEY_NO_SAVE_MODE, false);
        SPDSettings.put(KEY_TIME_TRIAL, 0);
        SPDSettings.put(KEY_TURN_LIMIT, 0);
        SPDSettings.put(KEY_PACIFIST_CHALLENGE, false);
        SPDSettings.put(KEY_NO_UPGRADES, false);
        SPDSettings.put(KEY_ONE_HP, false);
        SPDSettings.put(KEY_NO_ITEMS, 0);
        SPDSettings.put(KEY_PERMABLIND, false);

        // ===== RANDOMIZATION =====
        // Hero Randomization
        SPDSettings.put(KEY_RANDOM_CLASS, false);
        SPDSettings.put(KEY_RANDOM_EQUIPMENT, false);
        SPDSettings.put(KEY_RANDOM_TALENTS, false);
        SPDSettings.put(KEY_RANDOM_HERO_STATS, false);
        SPDSettings.put(KEY_HERO_STATS_INTENSITY, 1.0f);

        // Dungeon Randomization
        SPDSettings.put(KEY_RANDOM_THEMES, false);
        SPDSettings.put(KEY_RANDOM_ENEMIES, false);
        SPDSettings.put(KEY_RANDOM_BOSSES, false);
        SPDSettings.put(KEY_RANDOM_LEVEL_SIZE, false);

        // Item Randomization
        SPDSettings.put(KEY_RANDOM_DROPS, false);
        SPDSettings.put(KEY_RANDOM_ENCHANTS, false);
        SPDSettings.put(KEY_RANDOM_CONSUMABLES, false);
        SPDSettings.put(KEY_SHUFFLE_ARTIFACTS, false);

        // Mechanical Randomization
        SPDSettings.put(KEY_RANDOM_HUNGER, false);
        SPDSettings.put(KEY_SURPRISE_EVENTS, false);
        SPDSettings.put(KEY_LOCK_SEED, false);

        // ===== PERFORMANCE =====
        // Graphics Performance
        SPDSettings.put(KEY_PARTICLE_EFFECTS, 2);
        SPDSettings.put(KEY_LIGHTING_QUALITY, 2);
        SPDSettings.put(KEY_SCREEN_SHAKE, true);
        SPDSettings.put(KEY_BLUR_EFFECT, true);
        SPDSettings.put(KEY_BLOOM_EFFECT, true);
        SPDSettings.put(KEY_FIRE_ANIMATION, true);
        SPDSettings.put(KEY_WATER_RIPPLES, true);

        // Rendering Optimization
        SPDSettings.put(KEY_FPS_CAP, 60);
        SPDSettings.put(KEY_VSYNC, true);
        SPDSettings.put(KEY_OFFSCREEN_CULLING, true);
        SPDSettings.put(KEY_SPRITE_BATCHING, true);
        SPDSettings.put(KEY_POST_PROCESSING, true);
        SPDSettings.put(KEY_ANTIALIASING, true);

        // Memory Management
        SPDSettings.put(KEY_SPRITE_CACHE, 2);
        SPDSettings.put(KEY_ENEMY_SPRITE_QUALITY, 2);
        SPDSettings.put(KEY_PRELOAD_ASSETS, false);
        SPDSettings.put(KEY_GC_MODE, 0);
        SPDSettings.put(KEY_LEVEL_UNLOAD, true);
        SPDSettings.put(KEY_CLEAR_CACHE_FLOOR, true);

        // Audio
        SPDSettings.put(KEY_SOUND_CHANNELS, 32);
        SPDSettings.put(KEY_AUDIO_SAMPLE_RATE, 44100);

        // Debug
        SPDSettings.put(KEY_SHOW_FPS, false);
        SPDSettings.put(KEY_SHOW_MEMORY, false);
        SPDSettings.put(KEY_PERF_LOGGING, false);

        // ===== VISUAL QUALITY =====
        // Display Quality
        SPDSettings.put(KEY_RESOLUTION_SCALE, 1.0f);
        SPDSettings.put(KEY_UI_SCALE, 1.0f);
        SPDSettings.put(KEY_PIXEL_PERFECT, false);

        // Color & Contrast
        SPDSettings.put(KEY_CONTRAST, 0.0f);
        SPDSettings.put(KEY_SATURATION, 1.0f);
        SPDSettings.put(KEY_BRIGHTNESS, 0.0f);
        SPDSettings.put(KEY_GAMMA, 1.0f);

        // Visual Clarity
        SPDSettings.put(KEY_EDGE_SHARPENING, 0.0f);
        SPDSettings.put(KEY_CHROMATIC_ABERRATION, 0.0f);

        // Ambient Effects
        SPDSettings.put(KEY_FLASH_INTENSITY, 1.0f);
        SPDSettings.put(KEY_VIGNETTE, 0.0f);
        SPDSettings.put(KEY_SCANLINES, 0.0f);

        // Accessibility
        SPDSettings.put(KEY_HIGH_CONTRAST, false);
        SPDSettings.put(KEY_COLORBLIND_FILTER, 0);
        SPDSettings.put(KEY_REDUCE_MOTION, false);
    }
}
