package com.mrorangemist.xaeroaddon.client;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;

import java.util.List;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class BiomePredictor {

	record DimContext(RandomState state, BiomeSource source, BiomeResolver resolver, Climate.Sampler sampler,
			NoiseBasedChunkGenerator generator, HolderSet<Biome> strongholdBiomes) {
	}

	private static final Object LOCK = new Object();
	private static final int STRONGHOLD_SEARCH_RADIUS = 112;

	private static volatile boolean prepared;
	private static volatile boolean broken;
	private static volatile String lastError;
	private static volatile long preparedSeed;
	private static volatile DimContext overworldContext;
	private static volatile DimContext netherContext;
	private static volatile DimContext endContext;

	public static void prepare(long seed) {
		if (prepared && preparedSeed == seed) {
			return;
		}
		if (broken && preparedSeed == seed) {
			return;
		}
		synchronized (LOCK) {
			if ((prepared || broken) && preparedSeed == seed) {
				return;
			}
			try {
				RegistryAccess access = offlineRegistries();
				Holder<WorldPreset> preset = access.lookupOrThrow(Registries.WORLD_PRESET)
						.get(WorldPresets.NORMAL).orElse(null);
				if (preset == null) {
					throw new IllegalStateException("normal world preset missing");
				}
				net.minecraft.world.level.levelgen.WorldDimensions dimensions = preset.value().createWorldDimensions();
				HolderSet<Biome> strongholdBiomes = strongholdTag(access);
				overworldContext = buildContext(access, seed, noiseGenerator(dimensions, null), strongholdBiomes);
				netherContext = buildContext(access, seed,
						noiseGenerator(dimensions, LevelStem.NETHER), null);
				endContext = buildContext(access, seed,
						noiseGenerator(dimensions, LevelStem.END), null);
				preparedSeed = seed;
				prepared = true;
				broken = false;
				lastError = null;
				XaeroAddonClient.LOGGER.info("Chunkbase: biome predictor ready for seed {}", seed);
			} catch (Throwable t) {
				broken = true;
				preparedSeed = seed;
				prepared = false;
				lastError = "биомы: " + t.getClass().getSimpleName();
				XaeroAddonClient.LOGGER.warn("Chunkbase: offline biome prediction unavailable", t);
			}
		}
	}

	private static volatile RegistryAccess.Frozen vanillaRegistries;

	public static RegistryAccess.Frozen registries() {
		return offlineRegistries();
	}

	public static DimContext endDimContext() {
		return prepared && !broken ? endContext : null;
	}

	private static RegistryAccess.Frozen offlineRegistries() {
		RegistryAccess.Frozen cached = vanillaRegistries;
		if (cached != null) {
			return cached;
		}
		synchronized (LOCK) {
			cached = vanillaRegistries;
			if (cached != null) {
				return cached;
			}
			LayeredRegistryAccess<RegistryLayer> layers = RegistryLayer.createRegistryAccess();
			PackResources pack = ServerPacksSource.createVanillaPackSource().fullResources();
			try (CloseableResourceManager rm = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(pack))) {
				RegistryAccess.Frozen loadingAccess = layers.getAccessForLoading(RegistryLayer.WORLD);
				List<HolderLookup.RegistryLookup<?>> lookups = TagLoader.buildUpdatedLookups(loadingAccess,
						TagLoader.loadTagsForExistingRegistries(rm, loadingAccess));
				cached = RegistryDataLoader.load(rm, lookups, RegistryDataLoader.WORLD_REGISTRIES,
						Runnable::run).join();
				vanillaRegistries = cached;
				return cached;
			}
		}
	}

	private static NoiseBasedChunkGenerator noiseGenerator(
			net.minecraft.world.level.levelgen.WorldDimensions dimensions, ResourceKey<LevelStem> stem) {
		ChunkGenerator generator = stem == null
				? dimensions.overworld()
				: dimensions.get(stem).map(LevelStem::generator).orElse(null);
		if (generator == null) {
			return null;
		}
		if (!(generator instanceof NoiseBasedChunkGenerator noiseGen)) {
			throw new IllegalStateException("not a noise generator: " + generator.getClass().getName());
		}
		return noiseGen;
	}

	private static HolderSet<Biome> strongholdTag(RegistryAccess access) {
		TagKey<Biome> tag = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("stronghold_biased_to"));
		return access.lookupOrThrow(Registries.BIOME).get(tag).orElse(null);
	}

	private static DimContext buildContext(RegistryAccess access, long seed, NoiseBasedChunkGenerator generator,
			HolderSet<Biome> strongholdBiomes) {
		if (generator == null) {
			return null;
		}
		RandomState state = RandomState.create(access.lookupOrThrow(Registries.NOISE), seed,
				generator.generatorSettings().value());
		Climate.Sampler sampler = state.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
		BiomeSource source = generator.getBiomeSource();
		BiomeResolver resolver = source.createResolver(sampler);
		return new DimContext(state, source, resolver, sampler, generator, strongholdBiomes);
	}

	public static boolean available() {
		return prepared && !broken;
	}

	public static String lastError() {
		return lastError;
	}

	public static Holder<Biome> biomeAt(ResourceKey<Level> dim, int blockX, int blockZ, int sampleY) {
		DimContext context = contextFor(dim);
		if (context == null) {
			return null;
		}
		try {
			return context.resolver().getNoiseBiome(blockX >> 2, sampleY >> 2, blockZ >> 2);
		} catch (Throwable t) {
			broken = true;
			prepared = false;
			lastError = "биомы: " + t.getClass().getSimpleName();
			XaeroAddonClient.LOGGER.warn("Chunkbase: biome sampling failed, predictor disabled", t);
			return null;
		}
	}

	public static ChunkPos shiftStronghold(ResourceKey<Level> dim, int ringChunkX, int ringChunkZ,
			RandomSource random) {
		DimContext context = contextFor(dim);
		if (context == null || context.strongholdBiomes() == null) {
			return null;
		}
		try {
			HolderSet<Biome> preferred = context.strongholdBiomes();
			Pair<BlockPos, Holder<Biome>> found = context.source().findBiomeHorizontal(
					SectionPos.sectionToBlockCoord(ringChunkX, 8), 0,
					SectionPos.sectionToBlockCoord(ringChunkZ, 8), STRONGHOLD_SEARCH_RADIUS,
					preferred::contains, random, context.state());
			if (found == null) {
				return null;
			}
			BlockPos pos = found.getFirst();
			return new ChunkPos(SectionPos.blockToSectionCoord(pos.getX()),
					SectionPos.blockToSectionCoord(pos.getZ()));
		} catch (Throwable t) {
			XaeroAddonClient.LOGGER.warn("Chunkbase: stronghold biome shift failed", t);
			return null;
		}
	}

	public static int biomeColor(ResourceKey<Level> dim, int blockX, int blockZ, int sampleY) {
		Holder<Biome> holder = biomeAt(dim, blockX, blockZ, sampleY);
		if (holder == null) {
			return 0;
		}
		try {
			Biome biome = holder.value();
			String name = holder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
			int color = name.contains("ocean") || name.contains("river")
					? biome.getWaterColor()
					: mix(biome.getGrassColor(blockX, blockZ), biome.getFoliageColor(), 0.75D);
			return 0xFF000000 | color;
		} catch (Throwable t) {
			return 0;
		}
	}

	private static int mix(int a, int b, double weightA) {
		int ar = (a >> 16) & 0xFF;
		int ag = (a >> 8) & 0xFF;
		int ab = a & 0xFF;
		int br = (b >> 16) & 0xFF;
		int bg = (b >> 8) & 0xFF;
		int bb = b & 0xFF;
		int r = (int) Math.round(ar * weightA + br * (1.0D - weightA));
		int g = (int) Math.round(ag * weightA + bg * (1.0D - weightA));
		int bl = (int) Math.round(ab * weightA + bb * (1.0D - weightA));
		return (r << 16) | (g << 8) | bl;
	}

	private static DimContext contextFor(ResourceKey<Level> dim) {
		DimContext context;
		if (dim.identifier().equals(Level.OVERWORLD.identifier())) {
			context = overworldContext;
		} else if (dim.identifier().equals(Level.NETHER.identifier())) {
			context = netherContext;
		} else if (dim.identifier().getPath().equals("the_end")) {
			context = endContext;
		} else {
			context = null;
		}
		if (context != null && (!prepared || broken)) {
			return null;
		}
		return context;
	}

	private BiomePredictor() {
	}
}
