package com.mrorangemist.xaeroaddon.client;

import java.util.Map;
import java.util.Set;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class BiomeRules {

	private record Rule(boolean allowMode, Set<String> biomes) {
	}

	private static final Set<String> OCEAN_BIOMES = Set.of(
			"ocean", "deep_ocean", "warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean",
			"cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean");

	private static final Set<String> BEACH_BIOMES = Set.of("beach", "snowy_beach", "stony_shore");

	private static final Map<String, Rule> RULES = Map.ofEntries(
			Map.entry("swamp_huts", new Rule(true, Set.of("swamp", "mangrove_swamp"))),
			Map.entry("jungle_temples", new Rule(true,
					Set.of("jungle", "sparse_jungle", "bamboo_jungle", "jungle_hills"))),
			Map.entry("desert_pyramids", new Rule(true, Set.of("desert"))),
			Map.entry("igloos", new Rule(true, Set.of(
					"snowy_plains", "snowy_taiga", "snowy_taiga_hills", "snowy_slopes", "ice_spikes",
					"frozen_peaks", "jagged_peaks", "grove"))),
			Map.entry("ocean_monuments", new Rule(true, Set.of(
					"deep_ocean", "deep_lukewarm_ocean", "deep_cold_ocean", "deep_frozen_ocean"))),
			Map.entry("ocean_ruins", new Rule(true, union(OCEAN_BIOMES, BEACH_BIOMES))),
			Map.entry("shipwrecks", new Rule(true, union(OCEAN_BIOMES, BEACH_BIOMES))),
			Map.entry("buried_treasures", new Rule(true, BEACH_BIOMES)),
			Map.entry("woodland_mansions", new Rule(true, Set.of("dark_forest"))),
			Map.entry("villages", new Rule(true, Set.of(
					"plains", "sunflower_plains", "snowy_plains", "savanna", "savanna_plateau",
					"windswept_savanna", "desert", "taiga", "snowy_taiga", "snowy_taiga_hills"))),
			Map.entry("pillager_outposts", new Rule(false, union(OCEAN_BIOMES, Set.of("river", "frozen_river")))),
			Map.entry("trail_ruins", new Rule(true, Set.of(
					"taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga",
					"old_growth_birch_forest", "jungle", "desert"))),
			Map.entry("ancient_cities", new Rule(true, Set.of("deep_dark"))),
			Map.entry("nether_fossils", new Rule(true, Set.of("soul_sand_valley"))),
			Map.entry("bastion_remnant", new Rule(false, Set.of("basalt_deltas"))));

	private record CacheKey(int blockX, int blockZ, boolean tileLoaded, String setId) {
	}

	private static final java.util.concurrent.ConcurrentHashMap<CacheKey, Boolean> RENDER_VALIDATION =
			new java.util.concurrent.ConcurrentHashMap<>();
	private static volatile long renderValidationSeed = Long.MIN_VALUE;

	private static int hiddenCount;
	private static boolean lastComputeHadData;
	private static boolean lastComputeOffline;

	private static Set<String> union(Set<String> a, Set<String> b) {
		java.util.HashSet<String> result = new java.util.HashSet<>(a);
		result.addAll(b);
		return Set.copyOf(result);
	}

	private static int sampleY(String setId) {
		if ("ancient_cities".equals(setId)) {
			return -50;
		}
		return 64;
	}

	public static boolean validate(String setId, String icon, int blockX, int blockZ, ResourceKey<Level> dim) {
		Rule rule = ruleFor(setId, icon);
		if (rule == null) {
			return true;
		}
		String biome = biomeName(setId, blockX, blockZ, dim);
		if (biome == null) {
			return true;
		}
		boolean matches = rule.allowMode() == rule.biomes().contains(biome);
		if (!matches) {
			hiddenCount++;
		}
		return matches;
	}

	public static boolean validateRender(long seed, String setId, String icon, int blockX, int blockZ,
			ResourceKey<Level> dim) {
		Rule rule = ruleFor(setId, icon);
		if (rule == null) {
			return true;
		}
		if (renderValidationSeed != seed) {
			RENDER_VALIDATION.clear();
			renderValidationSeed = seed;
		}
		boolean tileLoaded = XaeroBiomeSource.available() && XaeroBiomeSource.biomeAt(blockX, blockZ) != null;
		CacheKey cacheKey = new CacheKey(blockX, blockZ, tileLoaded, setId);
		Boolean cached = RENDER_VALIDATION.get(cacheKey);
		if (cached != null) {
			return cached;
		}
		String biome;
		if (tileLoaded) {
			biome = XaeroBiomeSource.biomeAt(blockX, blockZ);
		} else if (BiomePredictor.available()) {
			net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> holder =
					BiomePredictor.biomeAt(dim, blockX, blockZ, sampleY(setId));
			biome = holder == null ? null : holder.unwrapKey().map(k -> k.identifier().getPath()).orElse(null);
		} else {
			biome = null;
		}
		boolean result = biome == null || rule.allowMode() == rule.biomes().contains(biome);
		RENDER_VALIDATION.put(cacheKey, result);
		return result;
	}

	private static Rule ruleFor(String setId, String icon) {
		Rule rule = RULES.get(icon != null ? icon : setId);
		if (rule == null) {
			rule = RULES.get(setId);
		}
		return rule;
	}

	private static String biomeName(String setId, int blockX, int blockZ, ResourceKey<Level> dim) {
		if (BiomePredictor.available()) {
			net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> holder =
					BiomePredictor.biomeAt(dim, blockX, blockZ, sampleY(setId));
			if (holder != null) {
				lastComputeOffline = true;
				return holder.unwrapKey().map(k -> k.identifier().getPath()).orElse(null);
			}
			return null;
		}
		lastComputeOffline = false;
		return XaeroBiomeSource.biomeAt(blockX, blockZ);
	}

	public static boolean offlineBiomes() {
		return lastComputeOffline;
	}

	public static void resetCounters() {
		hiddenCount = 0;
	}

	public static int hiddenCount() {
		return hiddenCount;
	}

	public static void setLastComputeHadData(boolean value) {
		lastComputeHadData = value;
	}

	public static boolean lastComputeHadData() {
		return lastComputeHadData;
	}

	private BiomeRules() {
	}
}
