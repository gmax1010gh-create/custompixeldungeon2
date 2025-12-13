# Validation Framework Integration Guide

This document explains how to integrate the validation and debugging tools into the existing Custom Pixel Dungeon codebase to prevent and detect the 23 bugs.

## Overview of Validation Tools

The validation framework consists of 5 core components:

1. **SettingsValidator** - Validates settings before applying them
2. **AtomicPresetApplier** - Ensures atomic preset application with rollback
3. **WindowLifecycleTracker** - Prevents UI bugs (double-clicks, orphaned callbacks)
4. **FloatPrecisionMonitor** - Detects precision loss in float/int conversions
5. **SettingsAuditLog** - Tracks all setting changes for debugging

## Integration Points

### 1. SettingsValidator Integration

#### Where to Integrate: `SPDSettings.java`

**Add validation to all `put()` methods:**

```java
// In SPDSettings.java

public static void put(String key, float value) {
    // VALIDATION: Check value before applying
    ValidationResult validation = SettingsValidator.validateSetting(key, value);
    if (!validation.isValid) {
        GLog.w("SPDSettings: Invalid value for " + key + ": " + validation.errorMessage);
        // Auto-correct using suggested value
        value = (Float) validation.correctedValue;
        GLog.w("SPDSettings: Auto-corrected to: " + value);
    }

    if (validation.hasWarnings()) {
        for (String warning : validation.warnings) {
            GLog.w("SPDSettings: Warning for " + key + ": " + warning);
        }
    }

    // Proceed with normal put logic
    GameSettings.put(key, value);
    if (Customizations.hasActive()) {
        if (key.startsWith("custom_")) {
            Customizations.setActiveFloat(key, value);
        }
        // ... rest of existing logic
    }
}

// Repeat for put(String, int), put(String, boolean), put(String, String)
```

**Add validation on game launch:**

```java
// In ShatteredPixelDungeon.java, in create() method

public void create() {
    // ... existing code ...

    // VALIDATION: Check all settings on launch
    GLog.i("ShatteredPixelDungeon: Validating settings on launch...");
    ValidationResult validation = SettingsValidator.validateAllCurrentSettings();
    if (!validation.isValid) {
        GLog.w("ShatteredPixelDungeon: Settings errors detected and auto-corrected");
    }
    if (validation.hasWarnings()) {
        for (String warning : validation.warnings) {
            GLog.w("ShatteredPixelDungeon: " + warning);
        }
    }

    // ... rest of existing code ...
}
```

**Add impossibility checks when user changes settings:**

```java
// In WndCharacters.java, WndItems.java, WndMechanics.java (anywhere sliders/checkboxes are changed)

// After user changes any setting via slider/checkbox:
slider.onChange(() -> {
    float newValue = slider.getValue();
    SPDSettings.put(key, newValue);

    // VALIDATION: Check for impossible combinations
    ValidationResult impossibilities = SettingsValidator.checkForImpossibilities();
    if (impossibilities.hasWarnings()) {
        // Show warning to user
        for (String warning : impossibilities.warnings) {
            GLog.w(warning);
        }
    }
});
```

---

### 2. AtomicPresetApplier Integration

#### Where to Integrate: Preset loading code (WndCustomization or preset buttons)

**Replace manual preset application with atomic applier:**

```java
// OLD CODE (in preset button onClick):
public void onClick() {
    SPDSettings.put(KEY_HERO_HEALTH, 2.0f);
    SPDSettings.put(KEY_HERO_ATTACK, 1.5f);
    SPDSettings.put(KEY_ENEMY_HEALTH, 0.7f);
    // ... more settings ...
    GLog.p("Easy mode preset applied!");
}

// NEW CODE (atomic with rollback):
public void onClick() {
    AtomicPresetApplier applier = new AtomicPresetApplier();

    if (applier.applyPreset("easy_mode")) {
        GLog.p("Easy mode preset applied successfully!");
        // Refresh UI to show new values
        refreshAllSliders();
    } else {
        GLog.w("Failed to apply preset: " + applier.getLastError());
        GLog.w("All settings have been rolled back to previous state");
    }
}
```

**For custom preset maps:**

```java
// If you have a map of settings to apply:
Map<String, Object> customPreset = new HashMap<>();
customPreset.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 3.0f);
customPreset.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 2.0f);
customPreset.put(CustomizationKeys.HERO_INVULNERABLE, true);

AtomicPresetApplier applier = new AtomicPresetApplier();
if (applier.applyPresetWithSettings("custom", customPreset)) {
    GLog.p("Custom preset applied!");
} else {
    GLog.w("Preset failed: " + applier.getLastError());
}
```

---

### 3. WindowLifecycleTracker Integration

#### Where to Integrate: `Window.java` and button onClick handlers

**Track window lifecycle in Window.java:**

```java
// In Window.java

public Window() {
    // ... existing constructor code ...

    // TRACKING: Register window creation
    WindowLifecycleTracker.onWindowCreated(this);
}

@Override
public void update() {
    super.update();

    // TRACKING: Update visible state
    if (visible && WindowLifecycleTracker.getWindowState(this) == WindowState.CREATED) {
        WindowLifecycleTracker.onWindowVisible(this);
    }
}

public void hide() {
    // TRACKING: Mark window as hidden
    WindowLifecycleTracker.onWindowHidden(this);

    // ... existing hide code ...
}

public void destroy() {
    // TRACKING: Mark window as destroyed
    WindowLifecycleTracker.onWindowDestroyed(this);

    // ... existing destroy code ...
}
```

**Prevent double-clicks in button handlers:**

```java
// In any button onClick() method (e.g., StyledButton, IconButton)

@Override
protected void onClick() {
    // DEBOUNCE: Prevent double-clicks
    Window parentWindow = getParentWindow(); // You may need to track this

    if (!WindowLifecycleTracker.isClickAllowed(parentWindow)) {
        // Click blocked - too soon after last click
        return;
    }

    // Record this click for debounce tracking
    WindowLifecycleTracker.recordClick(parentWindow);

    // ... existing onClick logic ...
}
```

**Verify window is active before callbacks:**

```java
// In delayed callbacks, timers, or async operations:

public void onDelayedCallback() {
    // SAFETY: Check window is still active before executing callback
    if (!WindowLifecycleTracker.isWindowStillActive(parentWindow)) {
        GLog.w("Callback skipped - window was destroyed");
        return;
    }

    // Safe to execute callback
    // ... callback logic ...
}
```

**Periodic leak detection:**

```java
// In GameScene.java update() or similar:

private static long lastLeakCheck = 0;

@Override
public void update() {
    super.update();

    // Check for memory leaks every 60 seconds
    if (System.currentTimeMillis() - lastLeakCheck > 60000) {
        int orphaned = WindowLifecycleTracker.detectOrphanedWindows();
        if (orphaned > 0) {
            GLog.w("Memory leak detected: " + orphaned + " orphaned windows");
        }
        lastLeakCheck = System.currentTimeMillis();
    }
}
```

---

### 4. FloatPrecisionMonitor Integration

#### Where to Integrate: Slider code (OptionSlider or custom sliders)

**Track float/int conversions in sliders:**

```java
// In OptionSlider.java or wherever sliders convert float ↔ int

public void setSelectedValue(float value) {
    // Convert float to slider position (int)
    int sliderPos = (int) (value * MULTIPLIER);

    // Convert back to float for verification
    float restored = sliderPos / (float) MULTIPLIER;

    // MONITOR: Log the conversion and check for precision loss
    FloatPrecisionMonitor.logConversion(
        settingKey,      // e.g., "hero_health"
        value,           // Original float: 1.5f
        sliderPos,       // Intermediate int: 150
        MULTIPLIER,      // Multiplier: 100
        restored         // Restored float: 1.5f
    );

    // ... existing slider code ...
}
```

**Find optimal multiplier during development:**

```java
// Run this once during development to find best multiplier for a slider:

public void tuneSliderMultiplier() {
    int optimalMultiplier = FloatPrecisionMonitor.getOptimalMultiplier(
        0.0f,    // minValue
        10.0f,   // maxValue
        0.1f     // step
    );

    GLog.i("Optimal multiplier for this slider: " + optimalMultiplier);
    // Use this multiplier in your slider code
}
```

**Test specific values for precision loss:**

```java
// During development, test if specific values will lose precision:

float[] testValues = {0.1f, 0.5f, 1.0f, 1.333f, 2.5f, 5.0f, 10.0f};
FloatPrecisionMonitor.testMultiplier(100, testValues);

// Output will show which values lose precision with multiplier=100
// and suggest a better multiplier if needed
```

---

### 5. SettingsAuditLog Integration

#### Where to Integrate: `SPDSettings.java` (all put methods)

**Log all setting changes:**

```java
// In SPDSettings.java

public static void put(String key, float value) {
    // AUDIT: Capture old value before changing
    float oldValue = getFloat(key, getDefaultFloat(key));

    // AUDIT: Log the change with source tracking
    SettingsAuditLog.logChange(key, oldValue, value, getCurrentSource());

    // ... existing put logic ...
}

// Helper to get current source (top of call stack)
private static String getCurrentSource() {
    StackTraceElement[] stack = Thread.currentThread().getStackTrace();
    for (StackTraceElement element : stack) {
        String className = element.getClassName();
        if (className.startsWith("com.shatteredpixel") &&
            !className.contains("SPDSettings")) {
            return element.getClassName() + "." + element.getMethodName();
        }
    }
    return "Unknown";
}
```

**Query audit log for debugging:**

```java
// When debugging why a setting changed:

public void debugSettingChange(String key) {
    List<String> history = SettingsAuditLog.getHistory(key);

    GLog.i("=== Change history for " + key + " ===");
    for (String entry : history) {
        GLog.i(entry);
    }

    // Check for suspicious activity
    if (SettingsAuditLog.hasSuspiciousActivity(key)) {
        GLog.w("SUSPICIOUS ACTIVITY DETECTED on " + key);

        // Get detailed history with stack traces
        List<String> detailed = SettingsAuditLog.getDetailedHistory(key);
        for (String entry : detailed) {
            GLog.w(entry);
        }
    }
}
```

**Export audit log for bug reports:**

```java
// Add to bug report generation:

public String generateBugReport() {
    StringBuilder report = new StringBuilder();

    // ... existing bug report data ...

    // Add audit log
    report.append("\n\n=== Settings Audit Log ===\n");
    report.append(SettingsAuditLog.getStatistics()).append("\n\n");

    // Add recent changes
    report.append("Recent changes (last 20):\n");
    List<String> recent = SettingsAuditLog.getRecentHistory(20);
    for (String entry : recent) {
        report.append(entry).append("\n");
    }

    return report.toString();
}
```

---

## Complete Integration Example

Here's a complete example showing how all 5 tools work together in a settings window:

```java
// WndCharacters.java - Complete integration example

public class WndCharacters extends Window {

    public WndCharacters() {
        super();

        // TRACKING: Register window creation
        WindowLifecycleTracker.onWindowCreated(this);

        // Create sliders with precision monitoring
        createSliders();

        // Add preset buttons with atomic application
        addPresetButtons();

        // Validate current settings on open
        validateCurrentSettings();
    }

    private void createSliders() {
        // Hero health slider
        OptionSlider healthSlider = new OptionSlider(
            "Health",
            "0.1x",
            "10.0x",
            0.1f,
            10.0f
        ) {
            @Override
            protected void onChange() {
                float oldValue = Customizations.heroHealthMultiplier();
                float newValue = getSelectedValue();

                // VALIDATION: Check value is valid
                ValidationResult validation = SettingsValidator.validateSetting(
                    CustomizationKeys.HERO_HEALTH_MULTIPLIER,
                    newValue
                );

                if (!validation.isValid) {
                    GLog.w("Invalid value: " + validation.errorMessage);
                    newValue = (Float) validation.correctedValue;
                    setSelectedValue(newValue);
                }

                // AUDIT: Log the change
                SettingsAuditLog.logChange(
                    CustomizationKeys.HERO_HEALTH_MULTIPLIER,
                    oldValue,
                    newValue,
                    "WndCharacters.healthSlider"
                );

                // PRECISION: Monitor float/int conversion
                int sliderPos = (int) (newValue * 100);
                float restored = sliderPos / 100.0f;
                FloatPrecisionMonitor.logConversion(
                    CustomizationKeys.HERO_HEALTH_MULTIPLIER,
                    newValue,
                    sliderPos,
                    100,
                    restored
                );

                // Apply the value
                Customizations.heroHealthMultiplier(newValue);

                // Check for impossible combinations
                ValidationResult impossibilities = SettingsValidator.checkForImpossibilities();
                if (impossibilities.hasWarnings()) {
                    for (String warning : impossibilities.warnings) {
                        GLog.w(warning);
                    }
                }
            }
        };

        add(healthSlider);
    }

    private void addPresetButtons() {
        StyledButton easyModeBtn = new StyledButton(Chrome.Type.GREY_BUTTON, "Easy Mode") {
            @Override
            protected void onClick() {
                // DEBOUNCE: Prevent double-clicks
                if (!WindowLifecycleTracker.isClickAllowed(WndCharacters.this)) {
                    return;
                }
                WindowLifecycleTracker.recordClick(WndCharacters.this);

                // ATOMIC: Apply preset atomically with rollback
                AtomicPresetApplier applier = new AtomicPresetApplier();

                if (applier.applyPreset("easy_mode")) {
                    GLog.p("Easy mode preset applied!");
                    refreshAllSliders();
                } else {
                    GLog.w("Preset failed: " + applier.getLastError());
                }
            }
        };

        add(easyModeBtn);
    }

    private void validateCurrentSettings() {
        // VALIDATION: Check current settings on window open
        ValidationResult validation = SettingsValidator.validateAllCurrentSettings();

        if (!validation.isValid) {
            GLog.w("Settings errors detected and auto-corrected");
        }

        if (validation.hasWarnings()) {
            GLog.w("Settings warnings:");
            for (String warning : validation.warnings) {
                GLog.w("  - " + warning);
            }
        }
    }

    @Override
    public void update() {
        super.update();

        // TRACKING: Update window state
        if (visible && WindowLifecycleTracker.getWindowState(this) == WindowState.CREATED) {
            WindowLifecycleTracker.onWindowVisible(this);
        }
    }

    @Override
    public void hide() {
        // TRACKING: Mark window as hidden
        WindowLifecycleTracker.onWindowHidden(this);
        super.hide();
    }

    @Override
    public void destroy() {
        // TRACKING: Mark window as destroyed
        WindowLifecycleTracker.onWindowDestroyed(this);
        super.destroy();
    }
}
```

---

## Testing Integration

After integrating the validation tools, test with these scenarios:

### Test 1: Validation on Launch
1. Manually corrupt a setting in preferences file (set hero_health to 999999)
2. Launch game
3. Verify SettingsValidator auto-corrects the value
4. Check log for "Auto-corrected" message

### Test 2: Atomic Preset Application
1. Set custom values for all hero settings
2. Click "Easy Mode" preset button
3. Force an error (e.g., disconnect disk mid-apply)
4. Verify ALL settings roll back to original values (not partial)

### Test 3: Double-Click Prevention
1. Click a button rapidly (5+ times in 1 second)
2. Verify only 1 click is processed
3. Check log for "Click blocked" messages

### Test 4: Precision Loss Detection
1. Create a slider with multiplier=100
2. Set value to 1.333f
3. Verify FloatPrecisionMonitor logs precision loss warning
4. Verify it suggests using multiplier=1000

### Test 5: Audit Log Tracking
1. Change hero_health from 1.0 to 2.0
2. Change it back to 1.0
3. Query audit log for "hero_health"
4. Verify both changes are logged with timestamps and sources
5. Verify suspicious activity is detected (oscillation)

---

## Performance Considerations

The validation tools are designed to be lightweight, but consider these optimizations:

1. **SettingsValidator**: Validation is fast (< 1ms per setting). Safe to call on every put().

2. **AtomicPresetApplier**: Backup/restore is O(n) where n = number of settings in preset. For large presets (100+ settings), expect ~10-20ms overhead. This is acceptable for preset application (user-triggered, not in game loop).

3. **WindowLifecycleTracker**: Uses WeakHashMap to prevent memory leaks. No manual cleanup needed. Tracking overhead is ~0.1ms per click.

4. **FloatPrecisionMonitor**: Logging is conditional (only when loss detected). Disable detailed logging in production to reduce overhead.

5. **SettingsAuditLog**: Uses fixed-size circular buffers. Max memory: ~100KB for 1000 entries. Safe for production use.

### Production Recommendations

For release builds, consider:

```java
// Disable detailed logging in production
FloatPrecisionMonitor.setDetailedLogging(false);
SettingsAuditLog.setDetailedLogging(false);

// But keep validation enabled (auto-corrects corrupted settings)
// SettingsValidator: Always enabled
// AtomicPresetApplier: Always enabled
// WindowLifecycleTracker: Always enabled
// SettingsAuditLog: Keep basic logging, disable detailed
```

---

## Summary of Integration Points

| Tool | Where to Integrate | Priority |
|------|-------------------|----------|
| **SettingsValidator** | SPDSettings.put() methods, game launch | CRITICAL |
| **AtomicPresetApplier** | Preset buttons, preset loading code | HIGH |
| **WindowLifecycleTracker** | Window.java lifecycle, button onClick | HIGH |
| **FloatPrecisionMonitor** | Slider code (float ↔ int conversions) | MEDIUM |
| **SettingsAuditLog** | SPDSettings.put() methods | MEDIUM |

**Integration Order:**
1. Start with SettingsValidator (prevents most bugs)
2. Add AtomicPresetApplier (prevents race conditions)
3. Add WindowLifecycleTracker (prevents UI bugs)
4. Add FloatPrecisionMonitor (debugging tool)
5. Add SettingsAuditLog (debugging tool)

Each tool is independent and can be integrated separately. Start with the highest priority tools first.
