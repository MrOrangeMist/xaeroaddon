package com.mrorangemist.xaeroaddon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

public class XaeroAddonClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("xaeroaddon");

	private static KeyMapping filterKey;

	@Override
	public void onInitializeClient() {
		ChunkbaseState.get().load();
		ChunkbaseCommands.register();
		ChunkbaseClicks.register();
		filterKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.xaeroaddon.filter", InputConstants.Type.KEYBOARD, InputConstants.KEY_K,
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath("xaeroaddon", "filter"))));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (filterKey.consumeClick()) {
				openFilter();
			}
		});
		LOGGER.info("Xaero Chunkbase Addon loaded. Use /chunkbase <seed> to enable structure prediction.");
	}

	private static void openFilter() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		if (mc.gui.screen() != null && !mc.gui.screen().getClass().getName().equals("xaero.map.gui.GuiMap")) {
			return;
		}
		mc.setScreenAndShow(new ChunkbaseScreen(mc.gui.screen()));
	}
}
