package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class ChunkbaseOverlay {

	public record ScreenMarker(StructureMarker marker, int screenX, int screenY) {
	}

	public static final int HOVER_RADIUS_SQ = 64;
	private static final long ERROR_LOG_INTERVAL_NANOS = 60_000_000_000L;

	private static final List<ScreenMarker> HITS = new ArrayList<>();
	private static volatile long lastErrorNanos;

	public static List<ScreenMarker> snapshotHits() {
		synchronized (HITS) {
			return new ArrayList<>(HITS);
		}
	}

	public static void render(GuiGraphicsExtractor extractor, double cameraX, double cameraZ, double scale,
			int mouseWindowX, int mouseWindowY, ResourceKey<Level> viewedDim) {
		ChunkbaseState state = ChunkbaseState.get();
		if (!state.isActive()) {
			synchronized (HITS) {
				HITS.clear();
			}
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		double guiScale = mc.getWindow().getGuiScale();
		if (guiScale <= 0.0D || scale <= 0.0D) {
			return;
		}
		int guiWidth = extractor.guiWidth();
		int guiHeight = extractor.guiHeight();
		int halfWidth = guiWidth / 2;
		int halfHeight = guiHeight / 2;
		int mouseGuiX = (int) (mouseWindowX / guiScale);
		int mouseGuiY = (int) (mouseWindowY / guiScale);
		double pxPerBlock = scale / guiScale;
		int halfChunksX = (int) (halfWidth / pxPerBlock / 16.0D) + 2;
		int halfChunksZ = (int) (halfHeight / pxPerBlock / 16.0D) + 2;
		int minChunkX = (int) Math.floor(cameraX / 16.0D) - halfChunksX;
		int maxChunkX = (int) Math.floor(cameraX / 16.0D) + halfChunksX;
		int minChunkZ = (int) Math.floor(cameraZ / 16.0D) - halfChunksZ;
		int maxChunkZ = (int) Math.floor(cameraZ / 16.0D) + halfChunksZ;
		state.getEngine().request(state.getSeed(), viewedDim,
				new ChunkbaseEngine.ViewRect(minChunkX, minChunkZ, maxChunkX, maxChunkZ));
		ChunkbaseEngine.ComputeResult result = state.getEngine().current();
		List<ScreenMarker> hits = new ArrayList<>();
		if (result != null && sameDim(result.dim(), viewedDim)) {
			Font font = mc.font;
			ScreenMarker hovered = null;
			double bestDist = Double.MAX_VALUE;
			for (StructureMarker marker : result.markers()) {
				if (!state.isEnabled(marker.setId())) {
					continue;
				}
				int screenX = (int) Math.round(halfWidth + (marker.blockX() - cameraX) * pxPerBlock);
				int screenY = (int) Math.round(halfHeight + (marker.blockZ() - cameraZ) * pxPerBlock);
				if (screenX < -16 || screenY < -16 || screenX > guiWidth + 16 || screenY > guiHeight + 16) {
					continue;
				}
				extractor.fill(screenX - 2, screenY - 2, screenX + 3, screenY + 3, 0x90000000);
				extractor.fill(screenX - 1, screenY - 1, screenX + 2, screenY + 2, marker.color());
				if (pxPerBlock >= 0.75D) {
					String symbol = marker.symbol();
					extractor.text(font, symbol, screenX - font.width(symbol) / 2, screenY - 12, marker.color());
				}
				double dx = mouseGuiX - screenX;
				double dy = mouseGuiY - screenY;
				double distSq = dx * dx + dy * dy;
				if (distSq <= HOVER_RADIUS_SQ && distSq < bestDist) {
					bestDist = distSq;
					hovered = new ScreenMarker(marker, screenX, screenY);
				}
				hits.add(new ScreenMarker(marker, screenX, screenY));
			}
			if (hovered != null) {
				StructureMarker marker = hovered.marker();
				String text = marker.label() + " [" + marker.blockX() + ", " + marker.blockZ() + "] | ЛКМ: метка";
				int textWidth = font.width(text);
				int textX = Math.min(mouseGuiX + 10, guiWidth - textWidth - 4);
				int textY = Math.max(mouseGuiY - 22, 2);
				extractor.fill(textX - 2, textY - 2, textX + textWidth + 2, textY + 11, 0xC0101010);
				extractor.text(font, text, textX, textY, 0xFFFFFFFF);
			}
		}
		synchronized (HITS) {
			HITS.clear();
			HITS.addAll(hits);
		}
		Font font = mc.font;
		String lastError = state.getEngine().lastError();
		String status = "Chunkbase: сид " + state.getSeed();
		int statusColor = 0xFFFFFFFF;
		if (lastError != null) {
			status += " | ОШИБКА: " + lastError;
			if (status.length() > 120) {
				status = status.substring(0, 120) + "…";
			}
			statusColor = 0xFFFF5555;
		} else if (result == null) {
			status += " | расчёт...";
		} else {
			status += " | точек: " + result.markers().size() + " | видимых: " + hits.size();
		}
		int statusWidth = font.width(status);
		extractor.fill(2, 2, statusWidth + 6, 14, 0x90000000);
		extractor.text(font, status, 4, 4, statusColor);
	}

	private static boolean sameDim(ResourceKey<Level> a, ResourceKey<Level> b) {
		return a != null && b != null && a.identifier().equals(b.identifier());
	}

	public static void logRenderError(Exception e) {
		long now = System.nanoTime();
		if (now - lastErrorNanos > ERROR_LOG_INTERVAL_NANOS) {
			lastErrorNanos = now;
			XaeroAddonClient.LOGGER.warn("Chunkbase overlay render error", e);
		}
	}

	private ChunkbaseOverlay() {
	}
}
