package com.shatteredpixel.shatteredpixeldungeon.windows;

/**
 * Shared callback interfaces for customizer windows.
 * Used by WndMechanics, WndPerformance, and WndVisuals.
 */
public class Callbacks {

    public interface IntCallback {
        void call(int value);
    }

    public interface BoolCallback {
        void call(boolean value);
    }

    public interface FloatCallback {
        void call(float value);
    }
}
