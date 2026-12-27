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

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent JSON-backed store for tracked seeds using {@link SPDSettings}.
 * All persistence and run-tracking hooks are null-safe and exception-guarded so
 * storage issues never crash gameplay.
 */
public final class SeedTrackerStore {

	/** Global preference key (intentionally not prefixed with "custom_" so it works in all modes). */
	public static final String KEY_SEED_TRACKER = "seed_tracker_v1";
	public static final int MAX_ENTRIES = 200;

	private static final Gson GSON = new Gson();
	private static final Type LIST_TYPE = new TypeToken<ArrayList<SeedEntry>>() {}.getType();

	private static final Comparator<SeedEntry> SORT_ORDER = (a, b) -> {
		if (a.favorite != b.favorite) {
			return a.favorite ? -1 : 1;
		}
		int played = Long.compare(b.lastPlayedAt, a.lastPlayedAt);
		if (played != 0) return played;
		int created = Long.compare(b.createdAt, a.createdAt);
		if (created != 0) return created;
		return a.seedCode.compareTo(b.seedCode);
	};

	private SeedTrackerStore() {
	}

	/**
	 * Loads, normalizes, deduplicates, and sorts all tracked seed entries.
	 * Never returns {@code null} and never throws.
	 */
	public static synchronized List<SeedEntry> loadAll() {
		try {
			String json = SPDSettings.getString(KEY_SEED_TRACKER, "");
			return parseJson(json);
		} catch (Throwable ignored) {
			return new ArrayList<>();
		}
	}

	/**
	 * Normalizes, deduplicates, trims to {@link #MAX_ENTRIES}, and saves all entries as JSON.
	 * Returns {@code true} on success, {@code false} if preferences are unavailable.
	 */
	public static synchronized boolean saveAll(List<SeedEntry> entries) {
		try {
			List<SeedEntry> clean = sanitizeAndDeduplicate(entries);
			if (clean.size() > MAX_ENTRIES) {
				clean = new ArrayList<>(clean.subList(0, MAX_ENTRIES));
			}
			String json = toJson(clean);
			SPDSettings.put(KEY_SEED_TRACKER, json);
			return true;
		} catch (Throwable ignored) {
			return false;
		}
	}

	/**
	 * Adds a new seed entry or updates the existing entry matching {@code (seedCode, mode)}.
	 * When updating, stats are merged monotonically (never lost) and non-empty metadata overwrites.
	 */
	public static synchronized SeedEntry addOrUpdate(SeedEntry entry) {
		if (entry == null) return null;
		try {
			SeedEntry incoming = entry.copy();
			List<SeedEntry> all = loadAll();
			SeedEntry existing = findInListById(all, incoming.id);
			SeedEntry saved;

			if (existing != null) {
				mergeMetadataAndStats(existing, incoming);
				saved = existing.copy();
			} else {
				all.add(incoming);
				saved = incoming.copy();
			}

			saveAll(all);
			return saved;
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * Convenience overload for UI dialogs.
	 */
	public static synchronized SeedEntry addOrUpdate(long seed, String name, String notes,
													 String mode, String shareCode, List<String> tags) {
		SeedEntry entry = new SeedEntry(seed, name, notes, mode);
		entry.shareCode = shareCode == null ? "" : shareCode.trim();
		entry.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
		entry.normalize();
		return addOrUpdate(entry);
	}

	/**
	 * Updates an existing entry by its original ID (supports editing mode/name/notes/tags/shareCode),
	 * preserving stats and deduplicating if the edited ID collides with another entry.
	 */
	public static synchronized SeedEntry updateById(String originalId, SeedEntry updated) {
		if (updated == null) return null;
		try {
			List<SeedEntry> all = loadAll();
			SeedEntry existing = findInListById(all, originalId);
			if (existing == null) {
				return addOrUpdate(updated);
			}

			SeedEntry clean = updated.copy();
			clean.attempts = Math.max(clean.attempts, existing.attempts);
			clean.bestDepth = Math.max(clean.bestDepth, existing.bestDepth);
			clean.bestScore = Math.max(clean.bestScore, existing.bestScore);
			clean.wins = Math.max(clean.wins, existing.wins);
			clean.createdAt = existing.createdAt > 0L ? existing.createdAt : clean.createdAt;
			clean.lastPlayedAt = Math.max(clean.lastPlayedAt, existing.lastPlayedAt);
			clean.normalize();

			all.remove(existing);
			SeedEntry collision = findInListById(all, clean.id);
			if (collision != null) {
				mergeMetadataAndStats(collision, clean);
				saveAll(all);
				return collision.copy();
			} else {
				all.add(clean);
				saveAll(all);
				return clean.copy();
			}
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * Removes the entry with the given ID. Returns {@code true} if an entry was removed.
	 */
	public static synchronized boolean remove(String id) {
		if (id == null || id.trim().isEmpty()) return false;
		try {
			List<SeedEntry> all = loadAll();
			boolean removed = all.removeIf(e -> id.equals(e.id));
			if (removed) {
				saveAll(all);
			}
			return removed;
		} catch (Throwable ignored) {
			return false;
		}
	}

	/**
	 * Removes the entry matching {@code (seed, mode)}. Returns {@code true} if removed.
	 */
	public static synchronized boolean remove(long seed, String mode) {
		String id = SeedEntry.makeId(SeedEntry.safeSeedCode(seed), mode);
		return remove(id);
	}

	/**
	 * Toggles the favorite flag for the given entry ID. Returns the new favorite state,
	 * or {@code false} if the entry was not found.
	 */
	public static synchronized boolean toggleFavorite(String id) {
		if (id == null || id.trim().isEmpty()) return false;
		try {
			List<SeedEntry> all = loadAll();
			SeedEntry existing = findInListById(all, id);
			if (existing == null) return false;
			existing.favorite = !existing.favorite;
			saveAll(all);
			return existing.favorite;
		} catch (Throwable ignored) {
			return false;
		}
	}

	/**
	 * Finds an entry by unique ID. Returns a defensive copy or {@code null}.
	 */
	public static synchronized SeedEntry findById(String id) {
		if (id == null || id.trim().isEmpty()) return null;
		try {
			SeedEntry found = findInListById(loadAll(), id);
			return found != null ? found.copy() : null;
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * Finds the highest-priority tracked entry for the given seed (favorites/most-recent first).
	 */
	public static synchronized SeedEntry findBySeed(long seed) {
		try {
			String code = SeedEntry.safeSeedCode(seed);
			for (SeedEntry entry : loadAll()) {
				if (code.equals(entry.seedCode)) {
					return entry.copy();
				}
			}
			return null;
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * Finds the tracked entry matching both {@code seed} and {@code mode}.
	 */
	public static synchronized SeedEntry findBySeed(long seed, String mode) {
		try {
			String id = SeedEntry.makeId(SeedEntry.safeSeedCode(seed), mode);
			SeedEntry exact = findInListById(loadAll(), id);
			return exact != null ? exact.copy() : null;
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * Filters tracked entries by mode, favorite status, and case-insensitive search query.
	 * Mode accepts {@code null}, {@code ""}, {@code "all"}, {@code "custom"}, {@code "randomizer"}, or {@code "both"}.
	 */
	public static synchronized List<SeedEntry> filter(String mode, boolean favoritesOnly, String query) {
		List<SeedEntry> results = new ArrayList<>();
		try {
			String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
			String compactQ = q.replace("-", "").replace(" ", "");

			for (SeedEntry entry : loadAll()) {
				if (favoritesOnly && !entry.favorite) {
					continue;
				}
				if (!entry.matchesMode(mode)) {
					continue;
				}
				if (!q.isEmpty() && !matchesQuery(entry, q, compactQ)) {
					continue;
				}
				results.add(entry);
			}
		} catch (Throwable ignored) {
		}
		return results;
	}

	/**
	 * Clears all tracked seeds.
	 */
	public static synchronized void clearAll() {
		try {
			SPDSettings.put(KEY_SEED_TRACKER, "[]");
		} catch (Throwable ignored) {
		}
	}

	// === Run Tracking Hooks (always null-safe and non-throwing) ===

	/**
	 * Records the start of a run for the given seed and mode.
	 * Silently ignores daily/out-of-range seeds ({@code seed < 0 || seed >= TOTAL_SEEDS}).
	 */
	public static synchronized void recordRunStart(long seed, String mode) {
		try {
			if (!isTrackableSeed(seed)) return;
			String normMode = SeedEntry.normalizeMode(mode);
			String code = SeedEntry.safeSeedCode(seed);
			String id = SeedEntry.makeId(code, normMode);
			long now = System.currentTimeMillis();

			List<SeedEntry> all = loadAll();
			SeedEntry existing = findOrPromoteModeEntry(all, code, normMode, id);
			if (existing == null) {
				existing = new SeedEntry(seed, normMode);
				all.add(existing);
			}
			existing.recordRunStart(now);
			saveAll(all);
		} catch (Throwable ignored) {
		}
	}

	/**
	 * Records reaching a new floor depth for the given seed and mode.
	 */
	public static synchronized void recordDepth(long seed, String mode, int depth) {
		try {
			if (!isTrackableSeed(seed) || depth <= 0) return;
			String normMode = SeedEntry.normalizeMode(mode);
			String code = SeedEntry.safeSeedCode(seed);
			String id = SeedEntry.makeId(code, normMode);
			long now = System.currentTimeMillis();

			List<SeedEntry> all = loadAll();
			SeedEntry existing = findOrPromoteModeEntry(all, code, normMode, id);
			if (existing == null) {
				existing = new SeedEntry(seed, normMode);
				all.add(existing);
			}
			existing.recordDepth(depth, now);
			saveAll(all);
		} catch (Throwable ignored) {
		}
	}

	/**
	 * Records the end of a run (victory or defeat) for the given seed and mode.
	 */
	public static synchronized void recordRunEnd(long seed, String mode, int depth, int score, boolean won) {
		try {
			if (!isTrackableSeed(seed)) return;
			String normMode = SeedEntry.normalizeMode(mode);
			String code = SeedEntry.safeSeedCode(seed);
			String id = SeedEntry.makeId(code, normMode);
			long now = System.currentTimeMillis();

			List<SeedEntry> all = loadAll();
			SeedEntry existing = findOrPromoteModeEntry(all, code, normMode, id);
			if (existing == null) {
				existing = new SeedEntry(seed, normMode);
				all.add(existing);
			}
			existing.recordRunEnd(Math.max(0, depth), Math.max(0, score), won, now);
			saveAll(all);
		} catch (Throwable ignored) {
		}
	}

	// === JSON Helpers ===

	public static String toJson(List<SeedEntry> entries) {
		try {
			return GSON.toJson(entries == null ? Collections.emptyList() : entries);
		} catch (Throwable ignored) {
			return "[]";
		}
	}

	public static List<SeedEntry> parseJson(String json) {
		if (json == null || json.trim().isEmpty()) {
			return new ArrayList<>();
		}
		try {
			List<SeedEntry> parsed = GSON.fromJson(json, LIST_TYPE);
			if (parsed == null) {
				return new ArrayList<>();
			}
			return sanitizeAndDeduplicate(parsed);
		} catch (Throwable ignored) {
			return new ArrayList<>();
		}
	}

	// === Internal Helpers ===

	private static boolean isTrackableSeed(long seed) {
		return seed >= 0L && seed < DungeonSeed.TOTAL_SEEDS;
	}

	private static SeedEntry findInListById(List<SeedEntry> list, String id) {
		if (id == null) return null;
		for (SeedEntry e : list) {
			if (e != null && id.equals(e.id)) {
				return e;
			}
		}
		return null;
	}

	private static SeedEntry findOrPromoteModeEntry(List<SeedEntry> list, String seedCode,
													String normMode, String exactId) {
		SeedEntry exact = findInListById(list, exactId);
		if (exact != null) return exact;

		// If the user explicitly tracked this seed as "both", update that shared entry instead of duplicating.
		String bothId = SeedEntry.makeId(seedCode, SeedEntry.MODE_BOTH);
		return findInListById(list, bothId);
	}

	private static void mergeMetadataAndStats(SeedEntry target, SeedEntry incoming) {
		target.seed = incoming.seed;
		target.seedCode = incoming.seedCode;
		if (!incoming.name.isEmpty()) target.name = incoming.name;
		if (!incoming.notes.isEmpty()) target.notes = incoming.notes;
		if (!incoming.shareCode.isEmpty()) target.shareCode = incoming.shareCode;
		target.favorite = target.favorite || incoming.favorite;
		if (incoming.tags != null && !incoming.tags.isEmpty()) {
			target.tags.addAll(incoming.tags);
		}
		target.attempts = Math.max(target.attempts, incoming.attempts);
		target.bestDepth = Math.max(target.bestDepth, incoming.bestDepth);
		target.bestScore = Math.max(target.bestScore, incoming.bestScore);
		target.wins = Math.max(target.wins, incoming.wins);
		if (incoming.createdAt > 0L && (target.createdAt <= 0L || incoming.createdAt < target.createdAt)) {
			target.createdAt = incoming.createdAt;
		}
		target.lastPlayedAt = Math.max(target.lastPlayedAt, incoming.lastPlayedAt);
		target.normalize();
	}

	private static List<SeedEntry> sanitizeAndDeduplicate(List<SeedEntry> entries) {
		Map<String, SeedEntry> byId = new LinkedHashMap<>();
		if (entries != null) {
			for (SeedEntry raw : entries) {
				if (raw == null) continue;
				SeedEntry clean = raw.copy();
				SeedEntry existing = byId.get(clean.id);
				if (existing != null) {
					mergeMetadataAndStats(existing, clean);
				} else {
					byId.put(clean.id, clean);
				}
			}
		}
		List<SeedEntry> result = new ArrayList<>(byId.values());
		result.sort(SORT_ORDER);
		return result;
	}

	private static boolean matchesQuery(SeedEntry entry, String q, String compactQ) {
		if (containsIgnoreCase(entry.name, q)) return true;
		if (containsIgnoreCase(entry.notes, q)) return true;
		if (containsIgnoreCase(entry.mode, q)) return true;
		if (containsIgnoreCase(entry.shareCode, q)) return true;
		if (entry.seedCode != null) {
			String lowerCode = entry.seedCode.toLowerCase(Locale.ROOT);
			if (lowerCode.contains(q)) return true;
			if (!compactQ.isEmpty() && lowerCode.replace("-", "").contains(compactQ)) return true;
		}
		if (entry.tags != null) {
			for (String tag : entry.tags) {
				if (containsIgnoreCase(tag, q)) return true;
			}
		}
		return false;
	}

	private static boolean containsIgnoreCase(String value, String lowerQuery) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
	}
}
