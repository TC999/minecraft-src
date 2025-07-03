package net.minecraft.tags;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.DependencySorter;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class TagLoader<T> {
	private static final Logger LOGGER = LogUtils.getLogger();
	final TagLoader.ElementLookup<T> elementLookup;
	private final String directory;

	public TagLoader(TagLoader.ElementLookup<T> elementLookup, String directory) {
		this.elementLookup = elementLookup;
		this.directory = directory;
	}

	public Map<ResourceLocation, List<TagLoader.EntryWithSource>> load(ResourceManager resourceManager) {
		Map<ResourceLocation, List<TagLoader.EntryWithSource>> map = new HashMap();
		FileToIdConverter fileToIdConverter = FileToIdConverter.json(this.directory);

		for (Entry<ResourceLocation, List<Resource>> entry : fileToIdConverter.listMatchingResourceStacks(resourceManager).entrySet()) {
			ResourceLocation resourceLocation = (ResourceLocation)entry.getKey();
			ResourceLocation resourceLocation2 = fileToIdConverter.fileToId(resourceLocation);

			for (Resource resource : (List)entry.getValue()) {
				try {
					Reader reader = resource.openAsReader();

					try {
						JsonElement jsonElement = JsonParser.parseReader(reader);
						List<TagLoader.EntryWithSource> list = (List<TagLoader.EntryWithSource>)map.computeIfAbsent(resourceLocation2, resourceLocationx -> new ArrayList());
						TagFile tagFile = TagFile.CODEC.parse(new Dynamic<>(JsonOps.INSTANCE, jsonElement)).getOrThrow();
						if (tagFile.replace()) {
							list.clear();
						}

						String string = resource.sourcePackId();
						tagFile.entries().forEach(tagEntry -> list.add(new TagLoader.EntryWithSource(tagEntry, string)));
					} catch (Throwable var16) {
						if (reader != null) {
							try {
								reader.close();
							} catch (Throwable var15) {
								var16.addSuppressed(var15);
							}
						}

						throw var16;
					}

					if (reader != null) {
						reader.close();
					}
				} catch (Exception var17) {
					LOGGER.error("Couldn't read tag list {} from {} in data pack {}", resourceLocation2, resourceLocation, resource.sourcePackId(), var17);
				}
			}
		}

		return map;
	}

	private Either<List<TagLoader.EntryWithSource>, List<T>> tryBuildTag(TagEntry.Lookup<T> lookup, List<TagLoader.EntryWithSource> entries) {
		SequencedSet<T> sequencedSet = new LinkedHashSet();
		List<TagLoader.EntryWithSource> list = new ArrayList();

		for (TagLoader.EntryWithSource entryWithSource : entries) {
			if (!entryWithSource.entry().build(lookup, sequencedSet::add)) {
				list.add(entryWithSource);
			}
		}

		return list.isEmpty() ? Either.right(List.copyOf(sequencedSet)) : Either.left(list);
	}

	public Map<ResourceLocation, List<T>> build(Map<ResourceLocation, List<TagLoader.EntryWithSource>> builders) {
		final Map<ResourceLocation, List<T>> map = new HashMap();
		TagEntry.Lookup<T> lookup = new TagEntry.Lookup<T>() {
			@Nullable
			@Override
			public T element(ResourceLocation id, boolean required) {
				return (T)TagLoader.this.elementLookup.get(id, required).orElse(null);
			}

			@Nullable
			@Override
			public Collection<T> tag(ResourceLocation id) {
				return (Collection<T>)map.get(id);
			}
		};
		DependencySorter<ResourceLocation, TagLoader.SortingEntry> dependencySorter = new DependencySorter<>();
		builders.forEach((resourceLocation, list) -> dependencySorter.addEntry(resourceLocation, new TagLoader.SortingEntry(list)));
		dependencySorter.orderByDependencies(
			(resourceLocation, sortingEntry) -> this.tryBuildTag(lookup, sortingEntry.entries)
				.ifLeft(
					list -> LOGGER.error(
						"Couldn't load tag {} as it is missing following references: {}",
						resourceLocation,
						list.stream().map(Objects::toString).collect(Collectors.joining(", "))
					)
				)
				.ifRight(list -> map.put(resourceLocation, list))
		);
		return map;
	}

	public static <T> void loadTagsFromNetwork(TagNetworkSerialization.NetworkPayload payload, WritableRegistry<T> registry) {
		payload.resolve(registry).tags.forEach(registry::bindTag);
	}

	public static List<Registry.PendingTags<?>> loadTagsForExistingRegistries(ResourceManager resourceManager, RegistryAccess registryAccess) {
		return (List<Registry.PendingTags<?>>)registryAccess.registries()
			.map(registryEntry -> loadPendingTags(resourceManager, registryEntry.value()))
			.flatMap(Optional::stream)
			.collect(Collectors.toUnmodifiableList());
	}

	public static <T> void loadTagsForRegistry(ResourceManager resourceManager, WritableRegistry<T> registry) {
		ResourceKey<? extends Registry<T>> resourceKey = registry.key();
		TagLoader<Holder<T>> tagLoader = new TagLoader<>(TagLoader.ElementLookup.fromWritableRegistry(registry), Registries.tagsDirPath(resourceKey));
		tagLoader.build(tagLoader.load(resourceManager)).forEach((resourceLocation, list) -> registry.bindTag(TagKey.create(resourceKey, resourceLocation), list));
	}

	private static <T> Map<TagKey<T>, List<Holder<T>>> wrapTags(ResourceKey<? extends Registry<T>> registryKey, Map<ResourceLocation, List<Holder<T>>> tags) {
		return (Map<TagKey<T>, List<Holder<T>>>)tags.entrySet()
			.stream()
			.collect(Collectors.toUnmodifiableMap(entry -> TagKey.create(registryKey, (ResourceLocation)entry.getKey()), Entry::getValue));
	}

	private static <T> Optional<Registry.PendingTags<T>> loadPendingTags(ResourceManager resourceManager, Registry<T> registry) {
		ResourceKey<? extends Registry<T>> resourceKey = registry.key();
		TagLoader<Holder<T>> tagLoader = new TagLoader<>(
			(TagLoader.ElementLookup<Holder<T>>)TagLoader.ElementLookup.fromFrozenRegistry(registry), Registries.tagsDirPath(resourceKey)
		);
		TagLoader.LoadResult<T> loadResult = new TagLoader.LoadResult<>(resourceKey, wrapTags(registry.key(), tagLoader.build(tagLoader.load(resourceManager))));
		return loadResult.tags().isEmpty() ? Optional.empty() : Optional.of(registry.prepareTagReload(loadResult));
	}

	public static List<HolderLookup.RegistryLookup<?>> buildUpdatedLookups(RegistryAccess.Frozen registry, List<Registry.PendingTags<?>> tags) {
		List<HolderLookup.RegistryLookup<?>> list = new ArrayList();
		registry.registries().forEach(registryEntry -> {
			Registry.PendingTags<?> pendingTags = findTagsForRegistry(tags, registryEntry.key());
			list.add(pendingTags != null ? pendingTags.lookup() : registryEntry.value());
		});
		return list;
	}

	@Nullable
	private static Registry.PendingTags<?> findTagsForRegistry(List<Registry.PendingTags<?>> tags, ResourceKey<? extends Registry<?>> registryKey) {
		for (Registry.PendingTags<?> pendingTags : tags) {
			if (pendingTags.key() == registryKey) {
				return pendingTags;
			}
		}

		return null;
	}

	public interface ElementLookup<T> {
		Optional<? extends T> get(ResourceLocation resourceLocation, boolean bl);

		static <T> TagLoader.ElementLookup<? extends Holder<T>> fromFrozenRegistry(Registry<T> registry) {
			return (resourceLocation, bl) -> registry.get(resourceLocation);
		}

		static <T> TagLoader.ElementLookup<Holder<T>> fromWritableRegistry(WritableRegistry<T> registry) {
			HolderGetter<T> holderGetter = registry.createRegistrationLookup();
			return (resourceLocation, bl) -> ((HolderGetter<T>)(bl ? holderGetter : registry)).get(ResourceKey.create(registry.key(), resourceLocation));
		}
	}

	public record EntryWithSource(TagEntry entry, String source) {

		public String toString() {
			return this.entry + " (from " + this.source + ")";
		}
	}

	public record LoadResult<T>(ResourceKey<? extends Registry<T>> key, Map<TagKey<T>, List<Holder<T>>> tags) {
	}

	record SortingEntry(List<TagLoader.EntryWithSource> entries) implements net.minecraft.util.DependencySorter.Entry<ResourceLocation> {

		@Override
		public void visitRequiredDependencies(Consumer<ResourceLocation> visitor) {
			this.entries.forEach(entryWithSource -> entryWithSource.entry.visitRequiredDependencies(visitor));
		}

		@Override
		public void visitOptionalDependencies(Consumer<ResourceLocation> visitor) {
			this.entries.forEach(entryWithSource -> entryWithSource.entry.visitOptionalDependencies(visitor));
		}
	}
}
