package net.minecraft.client.renderer.special;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class BannerSpecialRenderer implements SpecialModelRenderer<BannerPatternLayers> {
	private final BannerRenderer bannerRenderer;
	private final DyeColor baseColor;

	public BannerSpecialRenderer(DyeColor baseColor, BannerRenderer bannerRenderer) {
		this.bannerRenderer = bannerRenderer;
		this.baseColor = baseColor;
	}

	@Nullable
	public BannerPatternLayers extractArgument(ItemStack stack) {
		return stack.get(DataComponents.BANNER_PATTERNS);
	}

	public void render(
		@Nullable BannerPatternLayers patterns,
		ItemDisplayContext displayContext,
		PoseStack poseStack,
		MultiBufferSource bufferSource,
		int packedLight,
		int packedOverlay,
		boolean hasFoilType
	) {
		this.bannerRenderer
			.renderInHand(
				poseStack, bufferSource, packedLight, packedOverlay, this.baseColor, (BannerPatternLayers)Objects.requireNonNullElse(patterns, BannerPatternLayers.EMPTY)
			);
	}

	@Override
	public void getExtents(Set<Vector3f> output) {
		this.bannerRenderer.getExtents(output);
	}

	@Environment(EnvType.CLIENT)
	public record Unbaked(DyeColor baseColor) implements SpecialModelRenderer.Unbaked {
		public static final MapCodec<BannerSpecialRenderer.Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
			instance -> instance.group(DyeColor.CODEC.fieldOf("color").forGetter(BannerSpecialRenderer.Unbaked::baseColor))
				.apply(instance, BannerSpecialRenderer.Unbaked::new)
		);

		@Override
		public MapCodec<BannerSpecialRenderer.Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public SpecialModelRenderer<?> bake(EntityModelSet modelSet) {
			return new BannerSpecialRenderer(this.baseColor, new BannerRenderer(modelSet));
		}
	}
}
