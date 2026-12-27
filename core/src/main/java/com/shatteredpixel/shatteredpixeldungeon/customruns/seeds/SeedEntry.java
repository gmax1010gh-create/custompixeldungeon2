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

package com.shatteredpixel.shatteredpixeldungeon.customruns.seeds;

import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * POJO / JSON model representing a tracked dungeon seed with metadata and run statistics.
 */
public class SeedEntry {

	public static final String MODE_CUSTOM = "custom";
	public static final String MODE_RANDOMIZER = "randomizer";
	public static final String MODE_BOTH = "both";

	public String id;
	public long seed;
	public String seedCode;
	public String name;
	public String notes;
	public String mode;
	public String shareCode;
	public boolean favorite;
	public List<String> tags;

	public int attempts;
	public int bestDepth;
	public int bestScore;
	public int wins;
	public long createdAt;
	public long lastPlayedAt;

	public SeedEntry() {
		this.seed = 0L;
		this.mode = MODE_CUSTOM;
		this.name = "";
		this.notes = "";
		this.shareCode = "";
		this.tags = new ArrayList<>();
		normalize();
	}

	public SeedEntry(long seed, String mode) {
		this(seed, "", "", mode);
	}

	public SeedEntry(long seed, String name, String notes, String mode) {
		this.seed = seed;
		this.name = name;
		this.notes = notes;
		this.mode = mode;
		this.shareCode = "";
		this.tags = new ArrayList<>();
		this.createdAt = System.currentTimeMillis();
		normalize();
	}

	/**
	 * Safely normalizes all fields so no strings/lists are null, seed is in valid range,
	 * mode is one of {@code custom|randomizer|both}, id is deterministic, and stats are non-negative.
	 */
	public SeedEntry normalize() {
		seed = clampSeed(seed);
		seedCode = safeSeedCode(seed);
		mode = normalizeMode(mode);
		id = makeId(seedCode, mode);

		name = name == null ? "" : name.trim();
		notes = notes == null ? "" : notes.trim();
		shareCode = shareCode == null ? "" : shareCode.trim();

		List<String> cleanTags = new ArrayList<>();
		if (tags != null) {
			LinkedHashSet<String> seen = new LinkedHashSet<>();
			for (String raw : tags) {
				if (raw == null) continue;
				String t = raw.trim();
				if (t.isEmpty()) continue;
				String key = t.toLowerCase(Locale.ROOT);
				if (seen.add(key)) {
					cleanTags.add(t);
				}
			}
		}
		tags = cleanTags;

		if (attempts < 0) attempts = 0;
		if (bestDepth < 0) bestDepth = 0;
		if (bestScore < 0) bestScore = 0;
		if (wins < 0) wins = 0;
		if (wins > attempts) attempts = wins;

		long now = System.currentTimeMillis();
		if (createdAt <= 0L) createdAt = lastPlayedAt > 0L ? lastPlayedAt : now;
		if (lastPlayedAt < 0L) lastPlayedAt = 0L;

		return this;
	}

	public SeedEntry copy() {
		SeedEntry copy = new SeedEntry();
		copy.seed = this.seed;
		copy.seedCode = this.seedCode;
		copy.name = this.name;
		copy.notes = this.notes;
		copy.mode = this.mode;
		copy.shareCode = this.shareCode;
		copy.favorite = this.favorite;
		copy.tags = this.tags == null ? new ArrayList<>() : new ArrayList<>(this.tags);
		copy.attempts = this.attempts;
		copy.bestDepth = this.bestDepth;
		copy.bestScore = this.bestScore;
		copy.wins = this.wins;
		copy.createdAt = this.createdAt;
		copy.lastPlayedAt = this.lastPlayedAt;
		return copy.normalize();
	}

	public String getDisplayName() {
		if (name != null && !name.trim().isEmpty()) {
			return name.trim();
		}
		return seedCode != null && !seedCode.isEmpty() ? seedCode : safeSeedCode(seed);
	}

	public String getTagsCsv() {
		if (tags == null || tags.isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < tags.size(); i++) {
			String t = tags.get(i);
			if (t == null || t.trim().isEmpty()) continue;
			if (sb.length() > 0) sb.append(", ");
			sb.append(t.trim());
		}
		return sb.toString();
	}

	public void setTagsCsv(String csv) {
		tags = new ArrayList<>();
		if (csv == null || csv.trim().isEmpty()) return;
		String[] parts = csv.split(",");
		for (String p : parts) {
			String t = p.trim();
			if (!t.isEmpty()) {
				tags.add(t);
			}
		}
		normalize();
	}

	public boolean matchesMode(String filterMode) {
		if (filterMode == null || filterMode.trim().isEmpty()
				|| "all".equalsIgnoreCase(filterMode.trim())) {
			return true;
		}
		String normalizedFilter = normalizeMode(filterMode);
		String myMode = normalizeMode(mode);
		if (MODE_BOTH.equals(myMode) || MODE_BOTH.equals(normalizedFilter)) {
			return true;
		}
		return myMode.equals(normalizedFilter);
	}

	public void recordRunStart(long timestampMs) {
		attempts = Math.max(0, attempts) + 1;
		lastPlayedAt = timestampMs > 0L ? timestampMs : System.currentTimeMillis();
		normalize();
	}

	public void recordDepth(int depth, long timestampMs) {
		if (depth > bestDepth) {
			bestDepth = depth;
		}
		if (timestampMs > lastPlayedAt) {
			lastPlayedAt = timestampMs;
		}
		normalize();
	}

	public void recordRunEnd(int depth, int score, boolean won, long timestampMs) {
		if (attempts <= 0) {
			attempts = 1;
		}
		if (depth > bestDepth) {
			bestDepth = depth;
		}
		if (score > bestScore) {
			bestScore = score;
		}
		if (won) {
			wins++;
		}
		lastPlayedAt = timestampMs > 0L ? timestampMs : System.currentTimeMillis();
		normalize();
	}

	public static long clampSeed(long rawSeed) {
		long total = DungeonSeed.TOTAL_SEEDS;
		long mod = rawSeed % total;
		return mod < 0 ? mod + total : mod;
	}

	public static String safeSeedCode(long rawSeed) {
		try {
			return DungeonSeed.convertToCode(clampSeed(rawSeed));
		} catch (Exception e) {
			return "AAA-AAA-AAA";
		}
	}

	public static String normalizeMode(String rawMode) {
		if (rawMode == null) return MODE_CUSTOM;
		String m = rawMode.trim().toLowerCase(Locale.ROOT);
		if (MODE_RANDOMIZER.equals(m) || "rand".equals(m) || "random".equals(m)) {
			return MODE_RANDOMIZER;
		}
		if (MODE_BOTH.equals(m)) {
			return MODE_BOTH;
		}
		return MODE_CUSTOM;
	}

	public static String makeId(String seedCode, String mode) {
		String safeCode = seedCode == null ? "AAA-AAA-AAA" : seedCode.trim().toUpperCase(Locale.ROOT);
		return safeCode + "|" + normalizeMode(mode);
	}

	@Override
	public String toString() {
		return getDisplayName() + " (" + seedCode + ", " + mode + ")";
	}
}
