package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.LlamaModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.LlamaRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

@Environment(EnvType.CLIENT)
public class LlamaDecorLayer extends RenderLayer<LlamaRenderState, LlamaModel> {
	private final LlamaModel adultModel;
	private final LlamaModel babyModel;
	private final EquipmentLayerRenderer equipmentRenderer;

	public LlamaDecorLayer(RenderLayerParent<LlamaRenderState, LlamaModel> renderer, EntityModelSet models, EquipmentLayerRenderer equipmentRenderer) {
		super(renderer);
		this.equipmentRenderer = equipmentRenderer;
		this.adultModel = new LlamaModel(models.bakeLayer(ModelLayers.LLAMA_DECOR));
		this.babyModel = new LlamaModel(models.bakeLayer(ModelLayers.LLAMA_BABY_DECOR));
	}

	public void render(PoseStack poseStack, MultiBufferSource multiBufferSource, int i, LlamaRenderState llamaRenderState, float f, float g) {
		ItemStack itemStack = llamaRenderState.bodyItem;
		Equippable equippable = itemStack.get(DataComponents.EQUIPPABLE);
		if (equippable != null && equippable.assetId().isPresent()) {
			this.renderEquipment(poseStack, multiBufferSource, llamaRenderState, itemStack, (ResourceKey<EquipmentAsset>)equippable.assetId().get(), i);
		} else if (llamaRenderState.isTraderLlama) {
			this.renderEquipment(poseStack, multiBufferSource, llamaRenderState, ItemStack.EMPTY, EquipmentAssets.TRADER_LLAMA, i);
		}
	}

	private void renderEquipment(
		PoseStack poseStack,
		MultiBufferSource bufferSource,
		LlamaRenderState renderState,
		ItemStack stack,
		ResourceKey<EquipmentAsset> equipmentAsset,
		int packedLight
	) {
		LlamaModel llamaModel = renderState.isBaby ? this.babyModel : this.adultModel;
		llamaModel.setupAnim(renderState);
		this.equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.LLAMA_BODY, equipmentAsset, llamaModel, stack, poseStack, bufferSource, packedLight);
	}
}
