package com.mrorangemist.xaeroaddon.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.lang.ref.WeakReference;
import java.util.List;

public final class ChunkbaseClicks {

	private static volatile WeakReference<Screen> currentScreen = new WeakReference<>(null);

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, scaledWidth, scaledHeight) -> {
			if (!screen.getClass().getName().equals("xaero.map.gui.GuiMap")) {
				return;
			}
			currentScreen = new WeakReference<>(screen);
			ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> handleClick(event));
			ScreenEvents.remove(screen).register(removed -> {
				Screen tracked = currentScreen.get();
				if (tracked == removed) {
					currentScreen = new WeakReference<>(null);
				}
			});
		});
	}

	public static boolean isOverXaeroWidget(int x, int y) {
		Screen screen = currentScreen.get();
		if (screen == null) {
			return false;
		}
		try {
			List<? extends GuiEventListener> children = screen.children();
			if (children != null) {
				for (GuiEventListener child : children) {
					if (child != null && child.isMouseOver(x, y)) {
						return true;
					}
				}
			}
		} catch (Throwable t) {
			return false;
		}
		return false;
	}

	private static void handleClick(MouseButtonEvent event) {
		if (event.button() != 0) {
			return;
		}
		if (isOverXaeroWidget((int) event.x(), (int) event.y())) {
			return;
		}
		ChunkbaseState state = ChunkbaseState.get();
		if (!state.isActive()) {
			return;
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

	public static void openFilterScreen() {
		Minecraft mc = Minecraft.getInstance();
		Screen current = mc.gui.screen();
		mc.setScreenAndShow(new ChunkbaseScreen(current));
	}

	private ChunkbaseClicks() {
	}
}
