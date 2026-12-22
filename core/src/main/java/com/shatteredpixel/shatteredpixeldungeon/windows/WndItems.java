/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

import com.shatteredpixel.shatteredpixeldungeon.CustomizationDefaults;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Tabbed Items customization window built on WndCustomizationBase.
 * Every control maps cleanly to a canonical CustomizationKeys constant
 * with live gameplay hooks, per-run snapshots, and SettingMetadata tooltips.
 */
public class WndItems extends WndCustomizationBase {

	public WndItems() {
		super("ITEMS", Icons.BACKPACK);

		addTab("Gear", this::buildGearTab);
		addTab("Weapons", this::buildWeaponsTab);
		addTab("Consum.", this::buildConsumablesTab);
		addTab("Loot+", this::buildLootAndStartingTab);

		initUI();
	}

	@Override
	protected String getCategoryId() {
		return CustomizationKeys.CAT_ITEMS;
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 340;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected void onResetDefaults() {
		Customizations.resetCategory(CustomizationKeys.CAT_ITEMS);
		refreshAll();
	}

	private float buildGearTab(Component content, float width) {
		float y = 4f;

		y = addSectionHeader(content, y, Icons.ENTER, "UPGRADES, ENCHANTS & ID");
		y = addMultiplierSliderRow(content, y, "Upgrade Rate", CustomizationKeys.UPGRADE_CHANCE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.UPGRADE_CHANCE), null);
		y = addMultiplierSliderRow(content, y, "Enchant / Glyph Rate", CustomizationKeys.ENCHANT_CHANCE,
				0.0f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENCHANT_CHANCE), null);
		y = addFloatSliderRow(content, y, "Auto-ID Chance", CustomizationKeys.IDENTIFY_CHANCE,
				0.0f, 1.0f, 0.05f, CustomizationDefaults.getFloatDefault(CustomizationKeys.IDENTIFY_CHANCE),
				"0%", "100%",
				v -> Math.round(v * 100f) + "%",
				null, null);
		y = addToggleRow(content, y, "Auto-Identify All", CustomizationKeys.AUTO_IDENTIFY,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.AUTO_IDENTIFY), null, null);
		y = addToggleRow(content, y, "Never Lose Enchant / Glyph", CustomizationKeys.NEVER_LOSE_ENCHANT,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.NEVER_LOSE_ENCHANT), null, null);
		y = addToggleRow(content, y, "Curse-Free Loot", CustomizationKeys.CURSE_FREE_LOOT,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.CURSE_FREE_LOOT), null, null);

		y = addSectionHeader(content, y + 4f, Icons.SCROLL_COLOR, "ARMOR, RINGS & ARTIFACTS");
		y = addMultiplierSliderRow(content, y, "Armor Defense (DR)", CustomizationKeys.ARMOR_DEFENSE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ARMOR_DEFENSE), null);
		y = addMultiplierSliderRow(content, y, "Armor Evasion", CustomizationKeys.ARMOR_EVASION,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ARMOR_EVASION), null);
		y = addMultiplierSliderRow(content, y, "Armor STR Req.", CustomizationKeys.ARMOR_STR_REQ,
				0.1f, 3.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ARMOR_STR_REQ), null);
		y = addMultiplierSliderRow(content, y, "Ring Effect", CustomizationKeys.RING_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.RING_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Artifact Charge Rate", CustomizationKeys.ARTIFACT_CHARGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ARTIFACT_CHARGE), null);
		y = addMultiplierSliderRow(content, y, "Trinket Effect", CustomizationKeys.TRINKET_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.TRINKET_EFFECT), null);
		y = addToggleRow(content, y, "Infinite Artifact Charges", CustomizationKeys.ARTIFACT_INFINITE_CHARGES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.ARTIFACT_INFINITE_CHARGES), null, null);

		return y + 6f;
	}

	private float buildWeaponsTab(Component content, float width) {
		float y = 4f;

		y = addSectionHeader(content, y, Icons.TARGET, "WEAPONS");
		y = addMultiplierSliderRow(content, y, "Weapon Damage", CustomizationKeys.WEAPON_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WEAPON_DAMAGE), null);
		y = addMultiplierSliderRow(content, y, "Weapon Accuracy", CustomizationKeys.WEAPON_ACCURACY,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WEAPON_ACCURACY), null);
		y = addMultiplierSliderRow(content, y, "Thrown Durability", CustomizationKeys.WEAPON_DURABILITY,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WEAPON_DURABILITY), null);
		y = addMultiplierSliderRow(content, y, "Attack Speed", CustomizationKeys.WEAPON_SPEED,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WEAPON_SPEED), null);
		y = addIntSliderRow(content, y, "Bonus Crit Chance", CustomizationKeys.CRIT_CHANCE,
				0, 100, 5, CustomizationDefaults.getIntDefault(CustomizationKeys.CRIT_CHANCE),
				"0%", "100%",
				v -> v + "%",
				null, null);

		y = addSectionHeader(content, y + 4f, Icons.WAND_HOLSTER, "WANDS");
		y = addMultiplierSliderRow(content, y, "Wand Damage", CustomizationKeys.WAND_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WAND_DAMAGE), null);
		y = addMultiplierSliderRow(content, y, "Wand Max Charges", CustomizationKeys.WAND_CHARGES,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WAND_CHARGES), null);
		y = addMultiplierSliderRow(content, y, "Wand Recharge Speed", CustomizationKeys.WAND_RECHARGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.WAND_RECHARGE), null);
		y = addToggleRow(content, y, "Infinite Wand Charges", CustomizationKeys.WAND_INFINITE_CHARGES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.WAND_INFINITE_CHARGES), null, null);

		return y + 6f;
	}

	private float buildConsumablesTab(Component content, float width) {
		float y = 4f;

		y = addSectionHeader(content, y, Icons.POTION_BANDOLIER, "POTION, SCROLL & UTILITY EFFECTS");
		y = addMultiplierSliderRow(content, y, "Potion Effect", CustomizationKeys.POTION_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.POTION_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Scroll Effect", CustomizationKeys.SCROLL_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.SCROLL_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Food Effect", CustomizationKeys.FOOD_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.FOOD_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Seed / Plant Effect", CustomizationKeys.SEED_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.SEED_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Dewdrop Healing", CustomizationKeys.DEWDROP_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.DEWDROP_EFFECT), null);
		y = addMultiplierSliderRow(content, y, "Torch Duration", CustomizationKeys.TORCH_DURATION,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.TORCH_DURATION), null);
		y = addMultiplierSliderRow(content, y, "Honeypot Bee Power", CustomizationKeys.HONEYPOT_EFFECT,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HONEYPOT_EFFECT), null);

		y = addSectionHeader(content, y + 4f, Icons.CHECKED, "INFINITE & AUTO-ID TOGGLES");
		y = addToggleRow(content, y, "Infinite Consumables", CustomizationKeys.INFINITE_CONSUMABLES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.INFINITE_CONSUMABLES), null, null);
		y = addToggleRow(content, y, "Auto-ID Consumables", CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES), null, null);
		y = addToggleRow(content, y, "Infinite Keys", CustomizationKeys.INFINITE_KEYS,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.INFINITE_KEYS), null, null);
		y = addToggleRow(content, y, "Infinite Ankhs", CustomizationKeys.INFINITE_ANKH,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.INFINITE_ANKH), null, null);
		y = addToggleRow(content, y, "Infinite Runestones", CustomizationKeys.INFINITE_STONES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.INFINITE_STONES), null, null);
		y = addToggleRow(content, y, "Infinite Styli", CustomizationKeys.INFINITE_STYLUS,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.INFINITE_STYLUS), null, null);

		return y + 6f;
	}

	private float buildLootAndStartingTab(Component content, float width) {
		float y = 4f;

		y = addSectionHeader(content, y, Icons.GOLD, "ECONOMY & LOOT SCALING");
		y = addMultiplierSliderRow(content, y, "Gold Drop Amount", CustomizationKeys.GOLD_DROP,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.GOLD_DROP), null);
		y = addFloatSliderRow(content, y, "Shop Prices", CustomizationKeys.SHOP_PRICE_MULTIPLIER,
				0.1f, 5.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.SHOP_PRICE_MULTIPLIER),
				"0.1x", "5.0x",
				v -> String.format(Locale.US, "%.1fx", v),
				null, null);
		y = addFloatSliderRow(content, y, "Floor Item Drop Rate", CustomizationKeys.ITEM_DROP_RATE,
				0.1f, 5.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ITEM_DROP_RATE),
				"0.1x", "5.0x",
				v -> String.format(Locale.US, "%.1fx", v),
				null, null);
		y = addIntSliderRow(content, y, "Bonus Gear Upgrade Lvl", CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL,
				0, 5, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL),
				"+0", "+5",
				v -> "+" + v,
				null, null);

		y = addSectionHeader(content, y + 4f, Icons.BACKPACK, "STARTING LOADOUT");
		y = addIntSliderRow(content, y, "Bonus Upgrade Scrolls", CustomizationKeys.START_BONUS_UPGRADES,
				0, 10, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.START_BONUS_UPGRADES),
				"0", "10",
				v -> v == 0 ? "None" : "+" + v,
				null, null);
		y = addIntSliderRow(content, y, "Bonus Healing Potions", CustomizationKeys.START_BONUS_HEALING,
				0, 10, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.START_BONUS_HEALING),
				"0", "10",
				v -> v == 0 ? "None" : "+" + v,
				null, null);
		y = addToggleRow(content, y, "Start With All Bags", CustomizationKeys.START_ALL_BAGS,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.START_ALL_BAGS), null, null);

		y = addInfoBanner(content, y + 4f,
				"v4.0.4 Note: Infinite Keys & Artifact Charge support the Skeleton Key artifact and Worn Keys. Trinket Effect scales Cracked Spyglass loot bonuses.",
				0xAACCFF);

		return y + 6f;
	}
}
