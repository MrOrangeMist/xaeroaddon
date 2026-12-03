package com.mrorangemist.xaeroaddon.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StructureSetMeta {

	public record Meta(String label, String symbol, int color, boolean defaultOn, String dimension, boolean heavy,
			boolean important) {

		public Meta(String label, String symbol, int color, boolean defaultOn, String dimension, boolean heavy) {
			this(label, symbol, color, defaultOn, dimension, heavy, false);
		}
	}

	private static final Map<String, Meta> SETS = new LinkedHashMap<>();

	private static final Map<String, int[]> SET_OFFSETS = Map.of(
			"villages", new int[]{-4, -4},
			"desert_pyramids", new int[]{2, 2},
			"jungle_temples", new int[]{-2, -1},
			"swamp_huts", new int[]{-4, -4},
			"ocean_monuments", new int[]{-8, -8},
			"buried_treasures", new int[]{1, 1});

	private static final Map<String, int[]> STRUCTURE_OFFSETS = Map.of();

	private static final Map<String, Meta> STRUCTURES = new LinkedHashMap<>();

	static {
		SETS.put("villages", new Meta("Деревня", "V", 0xFF57F287, true, "overworld", false));
		SETS.put("pillager_outposts", new Meta("Аванпост разбойников", "P", 0xFFD9534F, true, "overworld", false));
		SETS.put("desert_pyramids", new Meta("Пустынный храм", "D", 0xFFE4C441, true, "overworld", false));
		SETS.put("jungle_temples", new Meta("Храм джунглей", "J", 0xFF2E8B57, true, "overworld", false));
		SETS.put("swamp_huts", new Meta("Хижина ведьмы", "W", 0xFF9B59B6, true, "overworld", false));
		SETS.put("igloos", new Meta("Иглу", "I", 0xFF7FDBFF, true, "overworld", false));
		SETS.put("ocean_ruins", new Meta("Океанские руины", "R", 0xFF36CFC9, false, "overworld", false));
		SETS.put("shipwrecks", new Meta("Затонувший корабль", "S", 0xFFB8860B, false, "overworld", false));
		SETS.put("woodland_mansions", new Meta("Особняк", "M", 0xFF8B4513, true, "overworld", false));
		SETS.put("ocean_monuments", new Meta("Подводная крепость", "O", 0xFF1FA8A8, true, "overworld", false));
		SETS.put("buried_treasures", new Meta("Зарытый клад", "T", 0xFFFFD700, false, "overworld", true, true));
		SETS.put("mineshafts", new Meta("Заброшенная шахта", "m", 0xFF8A8A8A, false, "overworld", true));
		SETS.put("ruined_portals", new Meta("Разрушенный портал", "N", 0xFFA64AC9, false, "overworld", false));
		SETS.put("trail_ruins", new Meta("Древние руины троп", "t", 0xFFC9A66B, true, "overworld", false));
		SETS.put("trial_chambers", new Meta("Испытательные залы", "C", 0xFFDDA0DD, true, "overworld", false));
		SETS.put("ancient_cities", new Meta("Древний город", "A", 0xFF008B8B, true, "overworld", false, true));
		SETS.put("abandoned_camp", new Meta("Заброшенный лагерь", "F", 0xFFFF8C00, true, "overworld", false));
		SETS.put("strongholds", new Meta("Крепость", "H", 0xFFB0B0B0, true, "overworld", false, true));
		SETS.put("nether_complexes", new Meta("Бастион", "B", 0xFFB03030, true, "nether", false, true));
		SETS.put("nether_fossils", new Meta("Ископаемые Незера", "f", 0xFFC8C8C8, false, "nether", true));
		SETS.put("end_cities", new Meta("Город Энда", "E", 0xFFE8E85A, true, "end", false, true));

		STRUCTURES.put("bastion_remnant", new Meta("Бастион", "B", 0xFFB03030, true, "nether", false, true));
		STRUCTURES.put("fortress", new Meta("Крепость Незера", "K", 0xFF9A9A9A, true, "nether", false));
	}

	public static Meta forSet(String path) {
		return SETS.get(path);
	}

	public static int[] setOffset(String setId) {
		return SET_OFFSETS.get(setId);
	}

	public static int[] structureOffset(String structurePath) {
		return STRUCTURE_OFFSETS.get(structurePath);
	}

	public static List<String> orderedIds() {
		return List.copyOf(SETS.keySet());
	}

	public static Meta forStructure(String path) {
		return STRUCTURES.get(path);
	}

	public static Map<String, Meta> allSets() {
		return SETS;
	}

	private StructureSetMeta() {
	}
}
