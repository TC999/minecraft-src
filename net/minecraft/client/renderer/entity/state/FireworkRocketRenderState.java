package net.minecraft.client.renderer.entity.state;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class FireworkRocketRenderState extends EntityRenderState {
	public boolean isShotAtAngle;
	@Nullable
	public BakedModel itemModel;
	public ItemStack item = ItemStack.EMPTY;
}
