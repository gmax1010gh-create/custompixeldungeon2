# UI Accessibility Guidelines

Shattered Pixel Dungeon is committed to WCAG 2.1 Level AAA accessibility compliance. This document provides guidelines for developing accessible UI components.

---

## Touch Target Sizing (WCAG 2.1 Success Criterion 2.5.5)

### The Standard

**Minimum touch target size: 44×44 CSS pixels on touch-enabled devices**

Reference: https://www.w3.org/WAI/WCAG21/Understanding/target-size.html

### Why It Matters

- **5-10% tap miss rate** with 18px buttons on mobile
- **Uncomfortable thumb tapping** - users must use fingertip instead
- **Accessibility requirement** for users with motor impairments
- **UX improvement** - fewer accidental taps, faster interaction

### Platform-Specific Sizing

#### Mobile (iOS/Android)
```
MINIMUM: 44px height for all interactive elements
         (buttons, checkboxes, sliders, dropdowns, etc.)

Recommended: 48px (Material Design standard)
Acceptable: 44px (WCAG AAA minimum, iOS HIG minimum)
```

#### Desktop (Windows/Mac/Linux)
```
No touch target minimum (mouse is precise)
Optimized for information density:

- Buttons: 18px
- Checkboxes: 16px
- Sliders: 18px
- Dropdowns: 18px
```

---

## Implementation Pattern

### Use AccessibilityConstants Utility

**File:** `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/ui/AccessibilityConstants.java`

The utility class provides platform-aware sizing methods:

```java
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;

// In your window class:
class WndMySettings extends Window {
    private void createButtons() {
        // Get platform-aware height
        int buttonHeight = AccessibilityConstants.getButtonHeight();

        // Create button with responsive sizing
        RedButton saveBtn = new RedButton("Save");
        saveBtn.setRect(x, y, width, buttonHeight);
        add(saveBtn);

        // Text size also scales
        int textSize = AccessibilityConstants.getButtonTextSize();
        // Use in text rendering if needed
    }
}
```

### Direct Usage (Without Utility)

If you can't use the utility class for some reason, manually detect platform:

```java
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Application.ApplicationType;

// At the point where you set button size:
ApplicationType appType = Gdx.app.getType();
int buttonHeight = 18; // Default desktop

if (appType == ApplicationType.Android || appType == ApplicationType.iOS) {
    buttonHeight = 44;  // WCAG 2.1 AAA compliant on mobile
}

button.setRect(x, y, width, buttonHeight);
```

### Pattern Examples by Component Type

#### Buttons (RedButton, StyledButton, etc.)

```java
// INCORRECT - Hardcoded height, fails WCAG on mobile:
RedButton btn = new RedButton("Click Me", 8);
btn.setRect(10, 20, 100, 18);  // ❌ 18px fails on mobile

// CORRECT - Platform-aware:
RedButton btn = new RedButton("Click Me", AccessibilityConstants.getButtonTextSize());
btn.setRect(10, 20, 100, AccessibilityConstants.getButtonHeight());  // ✅ WCAG compliant
```

#### Checkboxes

```java
// INCORRECT:
CheckBox cb = new CheckBox("Option");
cb.setRect(10, 20, 100, 16);  // ❌ Too small on mobile

// CORRECT:
CheckBox cb = new CheckBox("Option");
cb.setRect(10, 20, 100, AccessibilityConstants.getCheckBoxHeight());  // ✅ Mobile: 44px, Desktop: 16px
```

#### Sliders

```java
// INCORRECT:
OptionSlider slider = new OptionSlider(/* params */);
slider.setRect(10, 20, 100, 18);  // ❌ Thumb target too small on mobile

// CORRECT:
OptionSlider slider = new OptionSlider(/* params */);
slider.setRect(10, 20, 100, AccessibilityConstants.getSliderHeight());  // ✅ 44px on mobile
```

#### Dropdowns

```java
// INCORRECT:
dropdown.setRect(x, y, width, 18);  // ❌ Fails on mobile

// CORRECT:
dropdown.setRect(x, y, width, AccessibilityConstants.getDropDownHeight());  // ✅ WCAG compliant
```

#### Info Icons/Buttons

```java
// For small informational icons/buttons (less critical):
int size = AccessibilityConstants.getInfoIconSize();
// Mobile: 44x44 (touch target compliant)
// Desktop: 20x20 (compact)
```

---

## Spacing & Layout

### Minimum Spacing Between Buttons

**WCAG Recommendation:** 8px minimum between interactive targets

**Our Standard:** 6px (acceptable for carefully designed layouts)

```java
// Bad - no spacing:
button1.setRect(10, 20, 100, 44);
button2.setRect(110, 20, 100, 44);  // ❌ No gap

// Good - 6px spacing:
button1.setRect(10, 20, 100, 44);
button2.setRect(116, 20, 100, 44);  // ✅ 6px gap
```

### Layout on Mobile

When buttons are 44px tall, layouts may need adjustment:

```
Desktop Layout (18px buttons):
┌──────────────────────────┐
│ [Button] [Button] [Button] │  ← 3 buttons per row
│ [Button] [Button] [Button] │
└──────────────────────────┘
Total: ~60px height

Mobile Layout (44px buttons):
┌──────────────────────────┐
│ [Button]                 │  ← 1 button per row (usually)
│ [Button]                 │
│ [Button]                 │
│ [Button]                 │
│ [Button]                 │
│ [Button]                 │
└──────────────────────────┘
```

**Solution:** Use ScrollPane for overflow (already done in most windows)

```java
// Window with many controls
ScrollPane sp = new ScrollPane(content);
sp.setRect(x, y, width, height);
add(sp);

// Inside content, use 44px buttons - ScrollPane handles scrolling
RedButton btn = new RedButton("Option");
btn.setRect(0, offsetY, contentWidth, AccessibilityConstants.getButtonHeight());
offsetY += AccessibilityConstants.getButtonHeight() + SPACING;
```

---

## Testing & Validation

### Desktop Testing

```
[ ] Run game: ./gradlew desktop:debug
[ ] Navigate to Settings windows (Audio, Visuals, Mechanics, etc.)
[ ] Verify buttons are 18px tall (compact)
[ ] Verify mouse clicks work precisely
[ ] Check no layout overflow on 1366x768 screen
[ ] Check no layout overflow on 1920x1080 screen
```

### Mobile Testing (Android)

```
[ ] Build APK: ./gradlew android:assembleDebug
[ ] Install on Android device: adb install android/build/outputs/apk/debug/android-debug.apk
[ ] Navigate to Settings windows
[ ] Verify buttons are 44px tall
[ ] Test tap accuracy - tap each button 5 times
[ ] Verify no accidental adjacent button taps
[ ] Test on portrait and landscape orientations
[ ] Test on small phone (~5 inches) AND tablet (~10 inches)
```

### iOS Testing (if available)

```
[ ] Build iOS app: ./gradlew ios:build
[ ] Install on iOS device
[ ] Navigate to Settings windows
[ ] Verify buttons are 44px tall
[ ] Test tap accuracy
[ ] Verify safe area insets respected
```

### WCAG 2.1 Compliance Checklist

```
[ ] All interactive targets ≥44×44px on touch devices
[ ] Spacing between targets ≥6px (recommendation: 8px)
[ ] Color contrast ratios meet 4.5:1 for normal text, 7:1 for AAA
[ ] Focus indicators visible for keyboard navigation (desktop)
[ ] Button text legible at touch target size
[ ] No layout overflow on minimum screen sizes
[ ] Works in both portrait and landscape (mobile)
```

---

## Common Issues & Solutions

### Issue 1: Layout Breaks on Mobile

**Problem:** 44px buttons cause vertical overflow on small screens

**Solution:** Use ScrollPane to contain vertical layouts

```java
public class WndMyWindow extends Window {
    public WndMyWindow() {
        ScrollPane sp = new ScrollPane(new Component() {
            // Add buttons here with 44px height
        });
        sp.setRect(0, 0, width, height);
        add(sp);
    }
}
```

### Issue 2: Text Doesn't Fit in Button

**Problem:** Button text overflows 44px wide button

**Solution:** Increase button width or use multi-line text

```java
// Option 1: Wider button
btn.setRect(x, y, 120, getButtonHeight());  // More width

// Option 2: Multi-line text (use RenderedTextBlock)
String label = "Very Long Button\nLabel Here";
btn.setText(label);
```

### Issue 3: Too Much Vertical Space on Desktop

**Problem:** 44px buttons designed for mobile look wasteful on desktop

**Solution:** Confirmed - this is expected and acceptable. The point of mobile first is that mobile comes first. Desktop still gets compact 18px buttons. Platform detection handles this automatically.

### Issue 4: Inconsistent Sizing Across Windows

**Problem:** Some windows use 18px, others use 44px, it looks odd

**Solution:** Use AccessibilityConstants everywhere to ensure consistency

```java
// Old (inconsistent):
btn1.setRect(x1, y, width1, 18);  // WndAudio
btn2.setRect(x2, y, width2, 44);  // WndPerformance

// New (consistent):
btn1.setRect(x1, y, width1, AccessibilityConstants.getButtonHeight());  // 18 desktop, 44 mobile
btn2.setRect(x2, y, width2, AccessibilityConstants.getButtonHeight());  // 18 desktop, 44 mobile
// Both now consistent across all platforms!
```

---

## Component-Specific Guidelines

### RedButton

```java
public class WndExample extends Window {
    private void setupRedButton() {
        RedButton btn = new RedButton("Action", AccessibilityConstants.getButtonTextSize());
        btn.setRect(x, y, width, AccessibilityConstants.getButtonHeight());
        add(btn);
    }
}
```

**Checklist:**
- [ ] Height: `AccessibilityConstants.getButtonHeight()`
- [ ] Text size: `AccessibilityConstants.getButtonTextSize()`
- [ ] Spacing from adjacent buttons: ≥6px

### CheckBox

```java
public class WndExample extends Window {
    private void setupCheckBox() {
        CheckBox cb = new CheckBox("Enable Feature");
        cb.setRect(x, y, width, AccessibilityConstants.getCheckBoxHeight());
        add(cb);
    }
}
```

**Checklist:**
- [ ] Height: `AccessibilityConstants.getCheckBoxHeight()`
- [ ] Touch target: ≥44px on mobile, ≥16px on desktop

### OptionSlider

```java
public class WndExample extends Window {
    private void setupSlider() {
        OptionSlider slider = new OptionSlider(/* params */);
        slider.setRect(x, y, width, AccessibilityConstants.getSliderHeight());
        add(slider);
    }
}
```

**Checklist:**
- [ ] Height: `AccessibilityConstants.getSliderHeight()`
- [ ] Thumb target (implicit): ≥44px on mobile
- [ ] Test thumb can be grabbed on small device

### Dropdown

```java
public class WndExample extends Window {
    private void setupDropDown() {
        dropdown.setRect(x, y, width, AccessibilityConstants.getDropDownHeight());
        add(dropdown);
    }
}
```

**Checklist:**
- [ ] Height: `AccessibilityConstants.getDropDownHeight()`
- [ ] Click target (expand button): ≥44px on mobile

---

## Code Review Checklist

When reviewing UI changes, check:

```
[ ] All interactive elements use AccessibilityConstants sizing
[ ] No hardcoded heights like 16, 18, 20, etc.
[ ] Platform detection (if not using utility class)
[ ] Tested on desktop (1920x1080 minimum)
[ ] Tested on Android phone and tablet (if possible)
[ ] Verified no layout overflow
[ ] Verified spacing between buttons ≥6px
[ ] Text is legible at touch target size
[ ] Scrollable content uses ScrollPane
[ ] No off-screen elements on small screens
```

---

## References

### WCAG 2.1 Standards
- **Success Criterion 2.5.5 - Target Size (AAA)**
  https://www.w3.org/WAI/WCAG21/Understanding/target-size.html
- **WCAG 2.1 Overview**
  https://www.w3.org/WAI/WCAG21/quickref/

### Platform Guidelines
- **iOS Human Interface Guidelines**
  https://developer.apple.com/design/human-interface-guidelines/ios/
- **Material Design 3 (Android)**
  https://material.io/design/

### Accessibility Resources
- **WebAIM Contrast Checker**
  https://webaim.org/resources/contrastchecker/
- **A11ycasts by Google Chrome**
  https://www.youtube.com/playlist?list=PLNYkxOF6rcICWx0C9Xc-RgEzwLvsPccX2r

---

## Questions?

For questions about accessibility standards or implementation:
1. Check this document first
2. Review `AccessibilityConstants.java` for available methods
3. Examine `WndPerformance.java` as a reference implementation
4. Refer to the audit report in parent directory for comprehensive findings

---

*Last Updated: November 2025*
*WCAG 2.1 Level AAA Compliance Target*
