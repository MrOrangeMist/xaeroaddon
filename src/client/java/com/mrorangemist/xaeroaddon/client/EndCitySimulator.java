package com.mrorangemist.xaeroaddon.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class EndCitySimulator {

	public record Result(boolean city, boolean elytra) {
	}

	private record CacheKey(long seed, int chunkX, int chunkZ) {
	}

	private static final Result NO_CITY = new Result(false, false);

	private static final Object LOCK = new Object();
	private static final int CACHE_LIMIT = 200_000;
	private static final Map<CacheKey, Result> CACHE = new ConcurrentHashMap<>();

	private static volatile boolean ready;
	private static volatile boolean broken;
	private static Holder<Structure> structure;
	private static ChunkGenerator generator;
	private static BiomeSource biomeSource;
	private static Climate.Sampler sampler;
	private static RandomState randomState;
	private static StructureTemplateManager templateManager;
	private static RegistryAccess access;
	private static LevelHeightAccessor endHeight;
	private static Field templateNameField;

	public static Result check(long seed, int chunkX, int chunkZ) {
		CacheKey key = new CacheKey(seed, chunkX, chunkZ);
		Result cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}
		synchronized (LOCK) {
			cached = CACHE.get(key);
			if (cached != null) {
				return cached;
			}
			Result result = computeUncached(seed, chunkX, chunkZ);
			if (result != null) {
				if (CACHE.size() >= CACHE_LIMIT) {
					CACHE.clear();
				}
				CACHE.put(key, result);
			}
			return result;
		}
	}

	private static Result computeUncached(long seed, int chunkX, int chunkZ) {
		if (broken) {
			return null;
		}
		try {
			if (!ready) {
				init();
				ready = true;
			}
		} catch (Throwable t) {
			broken = true;
			XaeroAddonClient.LOGGER.warn("Chunkbase: end city simulator unavailable", t);
			return null;
		}
		try {
			HolderSet<Biome> biomes = structure.value().biomes();
			StructureStart start = structure.value().generate(structure, Level.END, access, generator,
					biomeSource, sampler, randomState, templateManager,
					seed, new ChunkPos(chunkX, chunkZ), 0, endHeight, biomes::contains);
			if (!start.isValid()) {
				return NO_CITY;
			}
			boolean elytra = false;
			for (StructurePiece piece : start.getPieces()) {
				if (piece instanceof TemplateStructurePiece tsp
						&& "ship".equals(templateNameField.get(tsp))) {
					elytra = true;
					break;
				}
			}
			return new Result(true, elytra);
		} catch (Throwable t) {
			broken = true;
			XaeroAddonClient.LOGGER.warn("Chunkbase: end city simulation failed, falling back to biome rule", t);
			return null;
		}
	}



	private static void init() throws Exception {
		access = BiomePredictor.registries();
		structure = access.lookupOrThrow(Registries.STRUCTURE)
				.get(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace("end_city")))
				.orElse(null);
		if (structure == null) {
			throw new IllegalStateException("end_city structure missing");
		}
		BiomePredictor.DimContext context = BiomePredictor.endDimContext();
		if (context == null) {
			throw new IllegalStateException("end context missing");
		}
		generator = context.generator();
		biomeSource = context.source();
		sampler = context.sampler();
		randomState = context.state();
		endHeight = LevelHeightAccessor.create(0, 256);
		templateNameField = TemplateStructurePiece.class.getDeclaredField("templateName");
		templateNameField.setAccessible(true);

		PackResources pack = ServerPacksSource.createVanillaPackSource().fullResources();
		CloseableResourceManager resources = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(pack));
		Path saves = Minecraft.getInstance().gameDirectory.toPath().resolve("saves");
		LevelStorageSource.LevelStorageAccess storage = LevelStorageSource.createDefault(saves)
				.createAccess("xaeroaddon-templates");
		HolderGetter<Block> blocks = BuiltInRegistries.BLOCK;
		templateManager = new StructureTemplateManager(resources, storage,
				Minecraft.getInstance().getFixerUpper(), blocks);
	}

	private EndCitySimulator() {
	}
}
