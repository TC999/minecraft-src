package net.minecraft.client.renderer.block.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.world.level.block.state.BlockState;

@Environment(EnvType.CLIENT)
public interface UnbakedBlockStateModel extends ResolvableModel {
	BakedModel bake(ModelBaker baker);

	Object visualEqualityGroup(BlockState state);
}
