package net.minecraft.client.renderer.entity.state;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.Display.ItemDisplay.ItemRenderState;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class ItemDisplayEntityRenderState extends DisplayEntityRenderState {
	@Nullable
	public ItemRenderState itemRenderState;
	@Nullable
	public BakedModel itemModel;

	@Override
	public boolean hasSubState() {
		return this.itemRenderState != null && this.itemModel != null;
	}
}
