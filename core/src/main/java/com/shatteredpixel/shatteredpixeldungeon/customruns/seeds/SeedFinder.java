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

import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pure, deterministic, thread-safe dungeon seed scanner.
 *
 * <p>Reproduces SPD's real MX3-scrambled RNG sequence using local {@link java.util.Random}
 * instances so it NEVER mutates {@code Dungeon} globals or SPD's static
 * {@code com.watabou.utils.Random} stack, even while running on a background daemon thread.
 */
public final class SeedFinder {

	private static final String[] SCROLL_RUNES = {
			"KAUNAN", "SOWILO", "LAGUZ", "YNGVI", "GYFU", "RAIDO",
			"ISAZ", "MANNAZ", "NAUDIZ", "BERKANAN", "ODAL", "TIWAZ"
	};

	private static final String[] POTION_COLORS = {
			"crimson", "amber", "golden", "jade", "turquoise", "azure",
			"indigo", "magenta", "bistre", "charcoal", "silver", "ivory"
	};

	private static final String[] RING_GEMS = {
			"garnet", "ruby", "topaz", "emerald", "onyx", "opal",
			"tourmaline", "sapphire", "amethyst", "quartz", "agate", "diamond"
	};

	private static final float[][] FLOOR_SET_TIER_PROBS = {
			{ 0, 75, 20, 4, 1 },
			{ 0, 25, 50, 20, 5 },
			{ 0, 0, 40, 50, 10 },
			{ 0, 0, 20, 40, 40 },
			{ 0, 0, 0, 20, 80 }
	};

	private static final int SPECIAL_EQUIP_COUNT = 9;
	private static final int SPECIAL_CONSUMABLE_COUNT = 10;
	private static final int SECRET_ROOM_COUNT = 12;
	private static final int SECRET_REGION_COUNT = 5;

	private static final Comparator<SeedMatch> MATCH_ORDER = (a, b) -> {
		int scoreCmp = Integer.compare(b.score, a.score);
		if (scoreCmp != 0) return scoreCmp;
		return Long.compare(a.seed, b.seed);
	};

	private SeedFinder() {
	}

	// ========================================================================
	// Public Data Models & Callbacks
	// ========================================================================

	public static class Criteria {
		public String mode = SeedEntry.MODE_CUSTOM;
		public int maxDepth = 5;
		public int maxAttempts = 500;
		public int maxResults = 10;
		/** Starting seed; if negative, a random starting seed is chosen per search. */
		public long startSeed = -1L;
		/** Optional item/category keyword (e.g. Ring, Wand, Artifact, Haste, Plate, Healing, Strength). */
		public String itemKeyword = "";
		/** Optional {@link Level.Feeling} name filter (e.g. GRASS, WATER, DARK, LARGE, TRAPS, SECRETS, CHASM). */
		public String feelingFilter = "";
		/** Optional config used for Randomizer mode deterministic rolls. */
		public CustomRunConfig config = null;
		/** Optional hunger rate average range for Randomizer mode (ignored when {@code <= 0}). */
		public float minHungerRate = 0.0f;
		public float maxHungerRate = 0.0f;
		/** Optional level size average range for Randomizer mode (ignored when {@code <= 0}). */
		public float minLevelSize = 0.0f;
		public float maxLevelSize = 0.0f;

		public Criteria() {
		}

		public Criteria copy() {
			Criteria c = new Criteria();
			c.mode = this.mode;
			c.maxDepth = this.maxDepth;
			c.maxAttempts = this.maxAttempts;
			c.maxResults = this.maxResults;
			c.startSeed = this.startSeed;
			c.itemKeyword = this.itemKeyword;
			c.feelingFilter = this.feelingFilter;
			if (this.config != null) {
				try {
					c.config = this.config.snapshot();
				} catch (Throwable ignored) {
					c.config = this.config;
				}
			}
			c.minHungerRate = this.minHungerRate;
			c.maxHungerRate = this.maxHungerRate;
			c.minLevelSize = this.minLevelSize;
			c.maxLevelSize = this.maxLevelSize;
			c.sanitize();
			return c;
		}

		public void sanitize() {
			mode = SeedEntry.normalizeMode(mode);
			if (SeedEntry.MODE_BOTH.equals(mode)) {
				mode = SeedEntry.MODE_CUSTOM;
			}
			maxDepth = Math.max(1, Math.min(5, maxDepth));
			maxAttempts = Math.max(1, Math.min(10000, maxAttempts));
			maxResults = Math.max(1, Math.min(50, maxResults));
			itemKeyword = itemKeyword == null ? "" : itemKeyword.trim();
			if ("any".equalsIgnoreCase(itemKeyword)) {
				itemKeyword = "";
			}
			feelingFilter = feelingFilter == null ? "" : feelingFilter.trim().toUpperCase(Locale.ROOT);
			if ("ANY".equals(feelingFilter)) {
				feelingFilter = "";
			}
			if (Float.isNaN(minHungerRate) || Float.isInfinite(minHungerRate) || minHungerRate < 0f) {
				minHungerRate = 0f;
			}
			if (Float.isNaN(maxHungerRate) || Float.isInfinite(maxHungerRate) || maxHungerRate < 0f) {
				maxHungerRate = 0f;
			}
			if (minHungerRate > 0f && maxHungerRate > 0f && minHungerRate > maxHungerRate) {
				float tmp = minHungerRate;
				minHungerRate = maxHungerRate;
				maxHungerRate = tmp;
			}
			if (Float.isNaN(minLevelSize) || Float.isInfinite(minLevelSize) || minLevelSize < 0f) {
				minLevelSize = 0f;
			}
			if (Float.isNaN(maxLevelSize) || Float.isInfinite(maxLevelSize) || maxLevelSize < 0f) {
				maxLevelSize = 0f;
			}
			if (minLevelSize > 0f && maxLevelSize > 0f && minLevelSize > maxLevelSize) {
				float tmp = minLevelSize;
				minLevelSize = maxLevelSize;
				maxLevelSize = tmp;
			}
		}
	}

	public static class SeedMatch {
		public final long seed;
		public final String seedCode;
		public final int score;
		public final List<String> highlights;
		public final String summary;
		public final Map<String, String> potionColors;
		public final Map<String, String> scrollRunes;
		public final Map<String, String> ringGems;
		public final List<String> floorFeelings;
		public final List<String> earlyDrops;
		public final float avgHungerRate;
		public final float avgLevelSize;

		public SeedMatch(long seed,
						 String seedCode,
						 int score,
						 List<String> highlights,
						 String summary,
						 Map<String, String> potionColors,
						 Map<String, String> scrollRunes,
						 Map<String, String> ringGems,
						 List<String> floorFeelings,
						 List<String> earlyDrops,
						 float avgHungerRate,
						 float avgLevelSize) {
			this.seed = seed;
			this.seedCode = seedCode;
			this.score = score;
			this.highlights = Collections.unmodifiableList(new ArrayList<>(highlights));
			this.summary = summary == null ? "" : summary;
			this.potionColors = Collections.unmodifiableMap(new LinkedHashMap<>(potionColors));
			this.scrollRunes = Collections.unmodifiableMap(new LinkedHashMap<>(scrollRunes));
			this.ringGems = Collections.unmodifiableMap(new LinkedHashMap<>(ringGems));
			this.floorFeelings = Collections.unmodifiableList(new ArrayList<>(floorFeelings));
			this.earlyDrops = Collections.unmodifiableList(new ArrayList<>(earlyDrops));
			this.avgHungerRate = avgHungerRate;
			this.avgLevelSize = avgLevelSize;
		}
	}

	public interface ProgressCallback {
		void onProgress(int tested, int total, int found);
	}

	public interface ResultCallback {
		void onComplete(List<SeedMatch> matches, int tested, boolean cancelled);
	}

	public static final class SearchHandle {
		private final AtomicBoolean cancelled;
		private final AtomicBoolean running = new AtomicBoolean(true);
		private volatile Thread worker;

		SearchHandle(AtomicBoolean cancelled) {
			this.cancelled = cancelled;
		}

		void attach(Thread worker) {
			this.worker = worker;
		}

		void finish() {
			running.set(false);
		}

		public void cancel() {
			cancelled.set(true);
		}

		public boolean isCancelled() {
			return cancelled.get();
		}

		public boolean isRunning() {
			return running.get();
		}

		public void join(long timeoutMillis) throws InterruptedException {
			Thread t = worker;
			if (t != null) {
				t.join(Math.max(0L, timeoutMillis));
			}
		}
	}

	// ========================================================================
	// Public Scanning API
	// ========================================================================

	public static List<SeedMatch> find(Criteria criteria) {
		return find(criteria, null, null);
	}

	/**
	 * Synchronously scans up to {@code criteria.maxAttempts} seeds and returns matching seeds
	 * sorted by descending relevance score (tie-broken by ascending seed value).
	 */
	public static List<SeedMatch> find(Criteria criteria,
									   ProgressCallback progress,
									   AtomicBoolean cancelled) {
		Criteria c = criteria == null ? new Criteria() : criteria.copy();
		c.sanitize();

		long baseSeed;
		if (c.startSeed >= 0L) {
			baseSeed = SeedEntry.clampSeed(c.startSeed);
		} else {
			baseSeed = Math.floorMod(new java.util.Random().nextLong(), DungeonSeed.TOTAL_SEEDS);
		}

		List<SeedMatch> matches = new ArrayList<>();
		int reportInterval = Math.max(1, c.maxAttempts / 25);
		int tested = 0;

		for (int i = 0; i < c.maxAttempts; i++) {
			if (cancelled != null && cancelled.get()) {
				break;
			}
			long candidate = SeedEntry.clampSeed(baseSeed + i);
			tested++;

			SeedMatch match = evaluateSeed(candidate, c);
			if (match != null) {
				matches.add(match);
			}

			if (progress != null && (tested % reportInterval == 0 || tested == c.maxAttempts)) {
				progress.onProgress(tested, c.maxAttempts, matches.size());
			}
		}

		matches.sort(MATCH_ORDER);
		if (matches.size() > c.maxResults) {
			matches = new ArrayList<>(matches.subList(0, c.maxResults));
		}
		if (progress != null && tested > 0 && tested % reportInterval != 0 && tested != c.maxAttempts) {
			progress.onProgress(tested, c.maxAttempts, matches.size());
		}
		return matches;
	}

	/**
	 * Launches an asynchronous seed scan on a daemon thread with clean cancellation.
	 * Note: callbacks are invoked on the worker thread; UI callers should marshal to
	 * {@code Game.runOnRenderThread(...)} when touching scene/window widgets.
	 */
	public static SearchHandle startAsync(Criteria criteria,
										  ProgressCallback progress,
										  ResultCallback result) {
		final Criteria snapshot = criteria == null ? new Criteria() : criteria.copy();
		snapshot.sanitize();
		final AtomicBoolean cancelled = new AtomicBoolean(false);
		final SearchHandle handle = new SearchHandle(cancelled);

		Thread thread = new Thread(() -> {
			List<SeedMatch> matches = Collections.emptyList();
			int tested = 0;
			try {
				int[] testedCounter = new int[1];
				ProgressCallback wrappedProgress = (t, total, found) -> {
					testedCounter[0] = t;
					if (progress != null) {
						progress.onProgress(t, total, found);
					}
				};
				matches = find(snapshot, wrappedProgress, cancelled);
				tested = testedCounter[0];
			} finally {
				handle.finish();
				if (result != null) {
					result.onComplete(matches, tested, cancelled.get());
				}
			}
		}, "spd-seed-finder");
		thread.setDaemon(true);
		handle.attach(thread);
		thread.start();
		return handle;
	}

	/**
	 * Evaluates a single seed deterministically against {@code criteria}.
	 * Returns {@code null} when hard filters exclude the seed.
	 */
	public static SeedMatch evaluateSeed(long rawSeed, Criteria rawCriteria) {
		Criteria c = rawCriteria == null ? new Criteria() : rawCriteria;
		long seed = SeedEntry.clampSeed(rawSeed);
		String seedCode = SeedEntry.safeSeedCode(seed);
		int maxDepth = Math.max(1, Math.min(5, c.maxDepth));

		// 1. Reproduce Dungeon.init(): Random.pushGenerator(seed + 1)
		java.util.Random initRng = createScrambledRng(seed + 1L);

		Map<String, String> scrollRunes = rollItemLabels(initRng, Generator.Category.SCROLL.classes, SCROLL_RUNES);
		Map<String, String> potionColors = rollItemLabels(initRng, Generator.Category.POTION.classes, POTION_COLORS);
		Map<String, String> ringGems = rollItemLabels(initRng, Generator.Category.RING.classes, RING_GEMS);

		// Consume SpecialRoom.initForRun() and SecretRoom.initForRun() RNG calls identically
		consumeRoomInitRng(initRng);

		// Reproduce Generator.fullReset()
		Generator.Category[] categories = Generator.Category.values();
		Map<Generator.Category, Long> catSeeds = new LinkedHashMap<>();
		Map<Generator.Category, Boolean> catUsing2nd = new LinkedHashMap<>();

		initRng.nextInt(2); // usingFirstDeck
		for (Generator.Category cat : categories) {
			boolean using2nd = false;
			if (cat.defaultProbs2 != null) {
				boolean rolled = initRng.nextInt(2) == 0;
				using2nd = !rolled; // Generator.reset(cat) flips using2ndProbs once
			}
			catUsing2nd.put(cat, using2nd);
			if (cat.defaultProbs != null) {
				catSeeds.put(cat, initRng.nextLong());
			}
		}

		// 2. Reproduce Dungeon.seedForDepth(d, 0) & Level.create() feelings / guaranteed drops
		List<String> floorFeelings = new ArrayList<>();
		List<String> guaranteedDrops = new ArrayList<>();
		int posCount = 0;
		int souCount = 0;
		int asCount = 0;
		boolean intStoneDropped = false;
		boolean trinketCataDropped = false;

		for (int d = 1; d <= maxDepth; d++) {
			long depthSeed = computeSeedForDepth(seed, d, 0);
			java.util.Random levelRng = createScrambledRng(depthSeed);

			if (d != 5) { // non-boss floor
				int floorThisSet = d % 5;

				// posNeeded()
				int posLeftThisSet = 2 - (posCount - (d / 5) * 2);
				if (posLeftThisSet > 0) {
					int targetPosLeft = 2 - floorThisSet / 2;
					if (floorThisSet % 2 == 1 && levelRng.nextInt(2) == 0) {
						targetPosLeft--;
					}
					if (targetPosLeft < posLeftThisSet) {
						posCount++;
						guaranteedDrops.add("F" + d + ": Potion of Strength");
					}
				}

				// souNeeded()
				int souLeftThisSet = 3 - (souCount - (d / 5) * 3);
				if (souLeftThisSet > 0 && levelRng.nextInt(5 - floorThisSet) < souLeftThisSet) {
					souCount++;
					guaranteedDrops.add("F" + d + ": Scroll of Upgrade");
				}

				// asNeeded()
				int asLeftThisSet = 1 - (asCount - (d / 5));
				if (asLeftThisSet > 0 && levelRng.nextInt(5 - floorThisSet) < asLeftThisSet) {
					asCount++;
					guaranteedDrops.add("F" + d + ": Arcane Stylus");
				}

				// enchStoneNeeded() only rolls on region > 1 (d >= 5)

				// intStoneNeeded()
				if (d < 5 && !intStoneDropped && levelRng.nextInt(4 - d) == 0) {
					intStoneDropped = true;
					guaranteedDrops.add("F" + d + ": Stone of Intuition");
				}

				// trinketCataNeeded()
				if (d < 5 && !trinketCataDropped && levelRng.nextInt(4 - d) == 0) {
					trinketCataDropped = true;
					guaranteedDrops.add("F" + d + ": Trinket Catalyst");
				}

				if (d > 1) {
					Level.Feeling feeling = rollFeeling(levelRng);
					floorFeelings.add(feeling.name());
				} else {
					floorFeelings.add(Level.Feeling.NONE.name());
				}
			} else {
				floorFeelings.add(Level.Feeling.NONE.name());
			}
		}

		// 3. Preview early deterministic deck drops using each category's real seed
		List<String> earlyDrops = new ArrayList<>();
		List<String> rings = previewDeck(Generator.Category.RING, catSeeds, catUsing2nd, 2);
		List<String> artifacts = previewDeck(Generator.Category.ARTIFACT, catSeeds, catUsing2nd, 2);
		List<String> wands = previewDeck(Generator.Category.WAND, catSeeds, catUsing2nd, 2);
		List<String> trinkets = previewDeck(Generator.Category.TRINKET, catSeeds, catUsing2nd, 1);
		List<String> potions = previewDeck(Generator.Category.POTION, catSeeds, catUsing2nd, 2);
		List<String> scrolls = previewDeck(Generator.Category.SCROLL, catSeeds, catUsing2nd, 2);
		List<String> weapons = previewWeapons(seed, catSeeds, catUsing2nd, 2);
		List<String> armors = previewArmors(seed, 2);

		for (String s : rings) earlyDrops.add("Ring: " + s);
		for (String s : artifacts) earlyDrops.add("Artifact: " + s);
		for (String s : wands) earlyDrops.add("Wand: " + s);
		for (String s : trinkets) earlyDrops.add("Trinket: " + s);
		for (String s : weapons) earlyDrops.add("Weapon: " + s);
		for (String s : armors) earlyDrops.add("Armor: " + s);
		for (String s : potions) earlyDrops.add("Potion: " + s);
		for (String s : scrolls) earlyDrops.add("Scroll: " + s);

		// 4. Randomizer deterministic per-floor multipliers
		boolean isRandomizer = SeedEntry.MODE_RANDOMIZER.equalsIgnoreCase(c.mode);
		CustomRunConfig.RandomizationModifiers rand =
				(c.config != null && c.config.randomization != null) ? c.config.randomization : null;

		float avgHunger = 1.0f;
		float minHunger = 1.0f;
		float maxHunger = 1.0f;
		boolean hasHungerFilter = false;
		if (isRandomizer && rand != null && rand.randomHunger) {
			float sum = 0f;
			minHunger = Float.MAX_VALUE;
			maxHunger = Float.MIN_VALUE;
			for (int d = 1; d <= maxDepth; d++) {
				float r = MechanicalRandomizer.getRandomizedHungerRate(rand, seed, d);
				sum += r;
				if (r < minHunger) minHunger = r;
				if (r > maxHunger) maxHunger = r;
			}
			avgHunger = Math.round((sum / maxDepth) * 100f) / 100f;
			if (c.minHungerRate > 0f && avgHunger < c.minHungerRate - 0.0001f) {
				return null;
			}
			if (c.maxHungerRate > 0f && avgHunger > c.maxHungerRate + 0.0001f) {
				return null;
			}
			hasHungerFilter = (c.minHungerRate > 0f || c.maxHungerRate > 0f);
		}

		float avgSize = 1.0f;
		float minSize = 1.0f;
		float maxSize = 1.0f;
		boolean hasSizeFilter = false;
		if (isRandomizer && rand != null && rand.randomLevelSize) {
			float sum = 0f;
			minSize = Float.MAX_VALUE;
			maxSize = Float.MIN_VALUE;
			for (int d = 1; d <= maxDepth; d++) {
				float r = MechanicalRandomizer.getRandomizedLevelSize(rand, seed, d);
				sum += r;
				if (r < minSize) minSize = r;
				if (r > maxSize) maxSize = r;
			}
			avgSize = Math.round((sum / maxDepth) * 100f) / 100f;
			if (c.minLevelSize > 0f && avgSize < c.minLevelSize - 0.0001f) {
				return null;
			}
			if (c.maxLevelSize > 0f && avgSize > c.maxLevelSize + 0.0001f) {
				return null;
			}
			hasSizeFilter = (c.minLevelSize > 0f || c.maxLevelSize > 0f);
		}

		// 5. Hard Feeling Filter
		String feelingFilter = c.feelingFilter == null ? "" : c.feelingFilter.trim().toUpperCase(Locale.ROOT);
		int feelingFloorMatch = -1;
		if (!feelingFilter.isEmpty() && !"ANY".equals(feelingFilter)) {
			for (int i = 0; i < floorFeelings.size(); i++) {
				if (feelingFilter.equals(floorFeelings.get(i))) {
					feelingFloorMatch = i + 1;
					break;
				}
			}
			if (feelingFloorMatch < 0) {
				return null;
			}
		}

		// 6. Hard Item / Category Keyword Filter + Relevance Scoring
		int score = 10;
		List<String> highlights = new ArrayList<>();
		String keyword = c.itemKeyword == null ? "" : c.itemKeyword.trim().toLowerCase(Locale.ROOT);
		if ("any".equals(keyword)) keyword = "";

		if (!keyword.isEmpty()) {
			int matchedHits = 0;
			// Check early deck drops first
			for (int i = 0; i < earlyDrops.size(); i++) {
				String drop = earlyDrops.get(i);
				if (matchesKeyword(drop, keyword)) {
					matchedHits++;
					score += 40;
					if (highlights.size() < 4) {
						highlights.add(drop);
					}
				}
			}
			// Check guaranteed floor drops
			for (String gDrop : guaranteedDrops) {
				if (matchesKeyword(gDrop, keyword)) {
					matchedHits++;
					score += 25;
					if (highlights.size() < 4) {
						highlights.add(gDrop);
					}
				}
			}
			// Check potion/scroll/ring color/rune/gem labels (e.g. "crimson", "kaunan", "ruby")
			if (matchedHits == 0) {
				matchedHits += checkLabelMatches(potionColors, keyword, highlights);
				matchedHits += checkLabelMatches(scrollRunes, keyword, highlights);
				matchedHits += checkLabelMatches(ringGems, keyword, highlights);
				score += matchedHits * 30;
			}
			if (matchedHits == 0) {
				return null;
			}
		} else {
			// No specific keyword: highlight standout natural rolls
			if (!rings.isEmpty()) highlights.add("Ring: " + rings.get(0));
			if (!artifacts.isEmpty()) highlights.add("Artifact: " + artifacts.get(0));
			if (!wands.isEmpty()) highlights.add("Wand: " + wands.get(0));
		}

		// Bonus score for strong early items
		score += scoreDesirableRolls(rings, artifacts, wands, weapons, armors, potions, scrolls);

		// Add feeling highlight
		if (feelingFloorMatch > 0) {
			score += 35;
			highlights.add("F" + feelingFloorMatch + ": " + formatEnumName(feelingFilter));
		} else {
			for (int i = 0; i < floorFeelings.size(); i++) {
				String f = floorFeelings.get(i);
				if (!Level.Feeling.NONE.name().equals(f)) {
					score += 5;
					if (highlights.size() < 4) {
						highlights.add("F" + (i + 1) + ": " + formatEnumName(f));
					}
					break;
				}
			}
		}

		// Add Randomizer highlights
		if (isRandomizer && rand != null && rand.randomHunger) {
			score += hasHungerFilter ? 30 : 5;
			highlights.add(String.format(Locale.US, "Hunger %.1fx (%.1f-%.1f)", avgHunger, minHunger, maxHunger));
		}
		if (isRandomizer && rand != null && rand.randomLevelSize) {
			score += hasSizeFilter ? 30 : 5;
			highlights.add(String.format(Locale.US, "Size %.1fx (%.1f-%.1f)", avgSize, minSize, maxSize));
		}

		// Always include key potion/scroll ID clue if space permits
		String healingColor = potionColors.get("Potion of Healing");
		if (healingColor != null && highlights.size() < 5) {
			highlights.add("Healing=" + healingColor);
		}
		String strColor = potionColors.get("Potion of Strength");
		if (strColor != null && highlights.size() < 5) {
			highlights.add("Strength=" + strColor);
		}

		String summary = buildSummary(highlights);
		return new SeedMatch(
				seed, seedCode, score, highlights, summary,
				potionColors, scrollRunes, ringGems, floorFeelings, earlyDrops,
				avgHunger, avgSize
		);
	}

	/**
	 * Formats a class name like {@code RingOfHaste} into {@code "Ring of Haste"}.
	 */
	public static String formatItemName(Class<?> cls) {
		if (cls == null) return "";
		String simple = cls.getSimpleName();
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < simple.length(); i++) {
			char ch = simple.charAt(i);
			if (i > 0 && Character.isUpperCase(ch) && !Character.isUpperCase(simple.charAt(i - 1))) {
				sb.append(' ');
			}
			sb.append(ch);
		}
		return sb.toString()
				.replace(" Of ", " of ")
				.replace(" The ", " the ")
				.trim();
	}

	// ========================================================================
	// Exact SPD RNG Reproduction (local instances only — zero global mutation)
	// ========================================================================

	/** Exact MX3 seed scrambler matching {@code com.watabou.utils.Random.scrambleSeed}. */
	static long scrambleSeed(long seed) {
		seed ^= seed >>> 32;
		seed *= 0xbea225f9eb34556dL;
		seed ^= seed >>> 29;
		seed *= 0xbea225f9eb34556dL;
		seed ^= seed >>> 32;
		seed *= 0xbea225f9eb34556dL;
		seed ^= seed >>> 29;
		return seed;
	}

	private static java.util.Random createScrambledRng(long seed) {
		return new java.util.Random(scrambleSeed(seed));
	}

	private static long computeSeedForDepth(long seed, int depth, int branch) {
		int lookAhead = depth + 30 * branch;
		java.util.Random rng = createScrambledRng(seed);
		for (int i = 0; i < lookAhead; i++) {
			rng.nextLong();
		}
		return rng.nextLong();
	}

	private static Map<String, String> rollItemLabels(java.util.Random rng, Class<?>[] classes, String[] labels) {
		Map<String, String> result = new LinkedHashMap<>();
		if (classes == null || labels == null) return result;
		ArrayList<String> left = new ArrayList<>(Arrays.asList(labels));
		for (Class<?> cls : classes) {
			if (left.isEmpty()) break;
			int idx = rng.nextInt(left.size());
			result.put(formatItemName(cls), left.remove(idx));
		}
		return result;
	}

	private static void consumeRoomInitRng(java.util.Random rng) {
		// SpecialRoom.initForRun(): shuffle EQUIP_SPECIALS (9), then CONSUMABLE_SPECIALS (10)
		Collections.shuffle(Arrays.asList(new Integer[SPECIAL_EQUIP_COUNT]), rng);
		Collections.shuffle(Arrays.asList(new Integer[SPECIAL_CONSUMABLE_COUNT]), rng);

		// SecretRoom.initForRun(): 5 region floats, then shuffle ALL_SECRETS (12)
		for (int i = 0; i < SECRET_REGION_COUNT; i++) {
			rng.nextFloat();
		}
		Collections.shuffle(Arrays.asList(new Integer[SECRET_ROOM_COUNT]), rng);
	}

	private static Level.Feeling rollFeeling(java.util.Random rng) {
		switch (rng.nextInt(14)) {
			case 0: return Level.Feeling.CHASM;
			case 1: return Level.Feeling.WATER;
			case 2: return Level.Feeling.GRASS;
			case 3: return Level.Feeling.DARK;
			case 4: return Level.Feeling.LARGE;
			case 5: return Level.Feeling.TRAPS;
			case 6: return Level.Feeling.SECRETS;
			default:
				// Match Level.create(): two consistent floats for MossyClump / TrapMechanism
				rng.nextFloat();
				rng.nextFloat();
				return Level.Feeling.NONE;
		}
	}

	private static int chances(java.util.Random rng, float[] probs) {
		float sum = 0f;
		for (float p : probs) {
			sum += Math.max(0f, p);
		}
		if (sum <= 0f) return -1;
		float val = rng.nextFloat() * sum;
		sum = 0f;
		for (int i = 0; i < probs.length; i++) {
			sum += Math.max(0f, probs[i]);
			if (val < sum) return i;
		}
		return -1;
	}

	private static List<String> previewDeck(Generator.Category cat,
											Map<Generator.Category, Long> catSeeds,
											Map<Generator.Category, Boolean> catUsing2nd,
											int count) {
		List<String> out = new ArrayList<>();
		Long catSeed = catSeeds.get(cat);
		if (catSeed == null || cat.defaultProbs == null || cat.classes == null) {
			return out;
		}
		boolean using2nd = Boolean.TRUE.equals(catUsing2nd.get(cat));
		float[] probs = (cat.defaultProbs2 != null && using2nd)
				? cat.defaultProbs2.clone()
				: cat.defaultProbs.clone();

		for (int dropped = 0; dropped < count; dropped++) {
			java.util.Random rng = createScrambledRng(catSeed);
			for (int k = 0; k < dropped; k++) {
				rng.nextLong();
			}
			int idx = chances(rng, probs);
			if (idx == -1) {
				if (cat == Generator.Category.ARTIFACT) {
					break; // artifacts don't reset
				}
				if (cat.defaultProbs2 != null) {
					using2nd = !using2nd;
					probs = using2nd ? cat.defaultProbs2.clone() : cat.defaultProbs.clone();
				} else {
					probs = cat.defaultProbs.clone();
				}
				idx = chances(rng, probs);
			}
			if (idx < 0 || idx >= cat.classes.length) break;
			probs[idx]--;
			out.add(formatItemName(cat.classes[idx]));
		}
		return out;
	}

	private static List<String> previewWeapons(long seed,
											   Map<Generator.Category, Long> catSeeds,
											   Map<Generator.Category, Boolean> catUsing2nd,
											   int count) {
		List<String> out = new ArrayList<>();
		java.util.Random tierRng = createScrambledRng(computeSeedForDepth(seed, 1, 0) ^ 0x5A17L);
		Generator.Category[] tiers = {
				Generator.Category.WEP_T1,
				Generator.Category.WEP_T2,
				Generator.Category.WEP_T3,
				Generator.Category.WEP_T4,
				Generator.Category.WEP_T5
		};
		for (int i = 0; i < count; i++) {
			int tierIdx = chances(tierRng, FLOOR_SET_TIER_PROBS[0]);
			if (tierIdx < 0 || tierIdx >= tiers.length) tierIdx = 1;
			List<String> rolled = previewDeck(tiers[tierIdx], catSeeds, catUsing2nd, 1);
			if (!rolled.isEmpty()) {
				out.add(rolled.get(0) + " (T" + (tierIdx + 1) + ")");
			}
		}
		return out;
	}

	private static List<String> previewArmors(long seed, int count) {
		List<String> out = new ArrayList<>();
		Class<?>[] armorClasses = Generator.Category.ARMOR.classes;
		if (armorClasses == null) return out;
		java.util.Random tierRng = createScrambledRng(computeSeedForDepth(seed, 1, 0) ^ 0xA240L);
		for (int i = 0; i < count; i++) {
			int idx = chances(tierRng, FLOOR_SET_TIER_PROBS[0]);
			if (idx >= 0 && idx < armorClasses.length) {
				out.add(formatItemName(armorClasses[idx]) + " (T" + (idx + 1) + ")");
			}
		}
		return out;
	}

	// ========================================================================
	// Matching & Scoring Helpers
	// ========================================================================

	private static boolean matchesKeyword(String text, String lowerKeyword) {
		if (text == null || lowerKeyword.isEmpty()) return false;
		String lower = text.toLowerCase(Locale.ROOT);
		if (lower.contains(lowerKeyword)) return true;

		// Handle common shorthand aliases
		if ("sou".equals(lowerKeyword) && lower.contains("upgrade")) return true;
		if ("pos".equals(lowerKeyword) && lower.contains("strength")) return true;
		if ("poh".equals(lowerKeyword) && lower.contains("healing")) return true;
		if ("row".equals(lowerKeyword) && lower.contains("wealth")) return true;
		if ("roh".equals(lowerKeyword) && lower.contains("haste")) return true;
		if ("ross".equals(lowerKeyword) && lower.contains("sharpshooting")) return true;
		return false;
	}

	private static int checkLabelMatches(Map<String, String> labelMap, String keyword, List<String> highlights) {
		int hits = 0;
		for (Map.Entry<String, String> e : labelMap.entrySet()) {
			String item = e.getKey();
			String label = e.getValue();
			if (label != null && label.toLowerCase(Locale.ROOT).equals(keyword)) {
				hits++;
				if (highlights.size() < 4) {
					highlights.add(item + "=" + label);
				}
			}
		}
		return hits;
	}

	private static int scoreDesirableRolls(List<String> rings,
										   List<String> artifacts,
										   List<String> wands,
										   List<String> weapons,
										   List<String> armors,
										   List<String> potions,
										   List<String> scrolls) {
		int bonus = 0;
		for (String r : rings) {
			if (r.contains("Haste") || r.contains("Wealth") || r.contains("Sharpshooting")
					|| r.contains("Might") || r.contains("Arcana") || r.contains("Force")) {
				bonus += 15;
			}
		}
		for (String a : artifacts) {
			if (a.contains("Chains") || a.contains("Hourglass") || a.contains("Chalice")
					|| a.contains("Armband") || a.contains("Rose")) {
				bonus += 12;
			}
		}
		for (String w : wands) {
			if (w.contains("Fireblast") || w.contains("Corrosion") || w.contains("Lightning")
					|| w.contains("Disintegration") || w.contains("Blast Wave") || w.contains("Regrowth")) {
				bonus += 10;
			}
		}
		for (String wep : weapons) {
			if (wep.contains("(T5)")) bonus += 18;
			else if (wep.contains("(T4)")) bonus += 12;
			else if (wep.contains("(T3)")) bonus += 6;
		}
		for (String arm : armors) {
			if (arm.contains("(T5)")) bonus += 16;
			else if (arm.contains("(T4)")) bonus += 10;
			else if (arm.contains("(T3)")) bonus += 5;
		}
		for (String p : potions) {
			if (p.contains("Healing")) bonus += 6;
			if (p.contains("Experience")) bonus += 10;
		}
		for (String s : scrolls) {
			if (s.contains("Transmutation")) bonus += 10;
			if (s.contains("Identify") || s.contains("Remove Curse")) bonus += 4;
		}
		return bonus;
	}

	private static String formatEnumName(String upper) {
		if (upper == null || upper.isEmpty()) return "";
		String lower = upper.toLowerCase(Locale.ROOT);
		return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
	}

	private static String buildSummary(List<String> highlights) {
		StringBuilder sb = new StringBuilder();
		int limit = Math.min(3, highlights.size());
		for (int i = 0; i < limit; i++) {
			if (i > 0) sb.append(" | ");
			sb.append(highlights.get(i));
		}
		return sb.toString();
	}
}
