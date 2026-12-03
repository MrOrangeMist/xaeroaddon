package com.mrorangemist.xaeroaddon.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class ChunkbaseState {

	private record Config(long seed, boolean active, Map<String, Boolean> toggles, Boolean underlay) {
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static final ChunkbaseState INSTANCE = new ChunkbaseState();

	private long seed;
	private boolean active;
	private boolean underlay = false;
	private final Map<String, Boolean> toggles = new HashMap<>();
	private final ChunkbaseEngine engine = new ChunkbaseEngine();

	public static ChunkbaseState get() {
		return INSTANCE;
	}

	public boolean isActive() {
		return active;
	}

	public long getSeed() {
		return seed;
	}

	public ChunkbaseEngine getEngine() {
		return engine;
	}

	public void setSeed(long newSeed) {
		seed = newSeed;
		active = true;
		engine.invalidate();
		save();
	}

	public void clear() {
		active = false;
		engine.invalidate();
		save();
	}

	public boolean isUnderlay() {
		return underlay;
	}

	public void setUnderlay(boolean value) {
		underlay = value;
		save();
	}

	public boolean isEnabled(String setId) {
		Boolean value = toggles.get(setId);
		if (value != null) {
			return value;
		}
		StructureSetMeta.Meta meta = StructureSetMeta.forSet(setId);
		return meta == null || meta.defaultOn();
	}

	public void setEnabled(String setId, boolean enabled) {
		toggles.put(setId, enabled);
		engine.invalidate();
		save();
	}

	public void setAll(boolean enabled) {
		for (String setId : StructureSetMeta.orderedIds()) {
			toggles.put(setId, enabled);
		}
		engine.invalidate();
		save();
	}

	public void load() {
		Path file = configPath();
		if (!Files.exists(file)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(file)) {
			Config config = GSON.fromJson(reader, Config.class);
			if (config == null) {
				return;
			}
			seed = config.seed();
			active = config.active();
			underlay = config.underlay() != null && config.underlay();
			toggles.clear();
			if (config.toggles() != null) {
				toggles.putAll(config.toggles());
			}
		} catch (Exception e) {
			XaeroAddonClient.LOGGER.warn("Failed to read xaeroaddon config", e);
		}
	}

	public void save() {
		Path file = configPath();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(new Config(seed, active, new HashMap<>(toggles), underlay), writer);
			}
		} catch (IOException e) {
			XaeroAddonClient.LOGGER.warn("Failed to write xaeroaddon config", e);
		}
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("xaeroaddon.json");
	}

	private ChunkbaseState() {
	}
}
