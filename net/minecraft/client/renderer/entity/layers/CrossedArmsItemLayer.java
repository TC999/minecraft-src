package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerLikeModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HoldingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

@Environment(EnvType.CLIENT)
public class CrossedArmsItemLayer<S extends HoldingEntityRenderState, M extends EntityModel<S> & VillagerLikeModel> extends RenderLayer<S, M> {
	public CrossedArmsItemLayer(RenderLayerParent<S, M> renderer) {
		super(renderer);
	}

	public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, S renderState, float yRot, float xRot) {
		ItemStackRenderState itemStackRenderState = renderState.heldItem;
		if (!itemStackRenderState.isEmpty()) {
			poseStack.pushPose();
			this.applyTranslation(renderState, poseStack);
			itemStackRenderState.render(poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
			poseStack.popPose();
		}
	}

	protected void applyTranslation(S renderState, PoseStack poseStack) {
		this.getParentModel().translateToArms(poseStack);
		poseStack.mulPose(Axis.XP.rotation(0.75F));
		poseStack.scale(1.07F, 1.07F, 1.07F);
		poseStack.translate(0.0F, 0.13F, -0.34F);
		poseStack.mulPose(Axis.XP.rotation((float) Math.PI));
	}
}
