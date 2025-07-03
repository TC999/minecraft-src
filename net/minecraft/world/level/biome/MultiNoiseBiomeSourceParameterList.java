package net.minecraft.world.level.biome;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableList.Builder;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Climate.ParameterList;
import net.minecraft.world.level.biome.Climate.ParameterPoint;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset.1;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset.2;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset.3;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset.SourceProvider;
import net.minecraft.world.level.biome.OverworldBiomeBuilder.Modifier;

public class MultiNoiseBiomeSourceParameterList {
	public static final Codec<MultiNoiseBiomeSourceParameterList> DIRECT_CODEC = RecordCodecBuilder.create(
		instance -> instance.group(
				MultiNoiseBiomeSourceParameterList.Preset.CODEC
					.fieldOf("preset")
					.forGetter(multiNoiseBiomeSourceParameterList -> multiNoiseBiomeSourceParameterList.preset),
				RegistryOps.retrieveGetter(Registries.BIOME)
			)
			.apply(instance, MultiNoiseBiomeSourceParameterList::new)
	);
	public static final Codec<Holder<MultiNoiseBiomeSourceParameterList>> CODEC = RegistryFileCodec.create(
		Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST, DIRECT_CODEC
	);
	private final MultiNoiseBiomeSourceParameterList.Preset preset;
	private final ParameterList<Holder<Biome>> parameters;

	public MultiNoiseBiomeSourceParameterList(MultiNoiseBiomeSourceParameterList.Preset preset, HolderGetter<Biome> biomes) {
		this.preset = preset;
		this.parameters = preset.provider.apply(biomes::getOrThrow);
	}

	public ParameterList<Holder<Biome>> parameters() {
		return this.parameters;
	}

	public static Map<MultiNoiseBiomeSourceParameterList.Preset, ParameterList<ResourceKey<Biome>>> knownPresets() {
		return (Map<MultiNoiseBiomeSourceParameterList.Preset, ParameterList<ResourceKey<Biome>>>)MultiNoiseBiomeSourceParameterList.Preset.BY_NAME
			.values()
			.stream()
			.collect(Collectors.toMap(preset -> preset, preset -> preset.provider().apply(resourceKey -> resourceKey)));
	}

	public record Preset(ResourceLocation id, SourceProvider provider) {
		public static final MultiNoiseBiomeSourceParameterList.Preset NETHER = new MultiNoiseBiomeSourceParameterList.Preset(
			ResourceLocation.withDefaultNamespace("nether"), new 1()
		);
		public static final MultiNoiseBiomeSourceParameterList.Preset OVERWORLD = new MultiNoiseBiomeSourceParameterList.Preset(
			ResourceLocation.withDefaultNamespace("overworld"), new 2()
		);
		public static final MultiNoiseBiomeSourceParameterList.Preset OVERWORLD_WINTER_DROP = new MultiNoiseBiomeSourceParameterList.Preset(
			ResourceLocation.withDefaultNamespace("overworld_winter_drop"), new 3()
		);
		static final Map<ResourceLocation, MultiNoiseBiomeSourceParameterList.Preset> BY_NAME = (Map<ResourceLocation, MultiNoiseBiomeSourceParameterList.Preset>)Stream.of(
				NETHER, OVERWORLD, OVERWORLD_WINTER_DROP
			)
			.collect(Collectors.toMap(MultiNoiseBiomeSourceParameterList.Preset::id, preset -> preset));
		public static final Codec<MultiNoiseBiomeSourceParameterList.Preset> CODEC = ResourceLocation.CODEC
			.flatXmap(
				resourceLocation -> (DataResult)Optional.ofNullable((MultiNoiseBiomeSourceParameterList.Preset)BY_NAME.get(resourceLocation))
					.map(DataResult::success)
					.orElseGet(() -> DataResult.error(() -> "Unknown preset: " + resourceLocation)),
				preset -> DataResult.success(preset.id)
			);

		static <T> ParameterList<T> generateOverworldBiomes(Function<ResourceKey<Biome>, T> valueGetter, Modifier modifier) {
			Builder<Pair<ParameterPoint, T>> builder = ImmutableList.builder();
			new OverworldBiomeBuilder(modifier).addBiomes(pair -> builder.add(pair.mapSecond(valueGetter)));
			return new ParameterList<>(builder.build());
		}

		public Stream<ResourceKey<Biome>> usedBiomes() {
			return this.provider.apply(resourceKey -> resourceKey).values().stream().map(Pair::getSecond).distinct();
		}
	}
}
