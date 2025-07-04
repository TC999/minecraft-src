package net.minecraft.client.renderer.item.properties.select;

import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public record ContextDimension() implements SelectItemModelProperty<ResourceKey<Level>> {
	public static final SelectItemModelProperty.Type<ContextDimension, ResourceKey<Level>> TYPE = SelectItemModelProperty.Type.create(
		MapCodec.unit(new ContextDimension()), ResourceKey.codec(Registries.DIMENSION)
	);

	@Nullable
	public ResourceKey<Level> get(
		ItemStack itemStack, @Nullable ClientLevel clientLevel, @Nullable LivingEntity livingEntity, int i, ItemDisplayContext itemDisplayContext
	) {
		return clientLevel != null ? clientLevel.dimension() : null;
	}

	@Override
	public SelectItemModelProperty.Type<ContextDimension, ResourceKey<Level>> type() {
		return TYPE;
	}
}
