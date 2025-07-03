package net.minecraft.client.gui.font.providers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.font.providers.BitmapProvider.Definition;
import net.minecraft.util.StringRepresentable;

@Environment(EnvType.CLIENT)
public enum GlyphProviderType implements StringRepresentable {
	BITMAP("bitmap", Definition.CODEC),
	TTF("ttf", TrueTypeGlyphProviderDefinition.CODEC),
	SPACE("space", com.mojang.blaze3d.font.SpaceProvider.Definition.CODEC),
	UNIHEX("unihex", net.minecraft.client.gui.font.providers.UnihexProvider.Definition.CODEC),
	REFERENCE("reference", ProviderReferenceDefinition.CODEC);

	public static final Codec<GlyphProviderType> CODEC = StringRepresentable.fromEnum(GlyphProviderType::values);
	private final String name;
	private final MapCodec<? extends GlyphProviderDefinition> codec;

	private GlyphProviderType(final String name, final MapCodec<? extends GlyphProviderDefinition> codec) {
		this.name = name;
		this.codec = codec;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}

	public MapCodec<? extends GlyphProviderDefinition> mapCodec() {
		return this.codec;
	}
}
