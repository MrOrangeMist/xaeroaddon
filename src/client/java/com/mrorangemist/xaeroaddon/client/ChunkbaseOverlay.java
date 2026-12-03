package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class ChunkbaseOverlay {

	public record ScreenMarker(StructureMarker marker, int screenX, int screenY) {
	}

	public record UiButton(String id, int x, int y, int w, int h) {
	}

	public static final String FILTER_BUTTON = "filter";
	public static final int HOVER_RADIUS_SQ = 144;
	private static final double DOT_ZOOM = 0.15D;
	private static final double ICON_ZOOM = 0.35D;
	private static final double LABEL_ZOOM = 0.8D;
	private static final int BUCKET_PX = 10;
	private static final long ERROR_LOG_INTERVAL_NANOS = 60_000_000_000L;

	private static final List<ScreenMarker> HITS = new ArrayList<>();
	private static volatile UiButton filterButton;
	private static volatile long lastErrorNanos;

	public static List<ScreenMarker> snapshotHits() {
		synchronized (HITS) {
			return new ArrayList<>(HITS);
		}
	}

	public static UiButton filterButton() {
		return filterButton;
	}

	public static void render(GuiGraphicsExtractor extractor, double cameraX, double cameraZ, double scale,
			int mouseX, int mouseY, ResourceKey<Level> viewedDim) {
		ChunkbaseState state = ChunkbaseState.get();
		if (!state.isActive()) {
			synchronized (HITS) {
				HITS.clear();
			}
			filterButton = null;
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
		Font font = mc.font;
		ScreenMarker hovered = null;
		if (result != null && sameDim(result.dim(), viewedDim)) {
			if (state.isUnderlay()) {
				drawUnderlay(extractor, result.underlay(), halfWidth, halfHeight, cameraX, cameraZ, pxPerBlock,
						guiWidth, guiHeight);
			}
			boolean dots = pxPerBlock < DOT_ZOOM;
			boolean icons = pxPerBlock >= ICON_ZOOM;
			boolean labels = pxPerBlock >= LABEL_ZOOM;
			HashSet<Long> seen = dots ? new HashSet<>() : null;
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
				if (dots) {
					long key = ((long) (screenX / BUCKET_PX) << 20) | (screenY / BUCKET_PX);
					if (!seen.add(key)) {
						continue;
					}
					extractor.fill(screenX - 3, screenY - 3, screenX + 3, screenY + 3, 0x80000000);
					extractor.fill(screenX - 2, screenY - 2, screenX + 2, screenY + 2, marker.color());
				} else if (icons) {
					StructureIcons.render(extractor, marker.icon(), marker.color(), screenX - 5, screenY - 5);
					if (labels) {
						String label = marker.label();
						int labelWidth = font.width(label);
						extractor.fill(screenX - labelWidth / 2 - 1, screenY + 10, screenX + labelWidth / 2 + 2,
								screenY + 19, 0x90000000);
						extractor.text(font, label, screenX - labelWidth / 2, screenY + 11, 0xFFFFFFFF);
					}
				} else {
					extractor.fill(screenX - 4, screenY - 4, screenX + 4, screenY + 4, 0xB4000000);
					extractor.fill(screenX - 3, screenY - 3, screenX + 3, screenY + 3, marker.color());
					extractor.fill(screenX - 1, screenY - 1, screenX + 1, screenY + 1, 0xFFF2F2F2);
				}
				double dx = mouseX - screenX;
				double dy = mouseY - screenY;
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
				drawTooltip(extractor, font, text, mouseX, mouseY, guiWidth);
			}
		}
		synchronized (HITS) {
			HITS.clear();
			HITS.addAll(hits);
		}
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
			status += " | точек: " + result.markers().size() + " (на карте: " + hits.size() + ")";
			int hidden = BiomeRules.hiddenCount();
			if (hidden > 0 && BiomeRules.lastComputeHadData()) {
				status += " | скрыто по биомам: " + hidden;
			}
			status += BiomePredictor.available() ? " | биомы по сиду" : " | биомы: кэш карты";
		}
		int statusWidth = font.width(status);
		extractor.fill(2, 2, statusWidth + 6, 14, 0x90000000);
		extractor.text(font, status, 4, 4, statusColor);
		int buttonX = statusWidth + 10;
		int buttonW = font.width("Фильтр") + 8;
		boolean overButton = isOver(mouseX, mouseY, buttonX, 2, buttonW, 12);
		extractor.fill(buttonX, 2, buttonX + buttonW, 14, overButton ? 0xE03A3A3A : 0x90000000);
		extractor.text(font, "Фильтр", buttonX + 4, 4, 0xFFFFFFFF);
		filterButton = new UiButton(FILTER_BUTTON, buttonX, 2, buttonW, 12);
		if (overButton) {
			drawTooltip(extractor, font, "Показывать структуры и сид (K)", mouseX, mouseY, guiWidth);
		}
	}

	private static void drawUnderlay(GuiGraphicsExtractor extractor, ChunkbaseEngine.UnderlayGrid grid,
			double halfWidth, double halfHeight, double cameraX, double cameraZ, double pxPerBlock,
			int guiWidth, int guiHeight) {
		if (grid == null) {
			return;
		}
		int cellPx = (int) Math.max(1.0D, Math.round(grid.cellSize() * pxPerBlock));
		if (cellPx <= 1) {
			return;
		}
		int half = grid.cellSize() / 2;
		for (int cz = 0; cz < grid.cellsZ(); cz++) {
			int blockZ = grid.minCellZ() + cz * grid.cellSize();
			int screenY = (int) Math.round(halfHeight + (blockZ - cameraZ) * pxPerBlock);
			if (screenY + cellPx < 0 || screenY > guiHeight) {
				continue;
			}
			for (int cx = 0; cx < grid.cellsX(); cx++) {
				int blockX = grid.minCellX() + cx * grid.cellSize();
				int screenX = (int) Math.round(halfWidth + (blockX - cameraX) * pxPerBlock);
				if (screenX + cellPx < 0 || screenX > guiWidth) {
					continue;
				}
				int color = grid.colors()[cz * grid.cellsX() + cx];
				if (color == 0) {
					continue;
				}
				if (XaeroBiomeSource.isExplored(blockX + half, blockZ + half)) {
					continue;
				}
				extractor.fill(screenX, screenY, screenX + cellPx, screenY + cellPx, (color & 0x00FFFFFF) | 0x59000000);
			}
		}
	}

	private static boolean isOver(int mouseX, int mouseY, int x, int y, int w, int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	private static void drawTooltip(GuiGraphicsExtractor extractor, Font font, String text, int mouseGuiX,
			int mouseGuiY, int guiWidth) {
		int textWidth = font.width(text);
		int textX = Math.min(mouseGuiX + 12, guiWidth - textWidth - 6);
		int textY = Math.max(mouseGuiY - 24, 40);
		extractor.fill(textX - 3, textY - 3, textX + textWidth + 3, textY + 11, 0xE0101010);
		extractor.text(font, text, textX, textY, 0xFFFFFFFF);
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
