package net.minecraft.core;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface DefaultedRegistry<T> extends Registry<T> {
	@NotNull
	@Override
	ResourceLocation getKey(T value);

	@NotNull
	@Override
	T get(@Nullable ResourceLocation name);

	@NotNull
	@Override
	T byId(int id);

	ResourceLocation getDefaultKey();
}
