/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AboutScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.JournalScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.utils.DeviceCompat;

public class CustomizerScene extends PixelScene {

    @Override
    public void create() {
        super.create();
        try {
            com.shatteredpixel.shatteredpixeldungeon.ui.Button.resetGlobalPress();
        } catch (Throwable ignored) {
        }
        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog
                    .i("CustomizerScene created; theme=" + SPDSettings.theme());
        } catch (Throwable ignored) {
        }

        int w = Camera.main.width;
        int h = Camera.main.height;

        // Use custom background (portrait mobile uses custom title art)
        String bgPath = (!DeviceCompat.isDesktop() && !PixelScene.landscape())
                ? "splashes/customtitle.png"
                : "splashes/custom.png";
        Image bg = new Image(bgPath);
        bg.scale.set(Math.max(w / bg.width, h / bg.height));
        bg.x = (w - bg.width * bg.scale.x) / 2;
        bg.y = (h - bg.height * bg.scale.y) / 2;
        add(bg);

        // Customizer buttons
        int buttonWidth = 120;
        int topY = 30;
        int spacing = 10;
        int totalWidth = 3 * buttonWidth + 2 * spacing;
        int startX = (w - totalWidth) / 2;
        boolean portraitMobile = (!DeviceCompat.isDesktop() && !PixelScene.landscape());
        // Larger button height on mobile for better touch targets
        int buttonHeight = portraitMobile ? 18 : 20;

        // Helper to scan for possible blockers at a coordinate
        java.util.function.BiConsumer<Float, Float> scanBlockers = (px, py) -> {
            try {
                StringBuilder sb = new StringBuilder("[DBG] BlockerScan at " + px + "," + py + ": ");
                int count = 0;
                for (com.watabou.noosa.Gizmo g : new java.util.ArrayList<>(members)) {
                    if (g == null || !g.exists)
                        continue;
                    if (g instanceof com.shatteredpixel.shatteredpixeldungeon.ui.Window) {
                        com.shatteredpixel.shatteredpixeldungeon.ui.Window wdw = (com.shatteredpixel.shatteredpixeldungeon.ui.Window) g;
                        // rough screen bounds check using its camera
                        if (wdw.camera != null) {
                            float gx = wdw.camera.x / wdw.camera.zoom;
                            float gy = wdw.camera.y / wdw.camera.zoom;
                            float gw = wdw.camera.width;
                            float gh = wdw.camera.height;
                            if (px >= gx && px <= gx + gw && py >= gy && py <= gy + gh) {
                                sb.append("Window{" + g.getClass().getSimpleName() + "} ");
                                count++;
                            }
                        }
                    }
                }
                if (count == 0)
                    sb.append("none");
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(sb.toString());
            } catch (Throwable ignored) {
            }
        };

        // Logging button subclass
        class DebugButton extends StyledButton {
            public DebugButton(Chrome.Type t, String label) {
                super(t, label);
            }

            @Override
            protected void onPointerDown() {
                try {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("[DBG] onPointerDown '" + text() + "' theme="
                            + SPDSettings.theme() + " active=" + active + " visible=" + visible);
                } catch (Throwable ignored) {
                }
                super.onPointerDown();
            }

            @Override
            protected void onPointerUp() {
                try {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("[DBG] onPointerUp '" + text() + "'");
                } catch (Throwable ignored) {
                }
                super.onPointerUp();
            }

            @Override
            protected void onClick() {
                try {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog
                            .i("[DBG] onClick '" + text() + "' theme=" + SPDSettings.theme());
                } catch (Throwable ignored) {
                }
                super.onClick();
            }
        }

        DebugButton btnSettings = new DebugButton(Chrome.Type.GREY_BUTTON_TR, "Customizations") {
            @Override
            protected void onPointerDown() {
                super.onPointerDown();
                // Scan blockers at approximate button center
                scanBlockers.accept(x + width() / 2f, y + height() / 2f);
            }

            @Override
            protected void onClick() {
                super.onClick();
                // Navigate to CustomizationScene instead of opening a window
                ShatteredPixelDungeon.switchNoFade(CustomizationScene.class);
            }
        };
        if (portraitMobile) {
            int pw = Math.min(Math.max(160, w - 40), w - 20);
            int px = (w - pw) / 2;
            int py = topY;
            btnSettings.setRect(px, py, pw, buttonHeight);
            topY = py + buttonHeight + spacing;
        } else {
            btnSettings.setRect(startX, topY, buttonWidth, buttonHeight);
        }
        add(btnSettings);

        StyledButton btnMods = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Modifications") {
            @Override
            protected void onClick() {
                // Navigate to ModificationsScene instead of opening window
                ShatteredPixelDungeon.switchNoFade(ModificationsScene.class);
            }
        };
        if (portraitMobile) {
            int pw = Math.min(Math.max(160, w - 40), w - 20);
            int px = (w - pw) / 2;
            btnMods.setRect(px, topY, pw, buttonHeight);
            topY += buttonHeight + spacing;
        } else {
            btnMods.setRect(startX + buttonWidth + spacing, topY, buttonWidth, buttonHeight);
        }
        add(btnMods);

        StyledButton btnRandomizations = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Randomizations") {
            @Override
            protected void onClick() {
                // Navigate to RandomizerScene instead of opening a window
                ShatteredPixelDungeon.switchNoFade(RandomizerScene.class);
            }
        };
        if (portraitMobile) {
            int pw = Math.min(Math.max(160, w - 40), w - 20);
            int px = (w - pw) / 2;
            btnRandomizations.setRect(px, topY, pw, buttonHeight);
            topY += buttonHeight + spacing;
        } else {
            btnRandomizations.setRect(startX + 2 * (buttonWidth + spacing), topY, buttonWidth, buttonHeight);
        }
        add(btnRandomizations);

        StyledButton btnAchievements = new StyledButton(Chrome.Type.SCROLL, "Achievements") {
            @Override
            protected void onClick() {
                // Navigate to AchievementsScene instead of opening window
                ShatteredPixelDungeon.switchNoFade(AchievementsScene.class);
            }
        };
        if (portraitMobile) {
            int pw = Math.min(Math.max(160, w - 40), w - 20);
            int px = (w - pw) / 2;
            btnAchievements.setRect(px, topY, pw, buttonHeight + 10);
            topY += (buttonHeight + 10) + spacing;
        } else {
            btnAchievements.setRect(10, h - 50, 80, 40);
        }
        add(btnAchievements);

        StyledButton btnEnter = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Enter the Custom Dungeon") {
            @Override
            protected void onClick() {
                try {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog
                            .i("EnterCustomDungeon clicked; theme=" + SPDSettings.theme());
                } catch (Throwable ignored) {
                }
                // Check if there are any custom games (slots 101-105)
                java.util.ArrayList<GamesInProgress.Info> customGames = new java.util.ArrayList<>();
                for (int i = 101; i <= 105; i++) {
                    GamesInProgress.Info info = GamesInProgress.check(i);
                    if (info != null)
                        customGames.add(info);
                }
                if (customGames.size() == 0) {
                    GamesInProgress.selectedClass = null;
                    GamesInProgress.curSlot = 101;
                    ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
                } else {
                    ShatteredPixelDungeon.switchNoFade(StartScene.class);
                }
            }
        };
        btnEnter.icon(com.shatteredpixel.shatteredpixeldungeon.ui.Icons
                .get(com.shatteredpixel.shatteredpixeldungeon.ui.Icons.ENTER));
        if (portraitMobile) {
            // In portrait, position action buttons to leave room for side buttons
            // (Donate/Support)
            int sideButtonWidth = 70;
            int actionButtonWidth = w - sideButtonWidth - 20; // Leave margin and space for side buttons
            int actionButtonX = 10;
            btnEnter.setRect(actionButtonX, h - 60, actionButtonWidth, buttonHeight + 6);
        } else {
            btnEnter.setRect((w - buttonWidth * 2) / 2, h - 70, buttonWidth * 2, buttonHeight);
        }
        add(btnEnter);

        StyledButton btnExit = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Exit Custom Mode") {
            @Override
            protected void onClick() {
                SPDSettings.customMode(false);
                ShatteredPixelDungeon.switchNoFade(TitleScene.class);
            }
        };
        btnExit.icon(com.shatteredpixel.shatteredpixeldungeon.ui.Icons
                .get(com.shatteredpixel.shatteredpixeldungeon.ui.Icons.EXIT));
        if (portraitMobile) {
            // In portrait, position action buttons to leave room for side buttons
            // (Donate/Support)
            int sideButtonWidth = 70;
            int actionButtonWidth = w - sideButtonWidth - 20; // Leave margin and space for side buttons
            int actionButtonX = 10;
            btnExit.setRect(actionButtonX, h - 30, actionButtonWidth, buttonHeight + 6);
        } else {
            btnExit.setRect((w - buttonWidth * 2) / 2, h - 40, buttonWidth * 2, buttonHeight);
        }
        add(btnExit);

        // Donate button above support button (bottom right corner)
        StyledButton btnDonate = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Donate") {
            @Override
            protected void onClick() {
                try {
                    com.watabou.noosa.Game.platform.openURI("https://paypal.me/custompd2");
                } catch (Exception e) {
                    com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Please visit: paypal.me/custompd2");
                }
            }
        };
        btnDonate.icon(com.shatteredpixel.shatteredpixeldungeon.ui.Icons
                .get(com.shatteredpixel.shatteredpixeldungeon.ui.Icons.GOLD));
        if (portraitMobile) {
            // Position side buttons in the right corner, not overlapping with main buttons
            btnDonate.setRect(w - 68, h - 90, 58, buttonHeight + 6);
        } else {
            btnDonate.setRect(w - 90, h - 70, 80, buttonHeight);
        }
        add(btnDonate);

        // Support button in bottom right corner (below donate)
        StyledButton btnSupport = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Support") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.switchNoFade(SupportScene.class);
            }
        };
        btnSupport.icon(com.shatteredpixel.shatteredpixeldungeon.ui.Icons
                .get(com.shatteredpixel.shatteredpixeldungeon.ui.Icons.INFO));
        if (portraitMobile) {
            // Position side buttons in the right corner, not overlapping with main buttons
            btnSupport.setRect(w - 68, h - 50, 58, buttonHeight + 6);
        } else {
            btnSupport.setRect(w - 90, h - 40, 80, buttonHeight);
        }
        add(btnSupport);

        if (DeviceCompat.isDesktop()) {
            ExitButton btnGameExit = new ExitButton() {
                @Override
                protected void onClick() {
                    com.watabou.noosa.Game.instance.finish();
                }
            };
            btnGameExit.setPos(w - btnGameExit.width(), 0);
            add(btnGameExit);
        }

        fadeIn();
        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog
                    .i("[DBG] CustomizerScene buttons added; members=" + members.size());
        } catch (Throwable ignored) {
        }
    }

    protected static class CustomizerWindow extends Window {

        public CustomizerWindow(String title) {
            super();

            int w = (int) (Camera.main.width * 0.95f);
            int h = (int) (Camera.main.height * 0.95f);

            resize(w, h);

            RenderedTextBlock titleText = PixelScene.renderTextBlock(title, 12);
            titleText.hardlight(TITLE_COLOR);
            titleText.setPos((w - titleText.width()) / 2, 10);
            add(titleText);

            // Only show category buttons in main customization window
            if (title.equals("Customizations")) {
                int buttonWidth = 120;
                int buttonHeight = 20;
                int startY = 50;
                int spacing = 10;
                int startX = 10;

                String[] categories = { "Characters", "Items", "Visuals", "Audio", "Mechanics", "Performance" };

                for (int i = 0; i < categories.length; i++) {
                    int y = startY + i * (buttonHeight + spacing);

                    CategoryButton btn = new CategoryButton(categories[i]);
                    btn.setRect(startX, y, buttonWidth, buttonHeight);
                    add(btn);
                }
            } else if (title.equals("Characters")) {
                int yPos = 50;

                // Health multiplier slider (0.1x to 5x)
                OptionSlider healthSlider = new OptionSlider("Health Multiplier", "0.1x", "5x", 1, 50) {
                    @Override
                    protected void onChange() {
                        float value = getSelectedValue() / 10f;
                        Customizations.heroHealthMultiplier(value);
                        if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null) {
                            com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.updateHT(true);
                        }
                    }
                };

                healthSlider.setSelectedValue((int) (Customizations.heroHealthMultiplier() * 10));
                healthSlider.setRect(10, yPos, 200, 20);
                add(healthSlider);
                yPos += 22;

                // Attack strength slider (0.1x to 5x)
                OptionSlider attackSlider = new OptionSlider("Attack Strength", "0.1x", "5x", 1, 50) {
                    @Override
                    protected void onChange() {
                        float value = getSelectedValue() / 10f;
                        Customizations.heroAttackStrength(value);
                    }
                };

                attackSlider.setSelectedValue((int) (Customizations.heroAttackStrength() * 10));
                attackSlider.setRect(10, yPos, 200, 20);
                add(attackSlider);
                yPos += 22;

                // Speed multiplier slider (0.1x to 3x)
                OptionSlider speedSlider = new OptionSlider("Speed Multiplier", "0.1x", "3x", 1, 30) {
                    @Override
                    protected void onChange() {
                        float value = getSelectedValue() / 10f;
                        Customizations.heroSpeedMultiplier(value);
                    }
                };

                speedSlider.setSelectedValue((int) (Customizations.heroSpeedMultiplier() * 10));
                speedSlider.setRect(10, yPos, 200, 20);
                add(speedSlider);
                yPos += 22;

                // Invulnerability checkbox
                CheckBox invulnBox = new CheckBox("Invulnerable") {
                    @Override
                    protected void onClick() {
                        super.onClick();
                        Customizations.heroInvulnerable(checked());
                    }
                };
                invulnBox.checked(Customizations.heroInvulnerable());
                invulnBox.setRect(10, yPos, 120, 14);
                add(invulnBox);
                yPos += 16;

                // Infinite hunger checkbox
                CheckBox hungerBox = new CheckBox("No Hunger") {
                    @Override
                    protected void onClick() {
                        super.onClick();
                        Customizations.heroInfiniteHunger(checked());
                    }
                };
                hungerBox.checked(Customizations.heroInfiniteHunger());
                hungerBox.setRect(10, yPos, 120, 14);
                add(hungerBox);
            }

            ExitButton btnExit = new ExitButton() {
                @Override
                protected void onClick() {
                    hide();
                }
            };
            btnExit.setPos(w - btnExit.width() - 5, 5);
            add(btnExit);
        }

        private class CategoryButton extends StyledButton {
            public CategoryButton(String label) {
                super(Chrome.Type.GREY_BUTTON, label);
            }

            @Override
            protected void onClick() {
                if (text().equals("Visuals")) {
                    parent.add(new com.shatteredpixel.shatteredpixeldungeon.windows.WndVisuals());
                } else {
                    parent.add(new CustomizerWindow(text()));
                }
            }
        }
    }

    private static class CustomizationSettingsButton extends StyledButton {
        public CustomizationSettingsButton() {
            super(Chrome.Type.GREY_BUTTON, "Customizations");
        }

        @Override
        protected void onClick() {
            parent.add(new CustomizerWindow("Customizations"));
        }
    }

    private static class ModificationsButton extends StyledButton {
        public ModificationsButton() {
            super(Chrome.Type.GREY_BUTTON, "Modifications");
        }

        @Override
        protected void onClick() {
            parent.add(new CustomizerWindow("Modifications"));
        }
    }

    private static class RandomizationsButton extends StyledButton {
        public RandomizationsButton() {
            super(Chrome.Type.GREY_BUTTON, "Randomization");
        }

        @Override
        protected void onClick() {
            parent.add(new CustomizerWindow("Randomizations"));
        }
    }
}
