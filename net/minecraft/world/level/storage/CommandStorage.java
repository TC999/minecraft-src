package net.minecraft.world.level.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

public class CommandStorage {
	private static final String ID_PREFIX = "command_storage_";
	private final Map<String, CommandStorage.Container> namespaces = new HashMap();
	private final DimensionDataStorage storage;

	public CommandStorage(DimensionDataStorage storage) {
		this.storage = storage;
	}

	public CompoundTag get(ResourceLocation id) {
		CommandStorage.Container container = this.getContainer(id.getNamespace());
		return container != null ? container.get(id.getPath()) : new CompoundTag();
	}

	@Nullable
	private CommandStorage.Container getContainer(String namespace) {
		CommandStorage.Container container = (CommandStorage.Container)this.namespaces.get(namespace);
		if (container != null) {
			return container;
		} else {
			CommandStorage.Container container2 = this.storage.get(CommandStorage.Container.type(namespace));
			if (container2 != null) {
				this.namespaces.put(namespace, container2);
			}

			return container2;
		}
	}

	private CommandStorage.Container getOrCreateContainer(String namespace) {
		CommandStorage.Container container = (CommandStorage.Container)this.namespaces.get(namespace);
		if (container != null) {
			return container;
		} else {
			CommandStorage.Container container2 = this.storage.computeIfAbsent(CommandStorage.Container.type(namespace));
			this.namespaces.put(namespace, container2);
			return container2;
		}
	}

	public void set(ResourceLocation id, CompoundTag nbt) {
		this.getOrCreateContainer(id.getNamespace()).put(id.getPath(), nbt);
	}

	public Stream<ResourceLocation> keys() {
		return this.namespaces.entrySet().stream().flatMap(entry -> ((CommandStorage.Container)entry.getValue()).getKeys((String)entry.getKey()));
	}

	static String createId(String namespace) {
		return "command_storage_" + namespace;
	}

	static class Container extends SavedData {
		public static final Codec<CommandStorage.Container> CODEC = RecordCodecBuilder.create(
			instance -> instance.group(
					Codec.unboundedMap(ExtraCodecs.RESOURCE_PATH_CODEC, CompoundTag.CODEC).fieldOf("contents").forGetter(container -> container.storage)
				)
				.apply(instance, CommandStorage.Container::new)
		);
		private final Map<String, CompoundTag> storage;

		private Container(Map<String, CompoundTag> storage) {
			this.storage = new HashMap(storage);
		}

		private Container() {
			this(new HashMap());
		}

		public static SavedDataType<CommandStorage.Container> type(String namespace) {
			return new SavedDataType<>(CommandStorage.createId(namespace), CommandStorage.Container::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
		}

		public CompoundTag get(String id) {
			CompoundTag compoundTag = (CompoundTag)this.storage.get(id);
			return compoundTag != null ? compoundTag : new CompoundTag();
		}

		public void put(String id, CompoundTag nbt) {
			if (nbt.isEmpty()) {
				this.storage.remove(id);
			} else {
				this.storage.put(id, nbt);
			}

			this.setDirty();
		}

		public Stream<ResourceLocation> getKeys(String namespace) {
			return this.storage.keySet().stream().map(string2 -> ResourceLocation.fromNamespaceAndPath(namespace, string2));
		}
	}
}
