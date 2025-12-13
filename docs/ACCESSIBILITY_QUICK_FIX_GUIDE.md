# Accessibility Quick Fix Guide

Fast reference for applying WCAG 2.1 touch target fixes to window files.

## TL;DR - Copy This Pattern

```java
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;

// In your window class, replace hardcoded heights with:
button.setRect(x, y, width, AccessibilityConstants.getButtonHeight());
checkbox.setRect(x, y, width, AccessibilityConstants.getCheckBoxHeight());
slider.setRect(x, y, width, AccessibilityConstants.getSliderHeight());
dropdown.setRect(x, y, width, AccessibilityConstants.getDropDownHeight());
```

**Result:**
- Desktop: Compact 16-18px (fast clicks with mouse)
- Mobile: 44px minimum (WCAG compliant, comfortable taps)

---

## Step-by-Step Fix Process

### 1. Identify All Hardcoded Heights

Search for `.setRect(` with hardcoded final parameter:

```bash
# Find all setRect calls with numbers (e.g., 18, 16, 20)
grep -n "setRect.*[0-9])" WndMyWindow.java
```

Look for patterns like:
```java
btn.setRect(x, y, width, 18);      // ← Find these
cb.setRect(x, y, width, 16);       // ← Find these
slider.setRect(x, y, width, 18);   // ← Find these
```

### 2. Add Import

```java
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
```

### 3. Replace Hardcoded Values

**Before:**
```java
public class WndAudio extends Window {
    private void setupButton() {
        RedButton btn = new RedButton("Reset", 8);
        btn.setRect(10, 20, 100, 18);  // ❌ Hardcoded height
        add(btn);
    }
}
```

**After:**
```java
public class WndAudio extends Window {
    private void setupButton() {
        RedButton btn = new RedButton("Reset", AccessibilityConstants.getButtonTextSize());
        btn.setRect(10, y, 100, AccessibilityConstants.getButtonHeight());  // ✅ Platform-aware
        add(btn);
    }
}
```

### 4. Test

**Desktop:**
```bash
./gradlew desktop:debug
# Verify buttons are 18px and clickable
```

**Android:**
```bash
./gradlew android:assembleDebug
adb install -r android/build/outputs/apk/debug/android-debug.apk
# Verify buttons are 44px and easy to tap
```

---

## Element-Specific Replacements

### Buttons (RedButton, StyledButton)

| Before | After |
|--------|-------|
| `btn.setRect(x, y, w, 18)` | `btn.setRect(x, y, w, AccessibilityConstants.getButtonHeight())` |
| `btn.setRect(x, y, w, 20)` | `btn.setRect(x, y, w, AccessibilityConstants.getButtonHeight())` |
| `RedButton(label, 8)` | `RedButton(label, AccessibilityConstants.getButtonTextSize())` |

### Checkboxes

| Before | After |
|--------|-------|
| `cb.setRect(x, y, w, 16)` | `cb.setRect(x, y, w, AccessibilityConstants.getCheckBoxHeight())` |
| `cb.setRect(x, y, w, 18)` | `cb.setRect(x, y, w, AccessibilityConstants.getCheckBoxHeight())` |

### Sliders

| Before | After |
|--------|-------|
| `slider.setRect(x, y, w, 18)` | `slider.setRect(x, y, w, AccessibilityConstants.getSliderHeight())` |
| `slider.setRect(x, y, w, 16)` | `slider.setRect(x, y, w, AccessibilityConstants.getSliderHeight())` |

### Dropdowns

| Before | After |
|--------|-------|
| `dd.setRect(x, y, w, 18)` | `dd.setRect(x, y, w, AccessibilityConstants.getDropDownHeight())` |
| `dropdown.setRect(x, y, w, 20)` | `dropdown.setRect(x, y, w, AccessibilityConstants.getDropDownHeight())` |

### Info Icons

| Before | After |
|--------|-------|
| `icon.setSize(20)` | `icon.setSize(AccessibilityConstants.getInfoIconSize())` |
| `btn.setSize(15, 15)` | `int size = AccessibilityConstants.getInfoIconSize(); btn.setSize(size, size)` |

---

## Before & After Examples

### Example 1: WndAudio.java

**BEFORE (Lines 113, 126, 147, 171):**
```java
public class WndAudio extends Window {
    public WndAudio() {
        // ... setup code ...

        CheckBox uiSounds = new CheckBox("UI Sound Effects");
        uiSounds.setRect(x, y, w, 16);  // ❌ 16px - too small on mobile
        add(uiSounds);

        CheckBox mute = new CheckBox("Mute All");
        mute.setRect(x, y+20, w, 16);   // ❌ 16px
        add(mute);

        RedButton reset = new RedButton("Reset to Defaults", 8);
        reset.setRect(x, y+60, w, 18);  // ❌ 18px, text size 8px
        add(reset);
    }
}
```

**AFTER:**
```java
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;

public class WndAudio extends Window {
    public WndAudio() {
        // ... setup code ...

        CheckBox uiSounds = new CheckBox("UI Sound Effects");
        uiSounds.setRect(x, y, w, AccessibilityConstants.getCheckBoxHeight());  // ✅ Platform-aware
        add(uiSounds);

        CheckBox mute = new CheckBox("Mute All");
        mute.setRect(x, y+44, w, AccessibilityConstants.getCheckBoxHeight());  // ✅ Also platform-aware
        add(mute);

        RedButton reset = new RedButton("Reset to Defaults", AccessibilityConstants.getButtonTextSize());
        reset.setRect(x, y+88, w, AccessibilityConstants.getButtonHeight());  // ✅ Height + text size
        add(reset);
    }
}
```

**Results:**
- Desktop: 16px checkboxes, 18px button (compact)
- Mobile: 44px checkboxes, 44px button (WCAG compliant)
- Spacing updated for larger mobile sizes

### Example 2: WndRanking.java (Critical: 15px Bug)

**BEFORE (Line 463):**
```java
infoButton.setRect(x, y, 15, 15);  // ❌ CRITICAL: 15px < 24px WCAG AA minimum!
```

**AFTER:**
```java
int iconSize = AccessibilityConstants.getInfoIconSize();
infoButton.setRect(x, y, iconSize, iconSize);  // ✅ 44px mobile, 20px desktop
```

### Example 3: WndVisuals.java (Partial Fix)

**BEFORE:**
```java
CheckBox autoSeasonal = new CheckBox("Auto-Apply Seasonal");
autoSeasonal.setRect(x, y, w, 16);  // ❌ Hardcoded
```

**AFTER:**
```java
CheckBox autoSeasonal = new CheckBox("Auto-Apply Seasonal");
autoSeasonal.setRect(x, y, w, AccessibilityConstants.getCheckBoxHeight());  // ✅ Platform-aware
```

---

## Critical Files Priority

### Priority 1 - Fix First (Most Used Settings)
1. **WndAudio.java** - Audio settings
2. **WndVisuals.java** - Visual settings
3. **WndMechanics.java** - Game mechanics
4. **WndItems.java** - Item configuration

### Priority 2 - Fix Next (Important Features)
5. **WndRanking.java** - Contains critical 15px bug
6. **WndRandomizations.java** - Dungeon randomization
7. **WndPerformance.java** - **USE AS TEMPLATE** (already compliant!)
8. **WndModMarketplace.java** - Mod management

### Priority 3 - Fix When Time Allows (Secondary)
- All other window files

---

## Validation Checklist

After making fixes, verify:

```
[ ] Import statement added: AccessibilityConstants
[ ] All hardcoded heights replaced with utility calls
[ ] No new hardcoded heights introduced
[ ] Code compiles without errors
[ ] Tested on desktop (buttons 18px or less)
[ ] Tested on Android (buttons 44px)
[ ] No layout overflow
[ ] Text still readable
[ ] All buttons/controls still clickable/tappable
[ ] Spacing between controls ≥6px
```

---

## Common Mistakes to Avoid

### ❌ Mistake 1: Forgetting Import
```java
// This will fail to compile:
btn.setRect(x, y, w, AccessibilityConstants.getButtonHeight());
// Error: AccessibilityConstants cannot be resolved

// Fix: Add import
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
```

### ❌ Mistake 2: Mixing Hardcoded & Dynamic
```java
// Inconsistent - some fixed, some not:
btn1.setRect(x, y, w, AccessibilityConstants.getButtonHeight());  // ✅
btn2.setRect(x, y, w, 18);  // ❌ Still hardcoded!

// Fix: Replace ALL hardcoded values in the same window
```

### ❌ Mistake 3: Wrong Method for Element Type
```java
// Wrong:
checkbox.setRect(x, y, w, AccessibilityConstants.getButtonHeight());  // Using button height!

// Right:
checkbox.setRect(x, y, w, AccessibilityConstants.getCheckBoxHeight());  // Correct method
```

### ❌ Mistake 4: Forgetting Offset Recalculation
```java
// Old code (18px buttons):
btn1.setRect(x, 20, w, 18);
btn2.setRect(x, 40, w, 18);   // y = 20 + 18 + gap(2) = 40 ✓

// After fix (44px buttons on mobile):
btn1.setRect(x, 20, w, 44);
btn2.setRect(x, 40, w, 44);   // ❌ OVERLAPS! y should be 20+44+gap = 70+

// Fix: Recalculate offsets
int h = AccessibilityConstants.getButtonHeight();
btn1.setRect(x, 20, w, h);
btn2.setRect(x, 20+h+6, w, h);  // 6px spacing
```

---

## Quick Test Script

After fixing a window, run this:

```bash
# Desktop test
./gradlew desktop:debug
# In-game: Navigate to the window you just fixed
# Verify buttons are clickable, text readable, no overflow

# Android test
./gradlew android:assembleDebug
adb install -r android/build/outputs/apk/debug/android-debug.apk
# In-game: Navigate to the window you just fixed
# Verify buttons are 44px tall, easy to tap
```

---

## Need Help?

1. **Pattern questions?** See `docs/UI_ACCESSIBILITY_GUIDELINES.md`
2. **Available methods?** See `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/ui/AccessibilityConstants.java`
3. **Working example?** See `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/windows/WndPerformance.java` (already compliant)
4. **Find all issues?** See parent directory `WCAG_COMPLIANCE_AUDIT_REPORT.md`

---

*Last Updated: November 2025*
*WCAG 2.1 Level AAA Compliance*
