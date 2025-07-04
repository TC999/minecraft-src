package net.minecraft.client.renderer.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public record ClientItem(ItemModel.Unbaked model, ClientItem.Properties properties) {
	public static final Codec<ClientItem> CODEC = RecordCodecBuilder.create(
		instance -> instance.group(ItemModels.CODEC.fieldOf("model").forGetter(ClientItem::model), ClientItem.Properties.MAP_CODEC.forGetter(ClientItem::properties))
			.apply(instance, ClientItem::new)
	);

	@Environment(EnvType.CLIENT)
	public record Properties(boolean handAnimationOnSwap) {
		public static final ClientItem.Properties DEFAULT = new ClientItem.Properties(true);
		public static final MapCodec<ClientItem.Properties> MAP_CODEC = RecordCodecBuilder.mapCodec(
			instance -> instance.group(Codec.BOOL.optionalFieldOf("hand_animation_on_swap", true).forGetter(ClientItem.Properties::handAnimationOnSwap))
				.apply(instance, ClientItem.Properties::new)
		);
	}
}
