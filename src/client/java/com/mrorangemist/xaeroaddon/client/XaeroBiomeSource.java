package com.mrorangemist.xaeroaddon.client;

import net.minecraft.resources.ResourceKey;
import xaero.map.region.MapBlock;
import xaero.map.region.MapTile;
import xaero.map.MapProcessor;

public final class XaeroBiomeSource {

	private static volatile MapProcessor processor;
	private static volatile boolean broken;

	public static void setProcessor(MapProcessor mapProcessor) {
		processor = mapProcessor;
	}

	public static boolean available() {
		return !broken && processor != null;
	}

	public static boolean isExplored(int blockX, int blockZ) {
		MapProcessor current = processor;
		if (broken || current == null) {
			return false;
		}
		try {
			MapTile tile = current.getMapTile(0, blockX >> 4, blockZ >> 4);
			return tile != null && tile.isLoaded();
		} catch (Throwable t) {
			return false;
		}
	}

	public static String biomeAt(int blockX, int blockZ) {
		MapProcessor current = processor;
		if (broken || current == null) {
			return null;
		}
		try {
			MapTile tile = current.getMapTile(0, blockX >> 4, blockZ >> 4);
			if (tile == null || !tile.isLoaded()) {
				return null;
			}
			MapBlock block = tile.getBlock(blockX & 15, blockZ & 15);
			if (block == null) {
				return null;
			}
			ResourceKey<net.minecraft.world.level.biome.Biome> key = block.getBiome();
			if (key == null) {
				return null;
			}
			return key.identifier().getPath();
		} catch (Throwable t) {
			broken = true;
			XaeroAddonClient.LOGGER.warn("Chunkbase: biome source unavailable, validation disabled", t);
			return null;
		}
	}

	private XaeroBiomeSource() {
	}
}
