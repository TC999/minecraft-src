package net.minecraft.data.worldgen.biome;

import net.minecraft.core.HolderGetter;
import net.minecraft.data.worldgen.BiomeDefaultFeatures;
import net.minecraft.data.worldgen.Carvers;
import net.minecraft.data.worldgen.placement.AquaticPlacements;
import net.minecraft.data.worldgen.placement.MiscOverworldPlacements;
import net.minecraft.data.worldgen.placement.VegetationPlacements;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.AmbientMoodSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings.Builder;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.jetbrains.annotations.Nullable;

public class OverworldBiomes {
	protected static final int NORMAL_WATER_COLOR = 4159204;
	protected static final int NORMAL_WATER_FOG_COLOR = 329011;
	private static final int OVERWORLD_FOG_COLOR = 12638463;
	@Nullable
	private static final Music NORMAL_MUSIC = null;
	public static final int SWAMP_SKELETON_WEIGHT = 70;

	protected static int calculateSkyColor(float temperature) {
		float f = temperature / 3.0F;
		f = Mth.clamp(f, -1.0F, 1.0F);
		return Mth.hsvToRgb(0.62222224F - f * 0.05F, 0.5F + f * 0.1F, 1.0F);
	}

	private static Biome biome(
		boolean hasPercipitation,
		float temperature,
		float downfall,
		Builder mobSpawnSettings,
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder generationSettings,
		@Nullable Music backgroundMusic
	) {
		return biome(hasPercipitation, temperature, downfall, 4159204, 329011, null, null, mobSpawnSettings, generationSettings, backgroundMusic);
	}

	private static Biome biome(
		boolean hasPrecipitation,
		float temperature,
		float downfall,
		int waterColor,
		int waterFogColor,
		@Nullable Integer grassColorOverride,
		@Nullable Integer foliageColorOverride,
		Builder mobSpawnSettings,
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder generationSettings,
		@Nullable Music backgroundMusic
	) {
		BiomeSpecialEffects.Builder builder = new BiomeSpecialEffects.Builder()
			.waterColor(waterColor)
			.waterFogColor(waterFogColor)
			.fogColor(12638463)
			.skyColor(calculateSkyColor(temperature))
			.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
			.backgroundMusic(backgroundMusic);
		if (grassColorOverride != null) {
			builder.grassColorOverride(grassColorOverride);
		}

		if (foliageColorOverride != null) {
			builder.foliageColorOverride(foliageColorOverride);
		}

		return new Biome.BiomeBuilder()
			.hasPrecipitation(hasPrecipitation)
			.temperature(temperature)
			.downfall(downfall)
			.specialEffects(builder.build())
			.mobSpawnSettings(mobSpawnSettings.build())
			.generationSettings(generationSettings.build())
			.build();
	}

	private static void globalOverworldGeneration(net.minecraft.world.level.biome.BiomeGenerationSettings.Builder generationSettings) {
		BiomeDefaultFeatures.addDefaultCarversAndLakes(generationSettings);
		BiomeDefaultFeatures.addDefaultCrystalFormations(generationSettings);
		BiomeDefaultFeatures.addDefaultMonsterRoom(generationSettings);
		BiomeDefaultFeatures.addDefaultUndergroundVariety(generationSettings);
		BiomeDefaultFeatures.addDefaultSprings(generationSettings);
		BiomeDefaultFeatures.addSurfaceFreezing(generationSettings);
	}

	public static Biome oldGrowthTaiga(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isSpruce) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 8, 4, 4));
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 4, 2, 3));
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.FOX, 8, 2, 4));
		if (isSpruce) {
			BiomeDefaultFeatures.commonSpawns(builder);
		} else {
			BiomeDefaultFeatures.caveSpawns(builder);
			BiomeDefaultFeatures.monsters(builder, 100, 25, 100, false);
		}

		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addMossyStoneBlock(builder2);
		BiomeDefaultFeatures.addFerns(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		builder2.addFeature(
			Decoration.VEGETAL_DECORATION, isSpruce ? VegetationPlacements.TREES_OLD_GROWTH_SPRUCE_TAIGA : VegetationPlacements.TREES_OLD_GROWTH_PINE_TAIGA
		);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addGiantTaigaVegetation(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		BiomeDefaultFeatures.addCommonBerryBushes(builder2);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_OLD_GROWTH_TAIGA);
		return biome(true, isSpruce ? 0.25F : 0.3F, 0.8F, builder, builder2, music);
	}

	public static Biome sparseJungle(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.baseJungleSpawns(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 8, 2, 4));
		return baseJungle(placedFeatures, worldCarvers, 0.8F, false, true, false, builder, Musics.createGameMusic(SoundEvents.MUSIC_BIOME_SPARSE_JUNGLE));
	}

	public static Biome jungle(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.baseJungleSpawns(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.PARROT, 40, 1, 2))
			.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.OCELOT, 2, 1, 3))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.PANDA, 1, 1, 2));
		return baseJungle(placedFeatures, worldCarvers, 0.9F, false, false, true, builder, Musics.createGameMusic(SoundEvents.MUSIC_BIOME_JUNGLE));
	}

	public static Biome bambooJungle(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.baseJungleSpawns(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.PARROT, 40, 1, 2))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.PANDA, 80, 1, 2))
			.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.OCELOT, 2, 1, 1));
		return baseJungle(placedFeatures, worldCarvers, 0.9F, true, false, true, builder, Musics.createGameMusic(SoundEvents.MUSIC_BIOME_BAMBOO_JUNGLE));
	}

	private static Biome baseJungle(
		HolderGetter<PlacedFeature> placedFeatures,
		HolderGetter<ConfiguredWorldCarver<?>> worldCarvers,
		float downfall,
		boolean isBambooJungle,
		boolean isSparse,
		boolean addBamboo,
		Builder mobSpawnSettings,
		Music backgroudMusic
	) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		if (isBambooJungle) {
			BiomeDefaultFeatures.addBambooVegetation(builder);
		} else {
			if (addBamboo) {
				BiomeDefaultFeatures.addLightBambooVegetation(builder);
			}

			if (isSparse) {
				BiomeDefaultFeatures.addSparseJungleTrees(builder);
			} else {
				BiomeDefaultFeatures.addJungleTrees(builder);
			}
		}

		BiomeDefaultFeatures.addWarmFlowers(builder);
		BiomeDefaultFeatures.addJungleGrass(builder);
		BiomeDefaultFeatures.addDefaultMushrooms(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		BiomeDefaultFeatures.addJungleVines(builder);
		if (isSparse) {
			BiomeDefaultFeatures.addSparseJungleMelons(builder);
		} else {
			BiomeDefaultFeatures.addJungleMelons(builder);
		}

		return biome(true, 0.95F, downfall, mobSpawnSettings, builder, backgroudMusic);
	}

	public static Biome windsweptHills(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isForest) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.LLAMA, 5, 4, 6));
		BiomeDefaultFeatures.commonSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		if (isForest) {
			BiomeDefaultFeatures.addMountainForestTrees(builder2);
		} else {
			BiomeDefaultFeatures.addMountainTrees(builder2);
		}

		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addDefaultGrass(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		BiomeDefaultFeatures.addExtraEmeralds(builder2);
		BiomeDefaultFeatures.addInfestedStone(builder2);
		return biome(true, 0.2F, 0.3F, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome desert(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.desertSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		BiomeDefaultFeatures.addFossilDecoration(builder2);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addDefaultGrass(builder2);
		BiomeDefaultFeatures.addDesertVegetation(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDesertExtraVegetation(builder2);
		BiomeDefaultFeatures.addDesertExtraDecoration(builder2);
		return biome(false, 2.0F, 0.0F, builder, builder2, Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DESERT));
	}

	public static Biome plains(
		HolderGetter<PlacedFeature> placedFeatures,
		HolderGetter<ConfiguredWorldCarver<?>> worldCarvers,
		boolean isSunflowerPlains,
		boolean isCold,
		boolean isIceSpikes
	) {
		Builder builder = new Builder();
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		if (isCold) {
			builder.creatureGenerationProbability(0.07F);
			BiomeDefaultFeatures.snowySpawns(builder);
			if (isIceSpikes) {
				builder2.addFeature(Decoration.SURFACE_STRUCTURES, MiscOverworldPlacements.ICE_SPIKE);
				builder2.addFeature(Decoration.SURFACE_STRUCTURES, MiscOverworldPlacements.ICE_PATCH);
			}
		} else {
			BiomeDefaultFeatures.plainsSpawns(builder);
			BiomeDefaultFeatures.addPlainGrass(builder2);
			if (isSunflowerPlains) {
				builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_SUNFLOWER);
			}
		}

		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		if (isCold) {
			BiomeDefaultFeatures.addSnowyTrees(builder2);
			BiomeDefaultFeatures.addDefaultFlowers(builder2);
			BiomeDefaultFeatures.addDefaultGrass(builder2);
		} else {
			BiomeDefaultFeatures.addPlainVegetation(builder2);
		}

		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		if (isSunflowerPlains) {
			builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_SUGAR_CANE);
			builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.PATCH_PUMPKIN);
		} else {
			BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		}

		float f = isCold ? 0.0F : 0.8F;
		return biome(true, f, isCold ? 0.5F : 0.4F, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome mushroomFields(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.mooshroomSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addMushroomFieldVegetation(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		return biome(true, 0.9F, 1.0F, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome savanna(
		HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isShatteredSavanna, boolean isPlateau
	) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder);
		if (!isShatteredSavanna) {
			BiomeDefaultFeatures.addSavannaGrass(builder);
		}

		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		if (isShatteredSavanna) {
			BiomeDefaultFeatures.addShatteredSavannaTrees(builder);
			BiomeDefaultFeatures.addDefaultFlowers(builder);
			BiomeDefaultFeatures.addShatteredSavannaGrass(builder);
		} else {
			BiomeDefaultFeatures.addSavannaTrees(builder);
			BiomeDefaultFeatures.addWarmFlowers(builder);
			BiomeDefaultFeatures.addSavannaExtraGrass(builder);
		}

		BiomeDefaultFeatures.addDefaultMushrooms(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		Builder builder2 = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder2);
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.HORSE, 1, 2, 6))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.DONKEY, 1, 1, 1))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.ARMADILLO, 10, 2, 3));
		BiomeDefaultFeatures.commonSpawns(builder2);
		if (isPlateau) {
			builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.LLAMA, 8, 4, 4));
			builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 8, 4, 8));
		}

		return biome(false, 2.0F, 0.0F, builder2, builder, NORMAL_MUSIC);
	}

	public static Biome badlands(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean trees) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.commonSpawns(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.ARMADILLO, 6, 1, 2));
		builder.creatureGenerationProbability(0.03F);
		if (trees) {
			builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 2, 4, 8));
			builder.creatureGenerationProbability(0.04F);
		}

		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addExtraGold(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		if (trees) {
			BiomeDefaultFeatures.addBadlandsTrees(builder2);
		}

		BiomeDefaultFeatures.addBadlandGrass(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addBadlandExtraVegetation(builder2);
		return new Biome.BiomeBuilder()
			.hasPrecipitation(false)
			.temperature(2.0F)
			.downfall(0.0F)
			.specialEffects(
				new BiomeSpecialEffects.Builder()
					.waterColor(4159204)
					.waterFogColor(329011)
					.fogColor(12638463)
					.skyColor(calculateSkyColor(2.0F))
					.foliageColorOverride(10387789)
					.grassColorOverride(9470285)
					.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
					.backgroundMusic(Musics.createGameMusic(SoundEvents.MUSIC_BIOME_BADLANDS))
					.build()
			)
			.mobSpawnSettings(builder.build())
			.generationSettings(builder2.build())
			.build();
	}

	private static Biome baseOcean(
		Builder mobSpawnSettings, int waterColor, int waterFogColor, net.minecraft.world.level.biome.BiomeGenerationSettings.Builder generationSettings
	) {
		return biome(true, 0.5F, 0.5F, waterColor, waterFogColor, null, null, mobSpawnSettings, generationSettings, NORMAL_MUSIC);
	}

	private static net.minecraft.world.level.biome.BiomeGenerationSettings.Builder baseOceanGeneration(
		HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers
	) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addWaterTrees(builder);
		BiomeDefaultFeatures.addDefaultFlowers(builder);
		BiomeDefaultFeatures.addDefaultGrass(builder);
		BiomeDefaultFeatures.addDefaultMushrooms(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		return builder;
	}

	public static Biome coldOcean(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isDeep) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.oceanSpawns(builder, 3, 4, 15);
		builder.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.SALMON, 15, 1, 5));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = baseOceanGeneration(placedFeatures, worldCarvers);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, isDeep ? AquaticPlacements.SEAGRASS_DEEP_COLD : AquaticPlacements.SEAGRASS_COLD);
		BiomeDefaultFeatures.addColdOceanExtraVegetation(builder2);
		return baseOcean(builder, 4020182, 329011, builder2);
	}

	public static Biome ocean(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isDeep) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.oceanSpawns(builder, 1, 4, 10);
		builder.addSpawn(MobCategory.WATER_CREATURE, new SpawnerData(EntityType.DOLPHIN, 1, 1, 2));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = baseOceanGeneration(placedFeatures, worldCarvers);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, isDeep ? AquaticPlacements.SEAGRASS_DEEP : AquaticPlacements.SEAGRASS_NORMAL);
		BiomeDefaultFeatures.addColdOceanExtraVegetation(builder2);
		return baseOcean(builder, 4159204, 329011, builder2);
	}

	public static Biome lukeWarmOcean(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isDeep) {
		Builder builder = new Builder();
		if (isDeep) {
			BiomeDefaultFeatures.oceanSpawns(builder, 8, 4, 8);
		} else {
			BiomeDefaultFeatures.oceanSpawns(builder, 10, 2, 15);
		}

		builder.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.PUFFERFISH, 5, 1, 3))
			.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.TROPICAL_FISH, 25, 8, 8))
			.addSpawn(MobCategory.WATER_CREATURE, new SpawnerData(EntityType.DOLPHIN, 2, 1, 2));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = baseOceanGeneration(placedFeatures, worldCarvers);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, isDeep ? AquaticPlacements.SEAGRASS_DEEP_WARM : AquaticPlacements.SEAGRASS_WARM);
		BiomeDefaultFeatures.addLukeWarmKelp(builder2);
		return baseOcean(builder, 4566514, 267827, builder2);
	}

	public static Biome warmOcean(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder().addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.PUFFERFISH, 15, 1, 3));
		BiomeDefaultFeatures.warmOceanSpawns(builder, 10, 4);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = baseOceanGeneration(placedFeatures, worldCarvers)
			.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.WARM_OCEAN_VEGETATION)
			.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.SEAGRASS_WARM)
			.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.SEA_PICKLE);
		return baseOcean(builder, 4445678, 270131, builder2);
	}

	public static Biome frozenOcean(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isDeep) {
		Builder builder = new Builder()
			.addSpawn(MobCategory.WATER_CREATURE, new SpawnerData(EntityType.SQUID, 1, 1, 4))
			.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.SALMON, 15, 1, 5))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.POLAR_BEAR, 1, 1, 2));
		BiomeDefaultFeatures.commonSpawns(builder);
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.DROWNED, 5, 1, 1));
		float f = isDeep ? 0.5F : 0.0F;
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		BiomeDefaultFeatures.addIcebergs(builder2);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addBlueIce(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addWaterTrees(builder2);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addDefaultGrass(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		return new Biome.BiomeBuilder()
			.hasPrecipitation(true)
			.temperature(f)
			.temperatureAdjustment(Biome.TemperatureModifier.FROZEN)
			.downfall(0.5F)
			.specialEffects(
				new BiomeSpecialEffects.Builder()
					.waterColor(3750089)
					.waterFogColor(329011)
					.fogColor(12638463)
					.skyColor(calculateSkyColor(f))
					.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
					.build()
			)
			.mobSpawnSettings(builder.build())
			.generationSettings(builder2.build())
			.build();
	}

	public static Biome forest(
		HolderGetter<PlacedFeature> placedFeatures,
		HolderGetter<ConfiguredWorldCarver<?>> worldCarvers,
		boolean isBirchForest,
		boolean tallBirchTrees,
		boolean isFlowerForest
	) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder);
		Music music;
		if (isFlowerForest) {
			music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_FLOWER_FOREST);
			builder.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.FLOWER_FOREST_FLOWERS);
		} else {
			music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_FOREST);
			BiomeDefaultFeatures.addForestFlowers(builder);
		}

		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		if (isFlowerForest) {
			builder.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.TREES_FLOWER_FOREST);
			builder.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.FLOWER_FLOWER_FOREST);
			BiomeDefaultFeatures.addDefaultGrass(builder);
		} else {
			if (isBirchForest) {
				if (tallBirchTrees) {
					BiomeDefaultFeatures.addTallBirchTrees(builder);
				} else {
					BiomeDefaultFeatures.addBirchTrees(builder);
				}
			} else {
				BiomeDefaultFeatures.addOtherBirchTrees(builder);
			}

			BiomeDefaultFeatures.addDefaultFlowers(builder);
			BiomeDefaultFeatures.addForestGrass(builder);
		}

		BiomeDefaultFeatures.addDefaultMushrooms(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		Builder builder2 = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder2);
		BiomeDefaultFeatures.commonSpawns(builder2);
		if (isFlowerForest) {
			builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 4, 2, 3));
		} else if (!isBirchForest) {
			builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 5, 4, 4));
		}

		float f = isBirchForest ? 0.6F : 0.7F;
		return biome(true, f, isBirchForest ? 0.6F : 0.8F, builder2, builder, music);
	}

	public static Biome taiga(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isCold) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder);
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 8, 4, 4))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 4, 2, 3))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.FOX, 8, 2, 4));
		BiomeDefaultFeatures.commonSpawns(builder);
		float f = isCold ? -0.5F : 0.25F;
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addFerns(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addTaigaTrees(builder2);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addTaigaGrass(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		if (isCold) {
			BiomeDefaultFeatures.addRareBerryBushes(builder2);
		} else {
			BiomeDefaultFeatures.addCommonBerryBushes(builder2);
		}

		return biome(true, f, isCold ? 0.4F : 0.8F, isCold ? 4020182 : 4159204, 329011, null, null, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome darkForest(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isPaleGarden) {
		Builder builder = new Builder();
		if (!isPaleGarden) {
			BiomeDefaultFeatures.farmAnimals(builder);
		}

		BiomeDefaultFeatures.commonSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, isPaleGarden ? VegetationPlacements.PALE_GARDEN_VEGETATION : VegetationPlacements.DARK_FOREST_VEGETATION);
		if (!isPaleGarden) {
			BiomeDefaultFeatures.addForestFlowers(builder2);
		} else {
			builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.PALE_MOSS_PATCH);
			builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.PALE_GARDEN_FLOWERS);
		}

		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		if (!isPaleGarden) {
			BiomeDefaultFeatures.addDefaultFlowers(builder2);
		} else {
			builder2.addFeature(Decoration.VEGETAL_DECORATION, VegetationPlacements.FLOWER_PALE_GARDEN);
		}

		BiomeDefaultFeatures.addForestGrass(builder2);
		if (!isPaleGarden) {
			BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		}

		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		return new Biome.BiomeBuilder()
			.hasPrecipitation(true)
			.temperature(0.7F)
			.downfall(0.8F)
			.specialEffects(
				isPaleGarden
					? new BiomeSpecialEffects.Builder()
						.waterColor(7768221)
						.waterFogColor(5597568)
						.fogColor(8484720)
						.skyColor(12171705)
						.grassColorOverride(7832178)
						.foliageColorOverride(8883574)
						.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
						.silenceAllBackgroundMusic()
						.build()
					: new BiomeSpecialEffects.Builder()
						.waterColor(4159204)
						.waterFogColor(329011)
						.fogColor(12638463)
						.skyColor(calculateSkyColor(0.7F))
						.grassColorModifier(BiomeSpecialEffects.GrassColorModifier.DARK_FOREST)
						.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
						.backgroundMusic(Musics.createGameMusic(SoundEvents.MUSIC_BIOME_FOREST))
						.build()
			)
			.mobSpawnSettings(builder.build())
			.generationSettings(builder2.build())
			.build();
	}

	public static Biome swamp(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.farmAnimals(builder);
		BiomeDefaultFeatures.commonSpawns(builder, 70);
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.SLIME, 1, 1, 1));
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.BOGGED, 30, 4, 4));
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.FROG, 10, 2, 5));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		BiomeDefaultFeatures.addFossilDecoration(builder2);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addSwampClayDisk(builder2);
		BiomeDefaultFeatures.addSwampVegetation(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addSwampExtraVegetation(builder2);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.SEAGRASS_SWAMP);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_SWAMP);
		return new Biome.BiomeBuilder()
			.hasPrecipitation(true)
			.temperature(0.8F)
			.downfall(0.9F)
			.specialEffects(
				new BiomeSpecialEffects.Builder()
					.waterColor(6388580)
					.waterFogColor(2302743)
					.fogColor(12638463)
					.skyColor(calculateSkyColor(0.8F))
					.foliageColorOverride(6975545)
					.grassColorModifier(BiomeSpecialEffects.GrassColorModifier.SWAMP)
					.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
					.backgroundMusic(music)
					.build()
			)
			.mobSpawnSettings(builder.build())
			.generationSettings(builder2.build())
			.build();
	}

	public static Biome mangroveSwamp(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.commonSpawns(builder, 70);
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.SLIME, 1, 1, 1));
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.BOGGED, 30, 4, 4));
		builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.FROG, 10, 2, 5));
		builder.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.TROPICAL_FISH, 25, 8, 8));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		BiomeDefaultFeatures.addFossilDecoration(builder2);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addMangroveSwampDisks(builder2);
		BiomeDefaultFeatures.addMangroveSwampVegetation(builder2);
		builder2.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.SEAGRASS_SWAMP);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_SWAMP);
		return new Biome.BiomeBuilder()
			.hasPrecipitation(true)
			.temperature(0.8F)
			.downfall(0.9F)
			.specialEffects(
				new BiomeSpecialEffects.Builder()
					.waterColor(3832426)
					.waterFogColor(5077600)
					.fogColor(12638463)
					.skyColor(calculateSkyColor(0.8F))
					.foliageColorOverride(9285927)
					.grassColorModifier(BiomeSpecialEffects.GrassColorModifier.SWAMP)
					.ambientMoodSound(AmbientMoodSettings.LEGACY_CAVE_SETTINGS)
					.backgroundMusic(music)
					.build()
			)
			.mobSpawnSettings(builder.build())
			.generationSettings(builder2.build())
			.build();
	}

	public static Biome river(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isCold) {
		Builder builder = new Builder()
			.addSpawn(MobCategory.WATER_CREATURE, new SpawnerData(EntityType.SQUID, 2, 1, 4))
			.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.SALMON, 5, 1, 5));
		BiomeDefaultFeatures.commonSpawns(builder);
		builder.addSpawn(MobCategory.MONSTER, new SpawnerData(EntityType.DROWNED, isCold ? 1 : 100, 1, 1));
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addWaterTrees(builder2);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addDefaultGrass(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		if (!isCold) {
			builder2.addFeature(Decoration.VEGETAL_DECORATION, AquaticPlacements.SEAGRASS_RIVER);
		}

		float f = isCold ? 0.0F : 0.5F;
		return biome(true, f, 0.5F, isCold ? 3750089 : 4159204, 329011, null, null, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome beach(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isCold, boolean isStony) {
		Builder builder = new Builder();
		boolean bl = !isStony && !isCold;
		if (bl) {
			builder.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.TURTLE, 5, 2, 5));
		}

		BiomeDefaultFeatures.commonSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addDefaultFlowers(builder2);
		BiomeDefaultFeatures.addDefaultGrass(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		float f;
		if (isCold) {
			f = 0.05F;
		} else if (isStony) {
			f = 0.2F;
		} else {
			f = 0.8F;
		}

		return biome(true, f, bl ? 0.4F : 0.3F, isCold ? 4020182 : 4159204, 329011, null, null, builder, builder2, NORMAL_MUSIC);
	}

	public static Biome theVoid(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		builder.addFeature(Decoration.TOP_LAYER_MODIFICATION, MiscOverworldPlacements.VOID_START_PLATFORM);
		return biome(false, 0.5F, 0.5F, new Builder(), builder, NORMAL_MUSIC);
	}

	public static Biome meadowOrCherryGrove(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers, boolean isCherryGrove) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(isCherryGrove ? EntityType.PIG : EntityType.DONKEY, 1, 1, 2))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 2, 2, 6))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.SHEEP, 2, 2, 4));
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addPlainGrass(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		if (isCherryGrove) {
			BiomeDefaultFeatures.addCherryGroveVegetation(builder);
		} else {
			BiomeDefaultFeatures.addMeadowVegetation(builder);
		}

		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(isCherryGrove ? SoundEvents.MUSIC_BIOME_CHERRY_GROVE : SoundEvents.MUSIC_BIOME_MEADOW);
		return isCherryGrove
			? biome(true, 0.5F, 0.8F, 6141935, 6141935, 11983713, 11983713, builder2, builder, music)
			: biome(true, 0.5F, 0.8F, 937679, 329011, null, null, builder2, builder, music);
	}

	public static Biome frozenPeaks(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.GOAT, 5, 1, 3));
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addFrozenSprings(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_FROZEN_PEAKS);
		return biome(true, -0.7F, 0.9F, builder2, builder, music);
	}

	public static Biome jaggedPeaks(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.GOAT, 5, 1, 3));
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addFrozenSprings(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_JAGGED_PEAKS);
		return biome(true, -0.7F, 0.9F, builder2, builder, music);
	}

	public static Biome stonyPeaks(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_STONY_PEAKS);
		return biome(true, 1.0F, 0.3F, builder2, builder, music);
	}

	public static Biome snowySlopes(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 4, 2, 3))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.GOAT, 5, 1, 3));
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addFrozenSprings(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_SNOWY_SLOPES);
		return biome(true, -0.3F, 0.9F, builder2, builder, music);
	}

	public static Biome grove(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		Builder builder2 = new Builder();
		builder2.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.WOLF, 1, 1, 1))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.RABBIT, 8, 2, 3))
			.addSpawn(MobCategory.CREATURE, new SpawnerData(EntityType.FOX, 4, 2, 4));
		BiomeDefaultFeatures.commonSpawns(builder2);
		globalOverworldGeneration(builder);
		BiomeDefaultFeatures.addFrozenSprings(builder);
		BiomeDefaultFeatures.addDefaultOres(builder);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder);
		BiomeDefaultFeatures.addGroveTrees(builder);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder);
		BiomeDefaultFeatures.addExtraEmeralds(builder);
		BiomeDefaultFeatures.addInfestedStone(builder);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_GROVE);
		return biome(true, -0.2F, 0.8F, builder2, builder, music);
	}

	public static Biome lushCaves(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		builder.addSpawn(MobCategory.AXOLOTLS, new SpawnerData(EntityType.AXOLOTL, 10, 4, 6));
		builder.addSpawn(MobCategory.WATER_AMBIENT, new SpawnerData(EntityType.TROPICAL_FISH, 25, 8, 8));
		BiomeDefaultFeatures.commonSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addPlainGrass(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addLushCavesSpecialOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addLushCavesVegetationFeatures(builder2);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_LUSH_CAVES);
		return biome(true, 0.5F, 0.5F, builder, builder2, music);
	}

	public static Biome dripstoneCaves(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		BiomeDefaultFeatures.dripstoneCavesSpawns(builder);
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		globalOverworldGeneration(builder2);
		BiomeDefaultFeatures.addPlainGrass(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2, true);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addPlainVegetation(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		BiomeDefaultFeatures.addDripstone(builder2);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DRIPSTONE_CAVES);
		return biome(true, 0.8F, 0.4F, builder, builder2, music);
	}

	public static Biome deepDark(HolderGetter<PlacedFeature> placedFeatures, HolderGetter<ConfiguredWorldCarver<?>> worldCarvers) {
		Builder builder = new Builder();
		net.minecraft.world.level.biome.BiomeGenerationSettings.Builder builder2 = new net.minecraft.world.level.biome.BiomeGenerationSettings.Builder(
			placedFeatures, worldCarvers
		);
		builder2.addCarver(Carvers.CAVE);
		builder2.addCarver(Carvers.CAVE_EXTRA_UNDERGROUND);
		builder2.addCarver(Carvers.CANYON);
		BiomeDefaultFeatures.addDefaultCrystalFormations(builder2);
		BiomeDefaultFeatures.addDefaultMonsterRoom(builder2);
		BiomeDefaultFeatures.addDefaultUndergroundVariety(builder2);
		BiomeDefaultFeatures.addSurfaceFreezing(builder2);
		BiomeDefaultFeatures.addPlainGrass(builder2);
		BiomeDefaultFeatures.addDefaultOres(builder2);
		BiomeDefaultFeatures.addDefaultSoftDisks(builder2);
		BiomeDefaultFeatures.addPlainVegetation(builder2);
		BiomeDefaultFeatures.addDefaultMushrooms(builder2);
		BiomeDefaultFeatures.addDefaultExtraVegetation(builder2);
		BiomeDefaultFeatures.addSculk(builder2);
		Music music = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DEEP_DARK);
		return biome(true, 0.8F, 0.4F, builder, builder2, music);
	}
}
