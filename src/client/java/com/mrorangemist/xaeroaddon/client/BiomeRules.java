package com.mrorangemist.xaeroaddon.client;

import java.util.Map;
import java.util.Set;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;

public final class BiomeRules {

	private record Rule(boolean allowMode, Set<String> biomes) {
	}

	private static final Set<String> BEACHES = Set.of("beach", "snowy_beach", "stony_shore");
	private static final Set<String> OCEANS = Set.of(
			"ocean", "deep_ocean", "warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean",
			"cold_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean");
	private static final Set<String> DEEP_OCEANS = Set.of(
			"deep_ocean", "deep_lukewarm_ocean", "deep_cold_ocean", "deep_frozen_ocean");
	private static final Set<String> TRIAL_CHAMBERS = Set.of(
			"mushroom_fields", "deep_frozen_ocean", "frozen_ocean", "deep_cold_ocean", "cold_ocean",
			"deep_ocean", "ocean", "deep_lukewarm_ocean", "lukewarm_ocean", "warm_ocean", "stony_shore",
			"swamp", "mangrove_swamp", "snowy_slopes", "snowy_plains", "snowy_beach",
			"windswept_gravelly_hills", "grove", "windswept_hills", "snowy_taiga", "windswept_forest",
			"taiga", "plains", "meadow", "beach", "forest", "old_growth_spruce_taiga", "flower_forest",
			"birch_forest", "dark_forest", "pale_garden", "savanna_plateau", "savanna", "jungle",
			"badlands", "desert", "wooded_badlands", "jagged_peaks", "stony_peaks", "frozen_river",
			"river", "ice_spikes", "dappled_forest", "old_growth_pine_taiga", "sunflower_plains",
			"old_growth_birch_forest", "sparse_jungle", "bamboo_jungle", "eroded_badlands",
			"windswept_savanna", "cherry_grove", "frozen_peaks", "dripstone_caves", "lush_caves",
			"sulfur_caves");
	private static final Set<String> MINESHAFTS = Set.of(
			"stony_shore", "mushroom_fields", "ice_spikes", "windswept_savanna", "desert", "savanna",
			"snowy_plains", "plains", "sunflower_plains", "swamp", "mangrove_swamp", "savanna_plateau",
			"dripstone_caves", "lush_caves", "sulfur_caves");
	private static final Set<String> RUINED_PORTALS = Set.of(
			"beach", "snowy_beach", "stony_shore", "river", "frozen_river",
			"taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga",
			"forest", "birch_forest", "dark_forest", "flower_forest", "old_growth_birch_forest",
			"pale_garden", "cherry_grove", "jungle", "sparse_jungle", "bamboo_jungle",
			"mushroom_fields", "ice_spikes", "dripstone_caves", "lush_caves", "sulfur_caves",
			"savanna", "snowy_plains", "plains", "sunflower_plains",
			"windswept_hills", "windswept_forest", "windswept_gravelly_hills",
			"jagged_peaks", "frozen_peaks", "stony_peaks", "grove", "meadow");

	private static final Map<String, Rule> RULES = Map.ofEntries(
			Map.entry("villages", new Rule(true, Set.of(
					"plains", "meadow", "desert", "savanna", "snowy_plains", "taiga"))),
			Map.entry("pillager_outposts", new Rule(true, Set.of(
					"desert", "plains", "savanna", "snowy_plains", "taiga", "grove",
					"windswept_hills", "jagged_peaks", "frozen_peaks", "stony_peaks",
					"snowy_slopes"))),
			Map.entry("desert_pyramids", new Rule(true, Set.of("desert"))),
			Map.entry("jungle_temples", new Rule(true, Set.of("jungle", "bamboo_jungle"))),
			Map.entry("swamp_huts", new Rule(true, Set.of("swamp"))),
			Map.entry("igloos", new Rule(true, Set.of("snowy_taiga", "snowy_plains", "snowy_slopes"))),
			Map.entry("ocean_monuments", new Rule(true, DEEP_OCEANS)),
			Map.entry("ocean_ruins", new Rule(true, union(OCEANS, BEACHES))),
			Map.entry("shipwrecks", new Rule(true, union(OCEANS, BEACHES))),
			Map.entry("buried_treasures", new Rule(true, BEACHES)),
			Map.entry("woodland_mansions", new Rule(true, Set.of("dark_forest"))),
			Map.entry("mineshafts", new Rule(true, MINESHAFTS)),
			Map.entry("ruined_portals", new Rule(true, RUINED_PORTALS)),
			Map.entry("trail_ruins", new Rule(true, Set.of(
					"taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga",
					"old_growth_birch_forest", "jungle"))),
			Map.entry("trial_chambers", new Rule(true, TRIAL_CHAMBERS)),
			Map.entry("ancient_cities", new Rule(true, Set.of("deep_dark"))),
			Map.entry("nether_fossils", new Rule(true, Set.of("soul_sand_valley"))),
			Map.entry("bastion_remnant", new Rule(true, Set.of(
					"crimson_forest", "nether_wastes", "soul_sand_valley", "warped_forest"))));

	private static final Set<String> CORNER_SAMPLE = Set.of("ancient_cities", "trial_chambers", "trail_ruins");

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

	private static int sampleBlockX(String setId, int chunkX) {
		return CORNER_SAMPLE.contains(setId) ? chunkX << 4 : (chunkX << 4) + 8;
	}

	private static int sampleBlockZ(String setId, int chunkZ) {
		return CORNER_SAMPLE.contains(setId) ? chunkZ << 4 : (chunkZ << 4) + 8;
	}

	private static int sampleY(long seed, String setId, int chunkX, int chunkZ) {
		return switch (setId) {
			case "ancient_cities" -> -27;
			case "trail_ruins" -> -15;
			case "trial_chambers" -> {
				WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
				random.setLargeFeatureSeed(seed, chunkX, chunkZ);
				yield -40 + random.nextInt(21);
			}
			default -> 64;
		};
	}

	public static boolean validate(long seed, String setId, String icon, int chunkX, int chunkZ,
			ResourceKey<Level> dim) {
		Rule rule = ruleFor(setId, icon);
		if (rule == null) {
			return true;
		}
		String biome = biomeName(seed, setId, chunkX, chunkZ, dim);
		if (biome == null) {
			return true;
		}
		boolean matches = rule.allowMode() == rule.biomes().contains(biome);
		if (!matches) {
			hiddenCount++;
		}
		return matches;
	}

	public static boolean validateRender(long seed, String setId, String icon, int chunkX, int chunkZ,
			ResourceKey<Level> dim) {
		Rule rule = ruleFor(setId, icon);
		if (rule == null) {
			return true;
		}
		if (renderValidationSeed != seed) {
			RENDER_VALIDATION.clear();
			renderValidationSeed = seed;
		}
		int sampleX = sampleBlockX(setId, chunkX);
		int sampleZ = sampleBlockZ(setId, chunkZ);
		boolean tileLoaded = XaeroBiomeSource.available() && XaeroBiomeSource.biomeAt(sampleX, sampleZ) != null;
		CacheKey cacheKey = new CacheKey(sampleX, sampleZ, tileLoaded, setId);
		Boolean cached = RENDER_VALIDATION.get(cacheKey);
		if (cached != null) {
			return cached;
		}
		String biome;
		if (tileLoaded) {
			biome = XaeroBiomeSource.biomeAt(sampleX, sampleZ);
		} else if (BiomePredictor.available()) {
			net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> holder =
					BiomePredictor.biomeAt(dim, sampleX, sampleZ, sampleY(seed, setId, chunkX, chunkZ));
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

	private static String biomeName(long seed, String setId, int chunkX, int chunkZ, ResourceKey<Level> dim) {
		if (BiomePredictor.available()) {
			net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> holder =
					BiomePredictor.biomeAt(dim, sampleBlockX(setId, chunkX), sampleBlockZ(setId, chunkZ),
							sampleY(seed, setId, chunkX, chunkZ));
			if (holder != null) {
				lastComputeOffline = true;
				return holder.unwrapKey().map(k -> k.identifier().getPath()).orElse(null);
			}
			return null;
		}
		lastComputeOffline = false;
		return XaeroBiomeSource.biomeAt(sampleBlockX(setId, chunkX), sampleBlockZ(setId, chunkZ));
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
