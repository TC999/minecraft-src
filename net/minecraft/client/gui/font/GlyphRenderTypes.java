package net.minecraft.client.gui.font;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public record GlyphRenderTypes(RenderType normal, RenderType seeThrough, RenderType polygonOffset, RenderPipeline guiPipeline) {
	public static GlyphRenderTypes createForIntensityTexture(ResourceLocation id) {
		return new GlyphRenderTypes(
			RenderType.textIntensity(id), RenderType.textIntensitySeeThrough(id), RenderType.textIntensityPolygonOffset(id), RenderPipelines.TEXT_INTENSITY
		);
	}

	public static GlyphRenderTypes createForColorTexture(ResourceLocation id) {
		return new GlyphRenderTypes(RenderType.text(id), RenderType.textSeeThrough(id), RenderType.textPolygonOffset(id), RenderPipelines.TEXT);
	}

	public RenderType select(Font.DisplayMode displayMode) {
		return switch (displayMode) {
			case NORMAL -> this.normal;
			case SEE_THROUGH -> this.seeThrough;
			case POLYGON_OFFSET -> this.polygonOffset;
		};
	}
}
