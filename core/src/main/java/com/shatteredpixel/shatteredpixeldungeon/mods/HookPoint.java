package com.shatteredpixel.shatteredpixeldungeon.mods;

/**
 * Enum of all game event points where mods can register hooks.
 * Each hook point corresponds to a specific game event where Lua code can be executed.
 */
public enum HookPoint {
    // Hero lifecycle
    HERO_LEVEL_UP("Before hero levels up"),
    HERO_LEVEL_UP_POST("After hero levels up"),
    HERO_TAKE_DAMAGE("Before hero takes damage"),
    HERO_TAKE_DAMAGE_POST("After hero takes damage"),
    HERO_DEATH("When hero dies"),
    HERO_ATTACK("Before hero attacks"),
    HERO_ATTACK_POST("After hero attacks"),
    HERO_USE_ITEM("Before hero uses item"),
    HERO_EQUIP_ITEM("Before hero equips item"),
    HERO_SPEND_TURN("At end of hero turn"),

    // Mob lifecycle
    MOB_SPAWN("When mob is placed in level"),
    MOB_TAKE_DAMAGE("Before mob takes damage"),
    MOB_DEATH("When mob dies"),
    MOB_ATTACK("Before mob attacks"),
    MOB_AI_STEP("During mob AI processing"),

    // Item events
    ITEM_DROP("When item is generated as drop"),
    ITEM_PICKUP("When item is picked up"),
    ITEM_IDENTIFY("When item is identified"),
    ITEM_UPGRADE("When item is upgraded"),
    ITEM_DEGRADE("When item degrades"),

    // Level events
    LEVEL_GENERATE("Before level is generated"),
    LEVEL_GENERATE_POST("After level is generated"),
    LEVEL_ENTER("Hero enters new level"),
    LEVEL_EXIT("Hero exits level"),

    // Combat calculations
    DAMAGE_CALCULATE("Modify damage calculation"),
    ACCURACY_CALCULATE("Modify hit chance"),
    EVASION_CALCULATE("Modify evasion chance"),

    // Game flow
    GAME_START("New game begins"),
    GAME_LOAD("Game is loaded from save"),
    GAME_SAVE("Game is being saved"),
    DEPTH_CHANGE("Hero changes depth"),
    BOSS_DEFEATED("Boss is killed"),
    GAME_WIN("Hero completes game"),

    // UI events
    UI_OPEN_WINDOW("Before window opens"),
    UI_CLOSE_WINDOW("Before window closes"),

    // Custom run integration
    CUSTOM_RUN_START("Custom run begins"),
    CUSTOM_RUN_END("Custom run ends");

    private final String description;

    HookPoint(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
