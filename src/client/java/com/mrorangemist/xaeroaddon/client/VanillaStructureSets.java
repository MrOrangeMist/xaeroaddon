package com.mrorangemist.xaeroaddon.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class VanillaStructureSets {

	public record Entry(String structure, int weight) {
	}

	public static final class SetSpec {
		private final String id;
		private final List<Entry> structures;
		private final boolean rings;
		private final RandomSpreadStructurePlacement placement;
		private final int spacing;
		private final String exclusionSet;
		private final int exclusionChunks;
		private final int distance;
		private final int count;
		private final int spread;

		private SetSpec(String id, List<Entry> structures, boolean rings, RandomSpreadStructurePlacement placement,
				int spacing, String exclusionSet, int exclusionChunks, int distance, int count, int spread) {
			this.id = id;
			this.structures = structures;
			this.rings = rings;
			this.placement = placement;
			this.spacing = spacing;
			this.exclusionSet = exclusionSet;
			this.exclusionChunks = exclusionChunks;
			this.distance = distance;
			this.count = count;
			this.spread = spread;
		}

		public String id() {
			return id;
		}

		public List<Entry> structures() {
			return structures;
		}

		public boolean rings() {
			return rings;
		}

		public RandomSpreadStructurePlacement placement() {
			return placement;
		}

		public int spacing() {
			return spacing;
		}

		public String exclusionSet() {
			return exclusionSet;
		}

		public int exclusionChunks() {
			return exclusionChunks;
		}

		public int distance() {
			return distance;
		}

		public int count() {
			return count;
		}

		public int spread() {
			return spread;
		}
	}

	private static final List<String> VANILLA_SET_IDS = List.of(
			"villages", "pillager_outposts", "desert_pyramids", "jungle_temples", "swamp_huts",
			"igloos", "ocean_ruins", "shipwrecks", "woodland_mansions", "ocean_monuments",
			"buried_treasures", "mineshafts", "ruined_portals", "trail_ruins", "trial_chambers",
			"ancient_cities", "abandoned_camp", "strongholds", "nether_complexes", "nether_fossils",
			"end_cities");

	private static volatile Map<String, SetSpec> specs;

	public static List<SetSpec> all() {
		return new ArrayList<>(byId().values());
	}

	public static SetSpec byId(String id) {
		return byId().get(id);
	}

	private static Map<String, SetSpec> byId() {
		Map<String, SetSpec> map = specs;
		if (map == null) {
			synchronized (VanillaStructureSets.class) {
				map = specs;
				if (map == null) {
					map = load();
					specs = map;
				}
			}
		}
		return map;
	}

	private static Map<String, SetSpec> load() {
		Map<String, SetSpec> map = new LinkedHashMap<>();
		for (String id : VANILLA_SET_IDS) {
			try (InputStream stream = open("data/minecraft/worldgen/structure_set/" + id + ".json")) {
				if (stream == null) {
					XaeroAddonClient.LOGGER.warn("Chunkbase: no vanilla data for structure set {}", id);
					continue;
				}
				SetSpec spec = parse(id, JsonParser.parseReader(
						new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject());
				if (spec != null) {
					map.put(id, spec);
				}
			} catch (Throwable t) {
				XaeroAddonClient.LOGGER.error("Chunkbase: failed to parse structure set {}", id, t);
			}
		}
		XaeroAddonClient.LOGGER.info("Chunkbase: loaded {} vanilla structure sets", map.size());
		return map;
	}

	private static InputStream open(String path) {
		ClassLoader[] loaders = {
				VanillaStructureSets.class.getClassLoader(),
				Thread.currentThread().getContextClassLoader(),
				net.minecraft.SharedConstants.class.getClassLoader()
		};
		for (ClassLoader loader : loaders) {
			if (loader == null) {
				continue;
			}
			InputStream stream = loader.getResourceAsStream(path);
			if (stream != null) {
				return stream;
			}
		}
		return null;
	}

	private static SetSpec parse(String id, JsonObject root) {
		JsonObject placement = root.getAsJsonObject("placement");
		String type = placement.get("type").getAsString();
		if (type.endsWith("random_spread")) {
			List<Entry> entries = new ArrayList<>();
			for (JsonElement element : root.getAsJsonArray("structures")) {
				JsonObject entry = element.getAsJsonObject();
				entries.add(new Entry(entry.get("structure").getAsString().replace("minecraft:", ""),
						entry.get("weight").getAsInt()));
			}
			float frequency = optionalFloat(placement, "frequency", 1.0F);
			AbstractSpreadingStructurePlacement.FrequencyReductionMethod method =
					frequencyMethod(optionalString(placement, "frequency_reduction_method", "default"));
			RandomSpreadType spreadType = randomSpreadType(optionalString(placement, "spread_type", "linear"));
			int spacing = optionalInt(placement, "spacing", 1);
			int separation = optionalInt(placement, "separation", 0);
			int salt = optionalInt(placement, "salt", 0);
			String exclusionSet = null;
			int exclusionChunks = 0;
			JsonObject exclusion = placement.has("exclusion_zone") ? placement.getAsJsonObject("exclusion_zone") : null;
			if (exclusion != null && exclusion.has("other_set")) {
				exclusionSet = exclusion.get("other_set").getAsString().replace("minecraft:", "");
				exclusionChunks = exclusion.get("chunk_count").getAsInt();
			}
			RandomSpreadStructurePlacement instance = new RandomSpreadStructurePlacement(
					new Vec3i(0, 0, 0), method, frequency, salt, Optional.empty(), spacing, separation, spreadType);
			return new SetSpec(id, List.copyOf(entries), false, instance, spacing,
					exclusionSet, exclusionChunks, 0, 0, 0);
		}
		if (type.endsWith("concentric_rings")) {
			List<Entry> entries = new ArrayList<>();
			for (JsonElement element : root.getAsJsonArray("structures")) {
				JsonObject entry = element.getAsJsonObject();
				entries.add(new Entry(entry.get("structure").getAsString().replace("minecraft:", ""),
						entry.get("weight").getAsInt()));
			}
			return new SetSpec(id, List.copyOf(entries), true, null, 1, null, 0,
					optionalInt(placement, "distance", 32),
					optionalInt(placement, "count", 128),
					optionalInt(placement, "spread", 3));
		}
		XaeroAddonClient.LOGGER.warn("Chunkbase: unsupported placement type {} in {}", type, id);
		return null;
	}

	private static AbstractSpreadingStructurePlacement.FrequencyReductionMethod frequencyMethod(String name) {
		return switch (name) {
			case "legacy_type_1" -> AbstractSpreadingStructurePlacement.FrequencyReductionMethod.LEGACY_TYPE_1;
			case "legacy_type_2" -> AbstractSpreadingStructurePlacement.FrequencyReductionMethod.LEGACY_TYPE_2;
			case "legacy_type_3" -> AbstractSpreadingStructurePlacement.FrequencyReductionMethod.LEGACY_TYPE_3;
			default -> AbstractSpreadingStructurePlacement.FrequencyReductionMethod.DEFAULT;
		};
	}

	private static RandomSpreadType randomSpreadType(String name) {
		return "triangular".equals(name) ? RandomSpreadType.TRIANGULAR : RandomSpreadType.LINEAR;
	}

	private static String optionalString(JsonObject object, String key, String fallback) {
		return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : fallback;
	}

	private static int optionalInt(JsonObject object, String key, int fallback) {
		return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsInt() : fallback;
	}

	private static float optionalFloat(JsonObject object, String key, float fallback) {
		return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsFloat() : fallback;
	}

	private VanillaStructureSets() {
	}
}
