package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.PandaModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.PandaRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public class PandaHoldsItemLayer extends RenderLayer<PandaRenderState, PandaModel> {
	private final ItemRenderer itemRenderer;

	public PandaHoldsItemLayer(RenderLayerParent<PandaRenderState, PandaModel> renderer, ItemRenderer itemRenderer) {
		super(renderer);
		this.itemRenderer = itemRenderer;
	}

	public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, PandaRenderState renderState, float yRot, float xRot) {
		BakedModel bakedModel = renderState.getMainHandItemModel();
		if (bakedModel != null && renderState.isSitting && !renderState.isScared) {
			float f = -0.6F;
			float g = 1.4F;
			if (renderState.isEating) {
				f -= 0.2F * Mth.sin(renderState.ageInTicks * 0.6F) + 0.2F;
				g -= 0.09F * Mth.sin(renderState.ageInTicks * 0.6F);
			}

			poseStack.pushPose();
			poseStack.translate(0.1F, g, f);
			ItemStack itemStack = renderState.getMainHandItem();
			this.itemRenderer.render(itemStack, ItemDisplayContext.GROUND, false, poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY, bakedModel);
			poseStack.popPose();
		}
	}
}
