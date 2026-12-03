package com.mrorangemist.xaeroaddon.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class XaeroAddonClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("xaeroaddon");

	@Override
	public void onInitializeClient() {
		ChunkbaseState.get().load();
		ChunkbaseCommands.register();
		ChunkbaseClicks.register();
		LOGGER.info("Xaero Chunkbase Addon loaded. Use /chunkbase <seed> to enable structure prediction.");
	}
}
