package com.mrorangemist.xaeroaddon.client;

import com.mrorangemist.xaeroaddon.client.mixin.AccessorAbstractSpreadingStructurePlacement;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public final class StructurePredictor {

	private static final int MAX_REGIONS_PER_SET = 2_000_000;
	private static final int MAX_MARKERS_PER_SET = 20_000;

	public static List<StructureMarker> compute(Minecraft mc, long seed, ResourceKey<Level> dim, ChunkbaseEngine.ViewRect rect, Predicate<String> enabled) {
		List<StructureMarker> markers = new ArrayList<>();
		ClientPacketListener connection = mc.getConnection();
		if (connection == null) {
			return markers;
		}
		Registry<StructureSet> registry = connection.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		for (Identifier id : registry.keySet()) {
			StructureSet set = registry.get(id).map(h -> h.value()).orElse(null);
			if (set == null) {
				continue;
			}
			String path = id.getPath();
			StructureSetMeta.Meta meta = StructureSetMeta.forSet(path);
			String dimKey = meta == null ? "current" : meta.dimension();
			if (!matchesDimension(dimKey, dim)) {
				continue;
			}
			if (!enabled.test(path)) {
				continue;
			}
			StructurePlacement placement = set.placement();
			try {
				if (placement instanceof RandomSpreadStructurePlacement spread) {
					collectRandomSpread(seed, rect, markers, path, meta, set, spread);
				} else if (placement instanceof ConcentricRingsStructurePlacement rings
						&& dim.identifier().equals(Level.OVERWORLD.identifier())) {
					collectConcentricRings(seed, rect, markers, path, meta == null ? fallbackMeta(path) : meta, rings);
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

	private static void collectRandomSpread(long seed, ChunkbaseEngine.ViewRect rect, List<StructureMarker> markers, String setId, StructureSetMeta.Meta meta, StructureSet set, RandomSpreadStructurePlacement placement) {
		int spacing = Math.max(1, placement.spacing());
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
				if (pos.x() < rect.minChunkX() || pos.x() > rect.maxChunkX() || pos.z() < rect.minChunkZ() || pos.z() > rect.maxChunkZ()) {
					continue;
				}
				if (!placement.applyAdditionalChunkRestrictions(pos.x(), pos.z(), seed)) {
					continue;
				}
				if (isExcluded(placement, seed, pos)) {
					continue;
				}
				addMarker(markers, seed, setId, meta, set, pos);
				count++;
				if (count >= MAX_MARKERS_PER_SET) {
					return;
				}
			}
		}
	}

	private static boolean isExcluded(RandomSpreadStructurePlacement placement, long seed, ChunkPos pos) {
		Optional<AbstractSpreadingStructurePlacement.ExclusionZone> zone = ((AccessorAbstractSpreadingStructurePlacement) placement).getExclusionZone();
		if (zone == null || zone.isEmpty()) {
			return false;
		}
		AbstractSpreadingStructurePlacement.ExclusionZone exclusion = zone.get();
		StructureSet other = exclusion.otherSet().value();
		if (!(other.placement() instanceof RandomSpreadStructurePlacement otherSpread)) {
			return false;
		}
		int radius = exclusion.chunkCount();
		int spacing = Math.max(1, otherSpread.spacing());
		int rx0 = Math.floorDiv(pos.x() - radius, spacing);
		int rx1 = Math.floorDiv(pos.x() + radius, spacing);
		int rz0 = Math.floorDiv(pos.z() - radius, spacing);
		int rz1 = Math.floorDiv(pos.z() + radius, spacing);
		for (int rx = rx0; rx <= rx1; rx++) {
			for (int rz = rz0; rz <= rz1; rz++) {
				ChunkPos candidate = otherSpread.getPotentialStructureChunk(seed, rx * spacing, rz * spacing);
				if (Math.abs(candidate.x() - pos.x()) <= radius && Math.abs(candidate.z() - pos.z()) <= radius
						&& otherSpread.applyAdditionalChunkRestrictions(candidate.x(), candidate.z(), seed)) {
					return true;
				}
			}
		}
		return false;
	}

	private static void addMarker(List<StructureMarker> markers, long seed, String setId, StructureSetMeta.Meta meta, StructureSet set, ChunkPos pos) {
		StructureSetMeta.Meta resolved = meta == null ? fallbackMeta(setId) : meta;
		List<StructureSet.StructureSelectionEntry> entries = set.structures();
		if (entries.size() > 1) {
			WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
			random.setLargeFeatureSeed(seed, pos.x(), pos.z());
			int total = 0;
			for (StructureSet.StructureSelectionEntry entry : entries) {
				total += entry.weight();
			}
			int roll = random.nextInt(total);
			for (StructureSet.StructureSelectionEntry entry : entries) {
				roll -= entry.weight();
				if (roll < 0) {
					Identifier structureId = entry.structure().unwrapKey().map(ResourceKey::identifier).orElse(null);
					if (structureId != null) {
						StructureSetMeta.Meta structureMeta = StructureSetMeta.forStructure(structureId.getPath());
						if (structureMeta != null) {
							resolved = structureMeta;
						}
					}
					break;
				}
			}
		}
		markers.add(new StructureMarker(setId, resolved.label(), resolved.symbol(), resolved.color(), pos.x(), pos.z()));
	}

	private static void collectConcentricRings(long seed, ChunkbaseEngine.ViewRect rect, List<StructureMarker> markers, String setId, StructureSetMeta.Meta meta, ConcentricRingsStructurePlacement placement) {
		int count = placement.count();
		if (count <= 0) {
			return;
		}
		int distance = placement.distance();
		RandomSource random = RandomSource.create();
		random.setSeed(seed);
		double angle = random.nextDouble() * Math.PI * 2.0D;
		int placedInRing = 0;
		int ringIndex = 0;
		int ringSize = placement.spread();
		for (int i = 0; i < count; i++) {
			double dist = 4 * distance + distance * ringIndex * 6.0D + (random.nextDouble() - 0.5D) * distance * 2.5D;
			int x = (int) Math.round(Math.cos(angle) * dist);
			int z = (int) Math.round(Math.sin(angle) * dist);
			if (x >= rect.minChunkX() && x <= rect.maxChunkX() && z >= rect.minChunkZ() && z <= rect.maxChunkZ()) {
				markers.add(new StructureMarker(setId, meta.label(), meta.symbol(), meta.color(), x, z));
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
