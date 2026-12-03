package com.mrorangemist.xaeroaddon.client;

public record StructureMarker(String setId, String icon, String label, String symbol, int color,
		int chunkX, int chunkZ, int offX, int offZ, boolean elytra) {

	public int blockX() {
		return chunkX * 16 + 8 + offX;
	}

	public int blockZ() {
		return chunkZ * 16 + 8 + offZ;
	}
}
