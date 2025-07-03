package net.minecraft.client.resources.model;

import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public interface UnbakedModel {
	void resolveDependencies(UnbakedModel.Resolver resolver);

	BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state);

	@Environment(EnvType.CLIENT)
	public interface Resolver {
		UnbakedModel resolve(ResourceLocation resourceLocation);
	}
}
