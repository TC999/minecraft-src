package net.minecraft.client.resources.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

@Environment(EnvType.CLIENT)
public interface SpriteGetter {
	TextureAtlasSprite get(Material material);

	TextureAtlasSprite reportMissingReference(String reference);
}
