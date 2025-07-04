package net.minecraft.world.level.storage;

import com.google.common.collect.Iterables;
import com.mojang.datafixers.DataFixer;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.FastBufferedInputStream;
import net.minecraft.util.Mth;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public class DimensionDataStorage implements AutoCloseable {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Map<String, Optional<SavedData>> cache = new HashMap();
	private final DataFixer fixerUpper;
	private final Provider registries;
	private final Path dataFolder;
	private CompletableFuture<?> pendingWriteFuture = CompletableFuture.completedFuture(null);

	public DimensionDataStorage(Path dataFolder, DataFixer fixerUpper, Provider registries) {
		this.fixerUpper = fixerUpper;
		this.dataFolder = dataFolder;
		this.registries = registries;
	}

	private Path getDataFile(String filename) {
		return this.dataFolder.resolve(filename + ".dat");
	}

	public <T extends SavedData> T computeIfAbsent(Factory<T> factory, String name) {
		T savedData = this.get(factory, name);
		if (savedData != null) {
			return savedData;
		} else {
			T savedData2 = (T)factory.constructor().get();
			this.set(name, savedData2);
			return savedData2;
		}
	}

	@Nullable
	public <T extends SavedData> T get(Factory<T> factory, String name) {
		Optional<SavedData> optional = (Optional<SavedData>)this.cache.get(name);
		if (optional == null) {
			optional = Optional.ofNullable(this.readSavedData(factory.deserializer(), factory.type(), name));
			this.cache.put(name, optional);
		}

		return (T)optional.orElse(null);
	}

	@Nullable
	private <T extends SavedData> T readSavedData(BiFunction<CompoundTag, Provider, T> reader, DataFixTypes dataFixType, String filename) {
		try {
			Path path = this.getDataFile(filename);
			if (Files.exists(path, new LinkOption[0])) {
				CompoundTag compoundTag = this.readTagFromDisk(filename, dataFixType, SharedConstants.getCurrentVersion().getDataVersion().getVersion());
				return (T)reader.apply(compoundTag.getCompound("data"), this.registries);
			}
		} catch (Exception var6) {
			LOGGER.error("Error loading saved data: {}", filename, var6);
		}

		return null;
	}

	public void set(String name, SavedData savedData) {
		this.cache.put(name, Optional.of(savedData));
		savedData.setDirty();
	}

	public CompoundTag readTagFromDisk(String filename, DataFixTypes dataFixType, int version) throws IOException {
		InputStream inputStream = Files.newInputStream(this.getDataFile(filename));

		CompoundTag var8;
		try {
			PushbackInputStream pushbackInputStream = new PushbackInputStream(new FastBufferedInputStream(inputStream), 2);

			try {
				CompoundTag compoundTag;
				if (this.isGzip(pushbackInputStream)) {
					compoundTag = NbtIo.readCompressed(pushbackInputStream, NbtAccounter.unlimitedHeap());
				} else {
					DataInputStream dataInputStream = new DataInputStream(pushbackInputStream);

					try {
						compoundTag = NbtIo.read(dataInputStream);
					} catch (Throwable var13) {
						try {
							dataInputStream.close();
						} catch (Throwable var12) {
							var13.addSuppressed(var12);
						}

						throw var13;
					}

					dataInputStream.close();
				}

				int i = NbtUtils.getDataVersion(compoundTag, 1343);
				var8 = dataFixType.update(this.fixerUpper, compoundTag, i, version);
			} catch (Throwable var14) {
				try {
					pushbackInputStream.close();
				} catch (Throwable var11) {
					var14.addSuppressed(var11);
				}

				throw var14;
			}

			pushbackInputStream.close();
		} catch (Throwable var15) {
			if (inputStream != null) {
				try {
					inputStream.close();
				} catch (Throwable var10) {
					var15.addSuppressed(var10);
				}
			}

			throw var15;
		}

		if (inputStream != null) {
			inputStream.close();
		}

		return var8;
	}

	private boolean isGzip(PushbackInputStream inputStream) throws IOException {
		byte[] bs = new byte[2];
		boolean bl = false;
		int i = inputStream.read(bs, 0, 2);
		if (i == 2) {
			int j = (bs[1] & 255) << 8 | bs[0] & 255;
			if (j == 35615) {
				bl = true;
			}
		}

		if (i != 0) {
			inputStream.unread(bs, 0, i);
		}

		return bl;
	}

	public CompletableFuture<?> scheduleSave() {
		Map<Path, CompoundTag> map = this.collectDirtyTagsToSave();
		if (map.isEmpty()) {
			return CompletableFuture.completedFuture(null);
		} else {
			int i = Util.maxAllowedExecutorThreads();
			int j = map.size();
			if (j > i) {
				this.pendingWriteFuture = this.pendingWriteFuture.thenCompose(object -> {
					List<CompletableFuture<?>> list = new ArrayList(i);
					int k = Mth.positiveCeilDiv(j, i);

					for (List<Entry<Path, CompoundTag>> list2 : Iterables.partition(map.entrySet(), k)) {
						list.add(CompletableFuture.runAsync(() -> {
							for (Entry<Path, CompoundTag> entry : list2) {
								tryWrite((Path)entry.getKey(), (CompoundTag)entry.getValue());
							}
						}, Util.ioPool()));
					}

					return CompletableFuture.allOf((CompletableFuture[])list.toArray(CompletableFuture[]::new));
				});
			} else {
				this.pendingWriteFuture = this.pendingWriteFuture
					.thenCompose(
						object -> CompletableFuture.allOf(
							(CompletableFuture[])map.entrySet()
								.stream()
								.map(entry -> CompletableFuture.runAsync(() -> tryWrite((Path)entry.getKey(), (CompoundTag)entry.getValue()), Util.ioPool()))
								.toArray(CompletableFuture[]::new)
						)
					);
			}

			return this.pendingWriteFuture;
		}
	}

	private Map<Path, CompoundTag> collectDirtyTagsToSave() {
		Map<Path, CompoundTag> map = new Object2ObjectArrayMap<>();
		this.cache
			.forEach(
				(string, optional) -> optional.filter(SavedData::isDirty).ifPresent(savedData -> map.put(this.getDataFile(string), savedData.save(this.registries)))
			);
		return map;
	}

	private static void tryWrite(Path path, CompoundTag tag) {
		try {
			NbtIo.writeCompressed(tag, path);
		} catch (IOException var3) {
			LOGGER.error("Could not save data to {}", path.getFileName(), var3);
		}
	}

	public void saveAndJoin() {
		this.scheduleSave().join();
	}

	public void close() {
		this.saveAndJoin();
	}
}
