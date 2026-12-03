package com.mrorangemist.xaeroaddon.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;

public final class ChunkbaseClicks {

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, scaledWidth, scaledHeight) -> {
			if (!screen.getClass().getName().equals("xaero.map.gui.GuiMap")) {
				return;
			}
			ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> handleClick(event));
		});
	}

	private static void handleClick(MouseButtonEvent event) {
		if (event.button() != 0) {
			return;
		}
		ChunkbaseState state = ChunkbaseState.get();
		if (!state.isActive()) {
			return;
		}
		List<ChunkbaseOverlay.Chip> chips = ChunkbaseOverlay.snapshotChips();
		for (ChunkbaseOverlay.Chip chip : chips) {
			if (event.x() >= chip.x() && event.x() < chip.x() + chip.w()
					&& event.y() >= chip.y() && event.y() < chip.y() + chip.h()) {
				Minecraft mc = Minecraft.getInstance();
				if (chip.setId().equals(ChunkbaseOverlay.ALL_OFF_CHIP) || chip.setId().equals(ChunkbaseOverlay.ALL_ON_CHIP)) {
					state.setAll(chip.setId().equals(ChunkbaseOverlay.ALL_ON_CHIP));
					if (mc.player != null) {
						mc.player.sendOverlayMessage(Component.literal(chip.setId().equals(ChunkbaseOverlay.ALL_ON_CHIP)
								? "Все структуры показаны" : "Все структуры скрыты"));
					}
					return;
				}
				state.setEnabled(chip.setId(), !chip.on());
				if (mc.player != null) {
					mc.player.sendOverlayMessage(Component.literal(
							chip.label() + ": " + (chip.on() ? "скрыто" : "показано")));
				}
				return;
			}
		}
		List<ChunkbaseOverlay.ScreenMarker> hits = ChunkbaseOverlay.snapshotHits();
		if (hits.isEmpty()) {
			return;
		}
		ChunkbaseOverlay.ScreenMarker best = null;
		double bestDistSq = Double.MAX_VALUE;
		for (ChunkbaseOverlay.ScreenMarker hit : hits) {
			double dx = hit.screenX() - event.x();
			double dy = hit.screenY() - event.y();
			double distSq = dx * dx + dy * dy;
			if (distSq <= ChunkbaseOverlay.HOVER_RADIUS_SQ && distSq < bestDistSq) {
				bestDistSq = distSq;
				best = hit;
			}
		}
		if (best == null) {
			return;
		}
		StructureMarker marker = best.marker();
		Minecraft mc = Minecraft.getInstance();
		int y = mc.player != null ? mc.player.getBlockY() : 64;
		String name = marker.label();
		if (WaypointBridge.addWaypoint(marker.blockX(), y, marker.blockZ(), name, marker.symbol(), marker.color())) {
			if (mc.player != null) {
				mc.player.sendOverlayMessage(Component.literal(
						"Метка добавлена: " + name + " " + marker.blockX() + " " + y + " " + marker.blockZ()));
			}
		} else if (mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal("Такая метка уже есть или миникарта Xaero недоступна."));
		}
	}

	private ChunkbaseClicks() {
	}
}
