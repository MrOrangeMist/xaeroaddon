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

	public record Chip(String setId, String symbol, String label, int color, boolean on, int x, int y, int w, int h) {
	}

	public static final String ALL_OFF_CHIP = "__all_off__";
	public static final String ALL_ON_CHIP = "__all_on__";
	public static final int HOVER_RADIUS_SQ = 400;
	private static final double DOT_ZOOM = 0.15D;
	private static final double ICON_ZOOM = 0.35D;
	private static final double LABEL_ZOOM = 0.8D;
	private static final int BUCKET_PX = 10;
	private static final long ERROR_LOG_INTERVAL_NANOS = 60_000_000_000L;

	private static final List<ScreenMarker> HITS = new ArrayList<>();
	private static final List<Chip> CHIPS = new ArrayList<>();
	private static volatile long lastErrorNanos;

	public static List<ScreenMarker> snapshotHits() {
		synchronized (HITS) {
			return new ArrayList<>(HITS);
		}
	}

	public static List<Chip> snapshotChips() {
		synchronized (CHIPS) {
			return new ArrayList<>(CHIPS);
		}
	}

	public static void render(GuiGraphicsExtractor extractor, double cameraX, double cameraZ, double scale,
			int mouseWindowX, int mouseWindowY, ResourceKey<Level> viewedDim) {
		ChunkbaseState state = ChunkbaseState.get();
		if (!state.isActive()) {
			synchronized (HITS) {
				HITS.clear();
			}
			synchronized (CHIPS) {
				CHIPS.clear();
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
		Font font = mc.font;
		if (result != null && sameDim(result.dim(), viewedDim)) {
			boolean dots = pxPerBlock < DOT_ZOOM;
			boolean icons = pxPerBlock >= ICON_ZOOM;
			boolean labels = pxPerBlock >= LABEL_ZOOM;
			HashSet<Long> seen = dots ? new HashSet<>() : null;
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
				drawTooltip(extractor, font, text, mouseGuiX, mouseGuiY, guiWidth);
			}
		}
		synchronized (HITS) {
			HITS.clear();
			HITS.addAll(hits);
		}
		List<Chip> chips = drawChips(extractor, font, state, mouseGuiX, mouseGuiY, guiWidth);
		synchronized (CHIPS) {
			CHIPS.clear();
			CHIPS.addAll(chips);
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
		}
		int statusWidth = font.width(status);
		extractor.fill(2, 2, statusWidth + 6, 14, 0x90000000);
		extractor.text(font, status, 4, 4, statusColor);
	}

	private static List<Chip> drawChips(GuiGraphicsExtractor extractor, Font font, ChunkbaseState state,
			int mouseGuiX, int mouseGuiY, int guiWidth) {
		List<Chip> chips = new ArrayList<>();
		int x = 4;
		int y = 17;
		Chip hovered = null;
		for (String setId : StructureSetMeta.orderedIds()) {
			StructureSetMeta.Meta meta = StructureSetMeta.forSet(setId);
			if (meta == null) {
				continue;
			}
			boolean on = state.isEnabled(setId);
			int w = font.width(meta.symbol()) + 7;
			if (x + w > guiWidth - 4) {
				x = 4;
				y += 13;
			}
			drawChip(extractor, font, x, y, w, meta.color(), meta.symbol(), on);
			Chip chip = new Chip(setId, meta.symbol(), meta.label(), meta.color(), on, x - 1, y - 1, w + 2, 12);
			if (isChipHovered(chip, mouseGuiX, mouseGuiY)) {
				hovered = chip;
			}
			chips.add(chip);
			x += w + 3;
		}
		if (x + 10 > guiWidth - 4) {
			x = 4;
			y += 13;
		} else {
			x += 8;
		}
		int wAll = font.width("−") + 7;
		boolean anyOn = StructureSetMeta.orderedIds().stream().anyMatch(state::isEnabled);
		drawChip(extractor, font, x, y, wAll, 0xFFAAAAAA, "−", false);
		Chip allOff = new Chip(ALL_OFF_CHIP, "−", "Скрыть все структуры", 0xFFAAAAAA, false, x - 1, y - 1, wAll + 2, 12);
		if (isChipHovered(allOff, mouseGuiX, mouseGuiY)) {
			hovered = allOff;
		}
		chips.add(allOff);
		x += wAll + 3;
		int wAllOn = font.width("+") + 7;
		drawChip(extractor, font, x, y, wAllOn, 0xFFAAAAAA, "+", true);
		Chip allOn = new Chip(ALL_ON_CHIP, "+", "Показать все структуры", 0xFFAAAAAA, anyOn, x - 1, y - 1, wAllOn + 2, 12);
		if (isChipHovered(allOn, mouseGuiX, mouseGuiY)) {
			hovered = allOn;
		}
		chips.add(allOn);
		if (hovered != null) {
			String text = hovered.label() + " | ЛКМ: " + (hovered.on() ? "скрыть" : "показать");
			drawTooltip(extractor, font, text, mouseGuiX, mouseGuiY, guiWidth);
		}
		return chips;
	}

	private static void drawChip(GuiGraphicsExtractor extractor, Font font, int x, int y, int w, int color,
			String symbol, boolean on) {
		if (on) {
			extractor.fill(x - 1, y - 1, x + w + 1, y + 11, 0xC0000000);
			extractor.fill(x, y, x + w, y + 10, color);
		} else {
			extractor.fill(x - 1, y - 1, x + w + 1, y + 11, 0x60000000);
			extractor.fill(x, y, x + w, y + 10, 0xFF2A2A2A);
		}
		extractor.text(font, symbol, x + 3, y + 1, on ? 0xFFFFFFFF : 0xFF909090);
	}

	private static boolean isChipHovered(Chip chip, int mouseGuiX, int mouseGuiY) {
		double dx = mouseGuiX - (chip.x() + chip.w() / 2.0D);
		double dy = mouseGuiY - (chip.y() + chip.h() / 2.0D);
		return dx * dx + dy * dy <= 144.0D;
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
