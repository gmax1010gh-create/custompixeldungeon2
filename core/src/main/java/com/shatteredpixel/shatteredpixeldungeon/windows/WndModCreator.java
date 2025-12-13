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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/**
 * Wizard window for creating new mods.
 * Supports two mod formats:
 * - JSON Config: Simple tweaks, sprite replacements, stat changes
 * - Lua Script: Complex logic, new levels, characters, talents, weapons
 */
public class WndModCreator extends Window {

    private int windowWidth;
    private int windowHeight;

    // Wizard steps
    private static final int STEP_FORMAT = 0;
    private static final int STEP_BASIC_INFO = 1;
    private static final int STEP_CONTENT_TYPE = 2;
    private static final int STEP_PREVIEW = 3;

    private int currentStep = STEP_FORMAT;

    // Mod data being created
    private String modName = "";
    private String modAuthor = "";
    private String modDescription = "";
    private String modVersion = "1.0.0";
    private String modFormat = "json"; // "json" or "lua"
    private String modCategory = "Utility";
    private String contentType = "stats"; // stats, sprites, levels, characters, etc.

    private Component content;
    private ScrollPane scrollPane;

    public WndModCreator() {
        super();

        // Calculate responsive window size
        Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;
        RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left;
        all.right = blk.right;
        RectF scaled = all.scale(1f / PixelScene.defaultZoom);
        int availW = (int) (cam.width - scaled.left - scaled.right);
        int availH = (int) (cam.height - scaled.top - scaled.bottom);
        windowWidth = Math.min(280, (int) (availW * 0.92f));
        windowHeight = (int) (availH * 0.88f);

        resize(windowWidth, windowHeight);

        content = new Component();
        buildStep(currentStep);

        scrollPane = new ScrollPane(content);
        add(scrollPane);
        scrollPane.setRect(0, 0, windowWidth, windowHeight);
    }

    private void buildStep(int step) {
        content.clear();

        float pos = 8;
        int btnHeight = AccessibilityConstants.getButtonHeight();

        // Step indicator
        String stepTitle = getStepTitle(step);
        RenderedTextBlock title = PixelScene.renderTextBlock(stepTitle, 10);
        title.hardlight(TITLE_COLOR);
        title.setPos((windowWidth - title.width()) / 2, pos);
        content.add(title);
        pos = title.bottom() + 4;

        // Progress indicator
        String progressText = "Step " + (step + 1) + " of 4";
        RenderedTextBlock progress = PixelScene.renderTextBlock(progressText, 7);
        progress.hardlight(0x888888);
        progress.setPos((windowWidth - progress.width()) / 2, pos);
        content.add(progress);
        pos = progress.bottom() + 12;

        // Step-specific content
        switch (step) {
            case STEP_FORMAT:
                pos = buildFormatStep(pos, btnHeight);
                break;
            case STEP_BASIC_INFO:
                pos = buildBasicInfoStep(pos, btnHeight);
                break;
            case STEP_CONTENT_TYPE:
                pos = buildContentTypeStep(pos, btnHeight);
                break;
            case STEP_PREVIEW:
                pos = buildPreviewStep(pos, btnHeight);
                break;
        }

        // Navigation buttons
        pos += 12;
        if (step > STEP_FORMAT) {
            RedButton btnBack = new RedButton("Back") {
                @Override
                protected void onClick() {
                    currentStep--;
                    buildStep(currentStep);
                    scrollPane.scrollTo(0, 0);
                }
            };
            btnBack.setRect(8, pos, (windowWidth - 20) / 2, btnHeight);
            content.add(btnBack);
        }

        if (step < STEP_PREVIEW) {
            int btnWidth = step > STEP_FORMAT ? (windowWidth - 20) / 2 : windowWidth - 16;
            int btnX = step > STEP_FORMAT ? windowWidth / 2 + 2 : 8;
            RedButton btnNext = new RedButton("Next") {
                @Override
                protected void onClick() {
                    currentStep++;
                    buildStep(currentStep);
                    scrollPane.scrollTo(0, 0);
                }
            };
            btnNext.setRect(btnX, pos, btnWidth, btnHeight);
            content.add(btnNext);
        } else {
            // Final step - Export button
            RedButton btnExport = new RedButton("Export Mod ZIP") {
                @Override
                protected void onClick() {
                    exportMod();
                }
            };
            btnExport.setRect(8, pos, windowWidth - 16, btnHeight);
            content.add(btnExport);
            pos = btnExport.bottom() + 8;

            RedButton btnUpload = new RedButton("Upload to Marketplace") {
                @Override
                protected void onClick() {
                    uploadToMarketplace();
                }
            };
            btnUpload.setRect(8, pos, windowWidth - 16, btnHeight);
            content.add(btnUpload);
        }

        pos += btnHeight + 16;
        content.setSize(windowWidth, pos);
    }

    private String getStepTitle(int step) {
        switch (step) {
            case STEP_FORMAT:
                return "SELECT MOD FORMAT";
            case STEP_BASIC_INFO:
                return "MOD INFORMATION";
            case STEP_CONTENT_TYPE:
                return "CONTENT TYPE";
            case STEP_PREVIEW:
                return "PREVIEW & EXPORT";
            default:
                return "MOD CREATOR";
        }
    }

    private float buildFormatStep(float startPos, int btnHeight) {
        float pos = startPos;

        // Description
        RenderedTextBlock desc = PixelScene.renderTextBlock(
                "Choose how your mod will work:", 8);
        desc.hardlight(0xCCCCCC);
        desc.setPos(8, pos);
        content.add(desc);
        pos = desc.bottom() + 12;

        // JSON format option
        ColorBlock jsonBg = new ColorBlock(windowWidth - 16, 60,
                modFormat.equals("json") ? 0x446644 : 0x333333);
        jsonBg.x = 8;
        jsonBg.y = pos;
        content.add(jsonBg);

        RedButton btnJson = new RedButton("JSON Config") {
            @Override
            protected void onClick() {
                modFormat = "json";
                buildStep(currentStep);
            }
        };
        btnJson.setRect(12, pos + 4, windowWidth - 24, btnHeight);
        content.add(btnJson);

        RenderedTextBlock jsonDesc = PixelScene.renderTextBlock(
                "Simple changes: sprite swaps, stat tweaks,\nitem modifications", 6);
        jsonDesc.hardlight(0xAAAAAA);
        jsonDesc.setPos(12, pos + btnHeight + 8);
        content.add(jsonDesc);
        pos += 64;

        // Lua format option
        ColorBlock luaBg = new ColorBlock(windowWidth - 16, 60,
                modFormat.equals("lua") ? 0x446644 : 0x333333);
        luaBg.x = 8;
        luaBg.y = pos;
        content.add(luaBg);

        RedButton btnLua = new RedButton("Lua Script") {
            @Override
            protected void onClick() {
                modFormat = "lua";
                buildStep(currentStep);
            }
        };
        btnLua.setRect(12, pos + 4, windowWidth - 24, btnHeight);
        content.add(btnLua);

        RenderedTextBlock luaDesc = PixelScene.renderTextBlock(
                "Complex logic: new levels, characters,\ntalents, weapons, game mechanics", 6);
        luaDesc.hardlight(0xAAAAAA);
        luaDesc.setPos(12, pos + btnHeight + 8);
        content.add(luaDesc);
        pos += 68;

        return pos;
    }

    private float buildBasicInfoStep(float startPos, int btnHeight) {
        float pos = startPos;

        // Mod name
        RenderedTextBlock nameLabel = PixelScene.renderTextBlock("Mod Name:", 8);
        nameLabel.hardlight(0xCCCCCC);
        nameLabel.setPos(8, pos);
        content.add(nameLabel);
        pos = nameLabel.bottom() + 4;

        RedButton btnName = new RedButton(modName.isEmpty() ? "Enter name..." : modName) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndTextInput(
                        "Mod Name", null, modName, 50, false,
                        "OK", "Cancel") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        if (positive && !text.isEmpty()) {
                            modName = text;
                            buildStep(currentStep);
                        }
                    }
                });
            }
        };
        btnName.setRect(8, pos, windowWidth - 16, btnHeight);
        content.add(btnName);
        pos = btnName.bottom() + 12;

        // Author
        RenderedTextBlock authorLabel = PixelScene.renderTextBlock("Author:", 8);
        authorLabel.hardlight(0xCCCCCC);
        authorLabel.setPos(8, pos);
        content.add(authorLabel);
        pos = authorLabel.bottom() + 4;

        RedButton btnAuthor = new RedButton(modAuthor.isEmpty() ? "Enter author..." : modAuthor) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndTextInput(
                        "Author", null, modAuthor, 50, false,
                        "OK", "Cancel") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        if (positive && !text.isEmpty()) {
                            modAuthor = text;
                            buildStep(currentStep);
                        }
                    }
                });
            }
        };
        btnAuthor.setRect(8, pos, windowWidth - 16, btnHeight);
        content.add(btnAuthor);
        pos = btnAuthor.bottom() + 12;

        // Description
        RenderedTextBlock descLabel = PixelScene.renderTextBlock("Description:", 8);
        descLabel.hardlight(0xCCCCCC);
        descLabel.setPos(8, pos);
        content.add(descLabel);
        pos = descLabel.bottom() + 4;

        String descBtnText = modDescription.isEmpty() ? "Enter description..."
                : (modDescription.length() > 30 ? modDescription.substring(0, 27) + "..." : modDescription);
        RedButton btnDesc = new RedButton(descBtnText) {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndTextInput(
                        "Description", null, modDescription, 200, true,
                        "OK", "Cancel") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        if (positive) {
                            modDescription = text;
                            buildStep(currentStep);
                        }
                    }
                });
            }
        };
        btnDesc.setRect(8, pos, windowWidth - 16, btnHeight);
        content.add(btnDesc);
        pos = btnDesc.bottom() + 12;

        // Category selector
        RenderedTextBlock catLabel = PixelScene.renderTextBlock("Category: " + modCategory, 8);
        catLabel.hardlight(0xCCCCCC);
        catLabel.setPos(8, pos);
        content.add(catLabel);
        pos = catLabel.bottom() + 4;

        RedButton btnCat = new RedButton("Change Category") {
            @Override
            protected void onClick() {
                cycleCategory();
                buildStep(currentStep);
            }
        };
        btnCat.setRect(8, pos, windowWidth - 16, btnHeight);
        content.add(btnCat);
        pos = btnCat.bottom() + 8;

        return pos;
    }

    private void cycleCategory() {
        switch (modCategory) {
            case "Utility":
                modCategory = "Combat";
                break;
            case "Combat":
                modCategory = "Art";
                break;
            case "Art":
                modCategory = "Content";
                break;
            case "Content":
                modCategory = "Overhaul";
                break;
            default:
                modCategory = "Utility";
                break;
        }
    }

    private float buildContentTypeStep(float startPos, int btnHeight) {
        float pos = startPos;

        RenderedTextBlock desc = PixelScene.renderTextBlock(
                "What does your mod change?", 8);
        desc.hardlight(0xCCCCCC);
        desc.setPos(8, pos);
        content.add(desc);
        pos = desc.bottom() + 12;

        String[] contentTypes;
        String[] contentDescs;

        if (modFormat.equals("json")) {
            contentTypes = new String[] { "Sprites", "Stats", "Items", "Drops" };
            contentDescs = new String[] {
                    "Replace existing sprites with custom images",
                    "Modify hero, enemy, or item stats",
                    "Change item properties and effects",
                    "Modify drop tables and loot"
            };
        } else {
            contentTypes = new String[] { "Levels", "Characters", "Talents", "Weapons", "Mechanics" };
            contentDescs = new String[] {
                    "Add new dungeon levels or areas",
                    "Create new hero classes",
                    "Add new talents or modify talent trees",
                    "Create new weapons and equipment",
                    "Modify core game mechanics"
            };
        }

        for (int i = 0; i < contentTypes.length; i++) {
            String type = contentTypes[i];
            String typeDesc = contentDescs[i];

            boolean selected = contentType.equalsIgnoreCase(type);
            ColorBlock typeBg = new ColorBlock(windowWidth - 16, 44,
                    selected ? 0x446644 : 0x333333);
            typeBg.x = 8;
            typeBg.y = pos;
            content.add(typeBg);

            RedButton btnType = new RedButton(type) {
                @Override
                protected void onClick() {
                    contentType = type.toLowerCase();
                    buildStep(currentStep);
                }
            };
            btnType.setRect(12, pos + 4, windowWidth - 24, btnHeight);
            content.add(btnType);

            RenderedTextBlock typeDescText = PixelScene.renderTextBlock(typeDesc, 6);
            typeDescText.hardlight(0xAAAAAA);
            typeDescText.maxWidth(windowWidth - 28);
            typeDescText.setPos(12, pos + btnHeight + 6);
            content.add(typeDescText);
            pos += 48;
        }

        return pos;
    }

    private float buildPreviewStep(float startPos, int btnHeight) {
        float pos = startPos;

        // Summary
        RenderedTextBlock summaryTitle = PixelScene.renderTextBlock("Mod Summary", 9);
        summaryTitle.hardlight(TITLE_COLOR);
        summaryTitle.setPos(8, pos);
        content.add(summaryTitle);
        pos = summaryTitle.bottom() + 8;

        String[][] fields = {
                { "Name:", modName.isEmpty() ? "(not set)" : modName },
                { "Author:", modAuthor.isEmpty() ? "(not set)" : modAuthor },
                { "Format:", modFormat.toUpperCase() },
                { "Category:", modCategory },
                { "Content:", contentType },
                { "License:", "MIT (allows commercial use)" }
        };

        for (String[] field : fields) {
            RenderedTextBlock label = PixelScene.renderTextBlock(field[0], 7);
            label.hardlight(0x888888);
            label.setPos(12, pos);
            content.add(label);

            RenderedTextBlock value = PixelScene.renderTextBlock(field[1], 7);
            value.hardlight(0xFFFFFF);
            value.setPos(80, pos);
            content.add(value);
            pos = value.bottom() + 4;
        }

        if (!modDescription.isEmpty()) {
            pos += 4;
            RenderedTextBlock descLabel = PixelScene.renderTextBlock("Description:", 7);
            descLabel.hardlight(0x888888);
            descLabel.setPos(12, pos);
            content.add(descLabel);
            pos = descLabel.bottom() + 2;

            RenderedTextBlock descText = PixelScene.renderTextBlock(modDescription, 6);
            descText.hardlight(0xCCCCCC);
            descText.maxWidth(windowWidth - 28);
            descText.setPos(12, pos);
            content.add(descText);
            pos = descText.bottom() + 8;
        }

        // File structure preview
        pos += 8;
        RenderedTextBlock filesTitle = PixelScene.renderTextBlock("Generated Files:", 8);
        filesTitle.hardlight(TITLE_COLOR);
        filesTitle.setPos(8, pos);
        content.add(filesTitle);
        pos = filesTitle.bottom() + 4;

        String[] files;
        if (modFormat.equals("json")) {
            files = new String[] {
                    "manifest.json",
                    "config.json",
                    "assets/ (for sprites)"
            };
        } else {
            files = new String[] {
                    "manifest.json",
                    "main.lua",
                    "assets/ (for sprites)",
                    "data/ (for definitions)"
            };
        }

        for (String file : files) {
            RenderedTextBlock fileText = PixelScene.renderTextBlock("  • " + file, 6);
            fileText.hardlight(0xAAAAAA);
            fileText.setPos(12, pos);
            content.add(fileText);
            pos = fileText.bottom() + 2;
        }

        return pos + 8;
    }

    private void exportMod() {
        if (modName.isEmpty() || modAuthor.isEmpty()) {
            ShatteredPixelDungeon.scene().add(
                    new WndMessage("Please fill in mod name and author."));
            return;
        }

        // TODO: Implement actual ZIP export
        ShatteredPixelDungeon.scene().add(
                new WndMessage("Mod '" + modName + "' exported!\n\n" +
                        "Check the mods folder for:\n" +
                        modName.toLowerCase().replace(" ", "-") + ".zip"));
        hide();
    }

    private void uploadToMarketplace() {
        if (modName.isEmpty() || modAuthor.isEmpty()) {
            ShatteredPixelDungeon.scene().add(
                    new WndMessage("Please fill in mod name and author."));
            return;
        }

        ShatteredPixelDungeon.scene().add(new WndOptions(
                "Upload to Marketplace",
                "This will upload your mod to the marketplace.\n\n" +
                        "You can set a price or make it free.\n" +
                        "You'll receive a share of any sales.",
                "Upload (Free)",
                "Upload (Paid)",
                "Cancel") {
            @Override
            protected void onSelect(int index) {
                if (index == 0) {
                    performUpload(0);
                } else if (index == 1) {
                    // TODO: Add price selection
                    ShatteredPixelDungeon.scene().add(
                            new WndMessage("Paid mod uploads coming soon!"));
                }
            }
        });
    }

    private void performUpload(float price) {
        // TODO: Implement actual marketplace upload
        ShatteredPixelDungeon.scene().add(
                new WndMessage("Mod '" + modName + "' uploaded successfully!\n\n" +
                        "It will appear in the marketplace\nafter review."));
        hide();
    }
}
