package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ChunkbaseEngine {

	public record ViewRect(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
		public boolean contains(ViewRect other) {
			return minChunkX <= other.minChunkX && minChunkZ <= other.minChunkZ
					&& maxChunkX >= other.maxChunkX && maxChunkZ >= other.maxChunkZ;
		}
	}

	public record UnderlayGrid(int cellSize, int minCellX, int minCellZ, int cellsX, int cellsZ, int[] colors) {
	}

	public record ComputeResult(long seed, ResourceKey<Level> dim, ViewRect rect, List<StructureMarker> markers,
			UnderlayGrid underlay) {
	}

	private static final int MARGIN_CHUNKS = 96;
	private static final int MAX_CHUNKS_PER_AXIS = 60_000;
	private static final long REQUEST_THROTTLE_NANOS = 250_000_000L;

	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread thread = new Thread(r, "xaeroaddon-chunkbase");
		thread.setDaemon(true);
		return thread;
	});
	private volatile long generation;
	private volatile ComputeResult result;
	private volatile String lastError;
	private volatile long lastRequestNanos;

	public void invalidate() {
		generation++;
		result = null;
		lastError = null;
	}

	public ChunkbaseEngine() {
	}

	public void request(long seed, ResourceKey<Level> dim, ViewRect view) {
		ComputeResult current = result;
		if (current != null && current.seed() == seed && current.dim().equals(dim) && current.rect().contains(view)) {
			return;
		}
		long now = System.nanoTime();
		if (now - lastRequestNanos < REQUEST_THROTTLE_NANOS) {
			return;
		}
		lastRequestNanos = now;
		long genAtSubmit = generation;
		int minChunkX = Math.max(-MAX_CHUNKS_PER_AXIS, view.minChunkX() - MARGIN_CHUNKS);
		int minChunkZ = Math.max(-MAX_CHUNKS_PER_AXIS, view.minChunkZ() - MARGIN_CHUNKS);
		int maxChunkX = Math.min(MAX_CHUNKS_PER_AXIS, view.maxChunkX() + MARGIN_CHUNKS);
		int maxChunkZ = Math.min(MAX_CHUNKS_PER_AXIS, view.maxChunkZ() + MARGIN_CHUNKS);
		ViewRect rect = new ViewRect(minChunkX, minChunkZ, maxChunkX, maxChunkZ);
		executor.execute(() -> {
			if (genAtSubmit != generation) {
				return;
			}
			Minecraft mc = Minecraft.getInstance();
			if (mc.getConnection() == null) {
				return;
			}
			List<StructureMarker> markers;
			try {
				markers = StructurePredictor.compute(mc, seed, dim, rect,
						setId -> ChunkbaseState.get().isEnabled(setId));
			} catch (Throwable t) {
				lastError = t.toString();
				XaeroAddonClient.LOGGER.error("Chunkbase: compute failed for {} rect {}..{} x {}..{}",
						dim.identifier(), rect.minChunkX(), rect.maxChunkX(), rect.minChunkZ(), rect.maxChunkZ(), t);
				return;
			}
			UnderlayGrid underlay = null;
			if (ChunkbaseState.get().isUnderlay() && BiomePredictor.available()) {
				try {
					underlay = computeUnderlay(dim, rect);
				} catch (Throwable t) {
					XaeroAddonClient.LOGGER.warn("Chunkbase: underlay computation failed", t);
				}
			}
			lastError = null;
			if (genAtSubmit == generation) {
				result = new ComputeResult(seed, dim, rect, markers, underlay);
				XaeroAddonClient.LOGGER.info("Chunkbase: computed {} markers for {} rect {}..{} x {}..{}",
						markers.size(), dim.identifier(), rect.minChunkX(), rect.maxChunkX(),
						rect.minChunkZ(), rect.maxChunkZ());
			}
		});
	}

	private static final int UNDERLAY_MAX_CELLS = 128;

	private UnderlayGrid computeUnderlay(ResourceKey<Level> dim, ViewRect rect) {
		int minCellX = rect.minChunkX() << 4;
		int minCellZ = rect.minChunkZ() << 4;
		int widthBlocks = (rect.maxChunkX() + 1 - rect.minChunkX()) << 4;
		int heightBlocks = (rect.maxChunkZ() + 1 - rect.minChunkZ()) << 4;
		int blocksPerCell = Math.max(widthBlocks, heightBlocks) / UNDERLAY_MAX_CELLS;
		int cellSize = Math.max(8, ((blocksPerCell + 7) / 8) * 8);
		int cellsX = Math.min(UNDERLAY_MAX_CELLS, widthBlocks / cellSize + 1);
		int cellsZ = Math.min(UNDERLAY_MAX_CELLS, heightBlocks / cellSize + 1);
		int[] colors = new int[cellsX * cellsZ];
		for (int cz = 0; cz < cellsZ; cz++) {
			for (int cx = 0; cx < cellsX; cx++) {
				colors[cz * cellsX + cx] = BiomePredictor.biomeColor(dim,
						minCellX + cx * cellSize, minCellZ + cz * cellSize, 64);
			}
		}
		return new UnderlayGrid(cellSize, minCellX, minCellZ, cellsX, cellsZ, colors);
	}

	public ComputeResult current() {
		return result;
	}

	public String lastError() {
		return lastError;
	}

	public void probe(long seed, ResourceKey<Level> dim, java.util.function.Consumer<String> callback) {
		long genAtSubmit = generation;
		ChunkPos center = new ChunkPos(0, 0);
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			center = mc.player.chunkPosition();
		}
		ChunkPos c = center;
		ViewRect rect = new ViewRect(c.x() - 8, c.z() - 8, c.x() + 8, c.z() + 8);
		executor.execute(() -> {
			if (genAtSubmit != generation) {
				return;
			}
			if (mc.getConnection() == null) {
				return;
			}
			String message;
			try {
				long t0 = System.nanoTime();
				List<StructureMarker> markers = StructurePredictor.compute(mc, seed, dim, rect,
						setId -> ChunkbaseState.get().isEnabled(setId));
				long ms = (System.nanoTime() - t0) / 1_000_000L;
				message = "Тест расчёта: " + markers.size() + " структур за " + ms
						+ " мс (17x17 чанков вокруг тебя)";
			} catch (Throwable t) {
				lastError = t.toString();
				XaeroAddonClient.LOGGER.error("Chunkbase: probe failed", t);
				message = "Тест расчёта УПАЛ: " + t.getClass().getName() + ": " + t.getMessage();
			}
			String result = message;
			mc.execute(() -> callback.accept(result));
		});
	}

	public void shutdown() {
		executor.shutdownNow();
	}

}
