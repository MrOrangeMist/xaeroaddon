package com.mrorangemist.xaeroaddon.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

public final class StructurePredictor {

	private static final int MAX_REGIONS_PER_SET = 2_000_000;
	private static final int MAX_MARKERS_PER_SET = 20_000;
	private static final int MAX_MARKERS_PER_HEAVY_SET = 1_500;
	private static final int[] MANSION_FALLBACK = {84, 119};

	private static volatile boolean mansionReflectionBroken;
	private static volatile boolean mansionReflectionReady;
	private static Constructor<?> mansionGridCtor;
	private static Field mansionBaseGridField;
	private static Field gridWidthField;
	private static Field gridHeightField;
	private static Field gridCellsField;

	public static List<StructureMarker> compute(long seed, ResourceKey<Level> dim, ChunkbaseEngine.ViewRect rect,
			java.util.function.Predicate<String> enabled) {
		List<StructureMarker> markers = new ArrayList<>();
		BiomeRules.resetCounters();
		BiomePredictor.prepare(seed);
		BiomeRules.setLastComputeHadData(BiomePredictor.available() || XaeroBiomeSource.available());
		for (VanillaStructureSets.SetSpec spec : VanillaStructureSets.all()) {
			String path = spec.id();
			StructureSetMeta.Meta meta = StructureSetMeta.forSet(path);
			String dimKey = meta == null ? "current" : meta.dimension();
			if (!matchesDimension(dimKey, dim)) {
				continue;
			}
			if (!enabled.test(path)) {
				continue;
			}
			try {
				if (spec.rings()) {
					collectConcentricRings(seed, dim, rect, markers, path, meta == null ? fallbackMeta(path) : meta, spec);
				} else {
					int cap = meta != null && meta.heavy() ? MAX_MARKERS_PER_HEAVY_SET : MAX_MARKERS_PER_SET;
					collectRandomSpread(seed, dim, rect, markers, path, meta, spec, cap);
				}
			} catch (Throwable t) {
				XaeroAddonClient.LOGGER.error("Chunkbase: structure set {} failed", path, t);
			}
		}
		return markers;
	}

	private static StructureSetMeta.Meta fallbackMeta(String path) {
		return new StructureSetMeta.Meta(path, path.substring(0, 1).toUpperCase(), 0xFFCCCCCC, true, "current", false);
	}

	private static boolean matchesDimension(String dimKey, ResourceKey<Level> dim) {
		return switch (dimKey) {
			case "overworld" -> dim.identifier().equals(Level.OVERWORLD.identifier());
			case "nether" -> dim.identifier().equals(Level.NETHER.identifier());
			case "end" -> dim.identifier().getPath().equals("the_end");
			default -> true;
		};
	}

	private static void collectRandomSpread(long seed, ResourceKey<Level> dim, ChunkbaseEngine.ViewRect rect,
			List<StructureMarker> markers, String setId, StructureSetMeta.Meta meta, VanillaStructureSets.SetSpec spec,
			int maxMarkers) {
		RandomSpreadStructurePlacement placement = spec.placement();
		int spacing = Math.max(1, spec.spacing());
		int rx0 = Math.floorDiv(rect.minChunkX(), spacing);
		int rx1 = Math.floorDiv(rect.maxChunkX(), spacing);
		int rz0 = Math.floorDiv(rect.minChunkZ(), spacing);
		int rz1 = Math.floorDiv(rect.maxChunkZ(), spacing);
		if ((long) (rx1 - rx0 + 1) * (rz1 - rz0 + 1) > MAX_REGIONS_PER_SET) {
			return;
		}
		int count = 0;
		for (int rx = rx0; rx <= rx1; rx++) {
			for (int rz = rz0; rz <= rz1; rz++) {
				ChunkPos pos = placement.getPotentialStructureChunk(seed, rx * spacing, rz * spacing);
				if (pos.x() < rect.minChunkX() || pos.x() > rect.maxChunkX() || pos.z() < rect.minChunkZ()
						|| pos.z() > rect.maxChunkZ()) {
					continue;
				}
				if (!placement.applyAdditionalChunkRestrictions(pos.x(), pos.z(), seed)) {
					continue;
				}
				if (isExcluded(spec, seed, pos)) {
					continue;
				}
				addMarker(markers, seed, dim, setId, meta, spec, pos);
				count++;
				if (count >= maxMarkers) {
					return;
				}
			}
		}
	}

	private static boolean isExcluded(VanillaStructureSets.SetSpec spec, long seed, ChunkPos pos) {
		String exclusionSet = spec.exclusionSet();
		if (exclusionSet == null) {
			return false;
		}
		VanillaStructureSets.SetSpec other = VanillaStructureSets.byId(exclusionSet);
		if (other == null || other.rings()) {
			return false;
		}
		RandomSpreadStructurePlacement otherPlacement = other.placement();
		int radius = spec.exclusionChunks();
		int spacing = Math.max(1, other.spacing());
		int rx0 = Math.floorDiv(pos.x() - radius, spacing);
		int rx1 = Math.floorDiv(pos.x() + radius, spacing);
		int rz0 = Math.floorDiv(pos.z() - radius, spacing);
		int rz1 = Math.floorDiv(pos.z() + radius, spacing);
		for (int rx = rx0; rx <= rx1; rx++) {
			for (int rz = rz0; rz <= rz1; rz++) {
				ChunkPos candidate = otherPlacement.getPotentialStructureChunk(seed, rx * spacing, rz * spacing);
				if (Math.abs(candidate.x() - pos.x()) <= radius && Math.abs(candidate.z() - pos.z()) <= radius
						&& otherPlacement.applyAdditionalChunkRestrictions(candidate.x(), candidate.z(), seed)) {
					return true;
				}
			}
		}
		return false;
	}

	private static void addMarker(List<StructureMarker> markers, long seed, ResourceKey<Level> dim, String setId,
			StructureSetMeta.Meta meta, VanillaStructureSets.SetSpec spec, ChunkPos pos) {
		StructureSetMeta.Meta resolved = meta == null ? fallbackMeta(setId) : meta;
		String icon = setId;
		int[] offset = null;
		List<VanillaStructureSets.Entry> entries = spec.structures();
		if (entries.size() > 1) {
			WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
			random.setLargeFeatureSeed(seed, pos.x(), pos.z());
			int total = 0;
			for (VanillaStructureSets.Entry entry : entries) {
				total += entry.weight();
			}
			int roll = random.nextInt(total);
			for (VanillaStructureSets.Entry entry : entries) {
				roll -= entry.weight();
				if (roll < 0) {
					icon = entry.structure();
					StructureSetMeta.Meta structureMeta = StructureSetMeta.forStructure(icon);
					if (structureMeta != null) {
						resolved = structureMeta;
					}
					offset = StructureSetMeta.structureOffset(icon);
					break;
				}
			}
		}
		if (offset == null && "woodland_mansions".equals(setId)) {
			offset = mansionOffset(seed, pos.x(), pos.z());
		}
		if (offset == null) {
			offset = StructureSetMeta.setOffset(setId);
		}
		int offX = offset != null ? offset[0] : 0;
		int offZ = offset != null ? offset[1] : 0;
		boolean elytra = false;
		if ("end_cities".equals(setId)) {
			EndCitySimulator.Result sim = EndCitySimulator.check(seed, pos.x(), pos.z());
			if (sim != null) {
				if (!sim.city()) {
					return;
				}
				elytra = sim.elytra();
			} else if (!BiomeRules.validate(seed, setId, icon, pos.x(), pos.z(), dim)) {
				return;
			}
		} else if (!BiomeRules.validate(seed, setId, icon, pos.x(), pos.z(), dim)) {
			return;
		}
		markers.add(new StructureMarker(setId, icon, resolved.label(), resolved.symbol(), resolved.color(),
				pos.x(), pos.z(), offX, offZ, elytra));
	}

	private static int[] mansionOffset(long seed, int chunkX, int chunkZ) {
		if (mansionReflectionBroken) {
			return MANSION_FALLBACK;
		}
		try {
			if (!mansionReflectionReady) {
				Class<?> piecesClass = Class.forName(
						"net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces");
				Class<?> gridClass = Class.forName(
						"net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces$MansionGrid");
				Constructor<?> ctor = gridClass.getDeclaredConstructor(RandomSource.class);
				ctor.setAccessible(true);
				mansionGridCtor = ctor;
				mansionBaseGridField = gridClass.getDeclaredField("baseGrid");
				mansionBaseGridField.setAccessible(true);
				Class<?> simpleGridClass = Class.forName(
						"net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces$SimpleGrid");
				gridWidthField = simpleGridClass.getDeclaredField("width");
				gridHeightField = simpleGridClass.getDeclaredField("height");
				gridCellsField = simpleGridClass.getDeclaredField("grid");
				gridWidthField.setAccessible(true);
				gridHeightField.setAccessible(true);
				gridCellsField.setAccessible(true);
				mansionReflectionReady = true;
			}
			WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
			random.setLargeFeatureSeed(seed, chunkX, chunkZ);
			int rotation = random.nextInt(4);
			Object grid = mansionGridCtor.newInstance(random);
			Object simpleGrid = mansionBaseGridField.get(grid);
			int width = gridWidthField.getInt(simpleGrid);
			int height = gridHeightField.getInt(simpleGrid);
			int[][] cells = (int[][]) gridCellsField.get(simpleGrid);
			int minX = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE;
			int minY = Integer.MAX_VALUE;
			int maxY = Integer.MIN_VALUE;
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					int value = cells[y][x];
					if (value >= 1 && value <= 4) {
						minX = Math.min(minX, x);
						maxX = Math.max(maxX, x);
						minY = Math.min(minY, y);
						maxY = Math.max(maxY, y);
					}
				}
			}
			if (minX > maxX || minY > maxY) {
				return MANSION_FALLBACK;
			}
			int baseX = 44 + 4 * (minX + maxX);
			int baseZ = 83 + 4 * (minY + maxY);
			return switch (rotation) {
				case 1 -> new int[]{-baseZ, baseX};
				case 2 -> new int[]{-baseX, -baseZ};
				case 3 -> new int[]{baseZ, -baseX};
				default -> new int[]{baseX, baseZ};
			};
		} catch (Throwable t) {
			mansionReflectionBroken = true;
			XaeroAddonClient.LOGGER.warn("Chunkbase: mansion offset fallback", t);
			return MANSION_FALLBACK;
		}
	}

	private static void collectConcentricRings(long seed, ResourceKey<Level> dim, ChunkbaseEngine.ViewRect rect,
			List<StructureMarker> markers, String setId, StructureSetMeta.Meta meta, VanillaStructureSets.SetSpec spec) {
		int count = spec.count();
		if (count <= 0) {
			return;
		}
		int distance = spec.distance();
		RandomSource random = RandomSource.create();
		random.setSeed(seed);
		double angle = random.nextDouble() * Math.PI * 2.0D;
		int placedInRing = 0;
		int ringIndex = 0;
		int ringSize = spec.spread();
		boolean strongholds = "strongholds".equals(setId);
		for (int i = 0; i < count; i++) {
			double dist = 4 * distance + distance * ringIndex * 6.0D + (random.nextDouble() - 0.5D) * distance * 2.5D;
			int x = (int) Math.round(Math.cos(angle) * dist);
			int z = (int) Math.round(Math.sin(angle) * dist);
			RandomSource fork = random.fork();
			ChunkPos placed = new ChunkPos(x, z);
			if (strongholds) {
				ChunkPos shifted = BiomePredictor.shiftStronghold(dim, x, z, fork);
				if (shifted != null) {
					placed = shifted;
				}
			}
			if (placed.x() >= rect.minChunkX() && placed.x() <= rect.maxChunkX()
					&& placed.z() >= rect.minChunkZ() && placed.z() <= rect.maxChunkZ()) {
				markers.add(new StructureMarker(setId, setId, meta.label(), meta.symbol(), meta.color(),
						placed.x(), placed.z(), 0, 0, false));
			}
			angle += (Math.PI * 2.0D) / ringSize;
			placedInRing++;
			if (placedInRing == ringSize) {
				ringIndex++;
				placedInRing = 0;
				ringSize += 2 * ringSize / (ringIndex + 1);
				ringSize = Math.min(ringSize, count - i);
				angle += random.nextDouble() * Math.PI * 2.0D;
			}
		}
	}

	private StructurePredictor() {
	}
}
