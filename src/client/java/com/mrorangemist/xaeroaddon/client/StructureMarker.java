package com.mrorangemist.xaeroaddon.client;

public record StructureMarker(String setId, String label, String symbol, int color, int chunkX, int chunkZ) {

	public int blockX() {
		return chunkX * 16 + 8;
	}

	public int blockZ() {
		return chunkZ * 16 + 8;
	}
}
