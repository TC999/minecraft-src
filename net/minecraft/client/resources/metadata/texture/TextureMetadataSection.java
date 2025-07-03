package net.minecraft.client.resources.metadata.texture;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class TextureMetadataSection {
	public static final TextureMetadataSectionSerializer SERIALIZER = new TextureMetadataSectionSerializer();
	public static final boolean DEFAULT_BLUR = false;
	public static final boolean DEFAULT_CLAMP = false;
	private final boolean blur;
	private final boolean clamp;

	public TextureMetadataSection(boolean blur, boolean clamp) {
		this.blur = blur;
		this.clamp = clamp;
	}

	public boolean isBlur() {
		return this.blur;
	}

	public boolean isClamp() {
		return this.clamp;
	}
}
