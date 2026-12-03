package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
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

	public record ComputeResult(long seed, ResourceKey<Level> dim, ViewRect rect, List<StructureMarker> markers) {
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
	private volatile long lastRequestNanos;

	public void invalidate() {
		generation++;
		result = null;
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
			} catch (Exception e) {
				XaeroAddonClient.LOGGER.error("Chunkbase: compute failed for {} rect {}..{} x {}..{}",
						dim.identifier(), rect.minChunkX(), rect.maxChunkX(), rect.minChunkZ(), rect.maxChunkZ(), e);
				return;
			}
			if (genAtSubmit == generation) {
				result = new ComputeResult(seed, dim, rect, markers);
				XaeroAddonClient.LOGGER.info("Chunkbase: computed {} markers for {} rect {}..{} x {}..{}",
						markers.size(), dim.identifier(), rect.minChunkX(), rect.maxChunkX(),
						rect.minChunkZ(), rect.maxChunkZ());
			}
		});
	}

	public ComputeResult current() {
		return result;
	}

	public void shutdown() {
		executor.shutdownNow();
	}

}
