package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringDecomposer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class Font {
	private static final float EFFECT_DEPTH = 0.01F;
	private static final Vector3f SHADOW_OFFSET = new Vector3f(0.0F, 0.0F, 0.03F);
	public static final int ALPHA_CUTOFF = 8;
	public final int lineHeight = 9;
	public final RandomSource random = RandomSource.create();
	private final Function<ResourceLocation, FontSet> fonts;
	final boolean filterFishyGlyphs;
	private final StringSplitter splitter;

	public Font(Function<ResourceLocation, FontSet> fonts, boolean filterFishyGlyphs) {
		this.fonts = fonts;
		this.filterFishyGlyphs = filterFishyGlyphs;
		this.splitter = new StringSplitter((i, style) -> this.getFontSet(style.getFont()).getGlyphInfo(i, this.filterFishyGlyphs).getAdvance(style.isBold()));
	}

	FontSet getFontSet(ResourceLocation fontLocation) {
		return (FontSet)this.fonts.apply(fontLocation);
	}

	/**
	 * Apply Unicode Bidirectional Algorithm to string and return a new possibly reordered string for visual rendering.
	 */
	public String bidirectionalShaping(String text) {
		try {
			Bidi bidi = new Bidi(new ArabicShaping(8).shape(text), 127);
			bidi.setReorderingMode(0);
			return bidi.writeReordered(2);
		} catch (ArabicShapingException var3) {
			return text;
		}
	}

	public int drawInBatch(
		String text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords
	) {
		if (this.isBidirectional()) {
			text = this.bidirectionalShaping(text);
		}

		return this.drawInternal(text, x, y, color, dropShadow, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, true);
	}

	public int drawInBatch(
		Component text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords
	) {
		return this.drawInBatch(text, x, y, color, dropShadow, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, true);
	}

	public int drawInBatch(
		Component text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords,
		boolean inverseDepth
	) {
		return this.drawInternal(
			text.getVisualOrderText(), x, y, color, dropShadow, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, inverseDepth
		);
	}

	public int drawInBatch(
		FormattedCharSequence text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords
	) {
		return this.drawInternal(text, x, y, color, dropShadow, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, true);
	}

	public void drawInBatch8xOutline(
		FormattedCharSequence text, float x, float y, int color, int backgroundColor, Matrix4f pose, MultiBufferSource bufferSource, int packedLightCoords
	) {
		int i = adjustColor(backgroundColor);
		Font.StringRenderOutput stringRenderOutput = new Font.StringRenderOutput(bufferSource, 0.0F, 0.0F, i, false, pose, Font.DisplayMode.NORMAL, packedLightCoords);

		for (int j = -1; j <= 1; j++) {
			for (int k = -1; k <= 1; k++) {
				if (j != 0 || k != 0) {
					float[] fs = new float[]{x};
					int l = j;
					int m = k;
					text.accept((lx, style, mx) -> {
						boolean bl = style.isBold();
						FontSet fontSet = this.getFontSet(style.getFont());
						GlyphInfo glyphInfo = fontSet.getGlyphInfo(mx, this.filterFishyGlyphs);
						stringRenderOutput.x = fs[0] + l * glyphInfo.getShadowOffset();
						stringRenderOutput.y = y + m * glyphInfo.getShadowOffset();
						fs[0] += glyphInfo.getAdvance(bl);
						return stringRenderOutput.accept(lx, style.withColor(i), mx);
					});
				}
			}
		}

		stringRenderOutput.renderCharacters();
		Font.StringRenderOutput stringRenderOutput2 = new Font.StringRenderOutput(
			bufferSource, x, y, adjustColor(color), false, pose, Font.DisplayMode.POLYGON_OFFSET, packedLightCoords
		);
		text.accept(stringRenderOutput2);
		stringRenderOutput2.finish(x);
	}

	private static int adjustColor(int color) {
		return (color & -67108864) == 0 ? ARGB.opaque(color) : color;
	}

	private int drawInternal(
		String text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords,
		boolean inverseDepth
	) {
		color = adjustColor(color);
		Matrix4f matrix4f = new Matrix4f(pose);
		if (dropShadow) {
			this.renderText(text, x, y, color, true, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, inverseDepth);
			matrix4f.translate(SHADOW_OFFSET);
		}

		x = this.renderText(text, x, y, color, false, matrix4f, bufferSource, displayMode, backgroundColor, packedLightCoords, inverseDepth);
		return (int)x + (dropShadow ? 1 : 0);
	}

	private int drawInternal(
		FormattedCharSequence text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords,
		boolean inverseDepth
	) {
		color = adjustColor(color);
		Matrix4f matrix4f = new Matrix4f(pose);
		if (dropShadow) {
			this.renderText(text, x, y, color, true, pose, bufferSource, displayMode, backgroundColor, packedLightCoords, inverseDepth);
			matrix4f.translate(SHADOW_OFFSET);
		}

		x = this.renderText(text, x, y, color, false, matrix4f, bufferSource, displayMode, backgroundColor, packedLightCoords, inverseDepth);
		return (int)x + (dropShadow ? 1 : 0);
	}

	private float renderText(
		String text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords,
		boolean inverseDepth
	) {
		Font.StringRenderOutput stringRenderOutput = new Font.StringRenderOutput(
			bufferSource, x, y, color, backgroundColor, dropShadow, pose, displayMode, packedLightCoords, inverseDepth
		);
		StringDecomposer.iterateFormatted(text, Style.EMPTY, stringRenderOutput);
		return stringRenderOutput.finish(x);
	}

	private float renderText(
		FormattedCharSequence text,
		float x,
		float y,
		int color,
		boolean dropShadow,
		Matrix4f pose,
		MultiBufferSource bufferSource,
		Font.DisplayMode displayMode,
		int backgroundColor,
		int packedLightCoords,
		boolean inverseDepth
	) {
		Font.StringRenderOutput stringRenderOutput = new Font.StringRenderOutput(
			bufferSource, x, y, color, backgroundColor, dropShadow, pose, displayMode, packedLightCoords, inverseDepth
		);
		text.accept(stringRenderOutput);
		return stringRenderOutput.finish(x);
	}

	/**
	 * Returns the width of this string. Equivalent of FontMetrics.stringWidth(String s).
	 */
	public int width(String text) {
		return Mth.ceil(this.splitter.stringWidth(text));
	}

	public int width(FormattedText text) {
		return Mth.ceil(this.splitter.stringWidth(text));
	}

	public int width(FormattedCharSequence text) {
		return Mth.ceil(this.splitter.stringWidth(text));
	}

	public String plainSubstrByWidth(String text, int maxWidth, boolean tail) {
		return tail ? this.splitter.plainTailByWidth(text, maxWidth, Style.EMPTY) : this.splitter.plainHeadByWidth(text, maxWidth, Style.EMPTY);
	}

	public String plainSubstrByWidth(String text, int maxWidth) {
		return this.splitter.plainHeadByWidth(text, maxWidth, Style.EMPTY);
	}

	public FormattedText substrByWidth(FormattedText text, int maxWidth) {
		return this.splitter.headByWidth(text, maxWidth, Style.EMPTY);
	}

	/**
	 * Returns the height (in pixels) of the given string if it is wordwrapped to the given max width.
	 */
	public int wordWrapHeight(String text, int maxWidth) {
		return 9 * this.splitter.splitLines(text, maxWidth, Style.EMPTY).size();
	}

	public int wordWrapHeight(FormattedText text, int maxWidth) {
		return 9 * this.splitter.splitLines(text, maxWidth, Style.EMPTY).size();
	}

	public List<FormattedCharSequence> split(FormattedText text, int maxWidth) {
		return Language.getInstance().getVisualOrder(this.splitter.splitLines(text, maxWidth, Style.EMPTY));
	}

	/**
	 * Get bidiFlag that controls if the Unicode Bidirectional Algorithm should be run before rendering any string
	 */
	public boolean isBidirectional() {
		return Language.getInstance().isDefaultRightToLeft();
	}

	public StringSplitter getSplitter() {
		return this.splitter;
	}

	@Environment(EnvType.CLIENT)
	public static enum DisplayMode {
		NORMAL,
		SEE_THROUGH,
		POLYGON_OFFSET;
	}

	@Environment(EnvType.CLIENT)
	class StringRenderOutput implements FormattedCharSink {
		final MultiBufferSource bufferSource;
		private final boolean dropShadow;
		private final float dimFactor;
		private final int color;
		private final int backgroundColor;
		private final Matrix4f pose;
		private final Font.DisplayMode mode;
		private final int packedLightCoords;
		private final boolean inverseDepth;
		float x;
		float y;
		private final List<BakedGlyph.GlyphInstance> glyphInstances = new ArrayList();
		@Nullable
		private List<BakedGlyph.Effect> effects;

		private void addEffect(BakedGlyph.Effect effect) {
			if (this.effects == null) {
				this.effects = Lists.<BakedGlyph.Effect>newArrayList();
			}

			this.effects.add(effect);
		}

		public StringRenderOutput(
			final MultiBufferSource bufferSource,
			final float x,
			final float y,
			final int color,
			final boolean dropShadow,
			final Matrix4f pose,
			final Font.DisplayMode mode,
			final int packedLightCoords
		) {
			this(bufferSource, x, y, color, 0, dropShadow, pose, mode, packedLightCoords, true);
		}

		public StringRenderOutput(
			final MultiBufferSource buferSource,
			final float x,
			final float y,
			final int color,
			final int backgroundColor,
			final boolean dropShadow,
			final Matrix4f pose,
			final Font.DisplayMode displayMode,
			final int packedLightCoords,
			final boolean inverseDepth
		) {
			this.bufferSource = buferSource;
			this.x = x;
			this.y = y;
			this.dropShadow = dropShadow;
			this.dimFactor = dropShadow ? 0.25F : 1.0F;
			this.color = ARGB.scaleRGB(color, this.dimFactor);
			this.backgroundColor = backgroundColor;
			this.pose = pose;
			this.mode = displayMode;
			this.packedLightCoords = packedLightCoords;
			this.inverseDepth = inverseDepth;
		}

		@Override
		public boolean accept(int i, Style style, int j) {
			FontSet fontSet = Font.this.getFontSet(style.getFont());
			GlyphInfo glyphInfo = fontSet.getGlyphInfo(j, Font.this.filterFishyGlyphs);
			BakedGlyph bakedGlyph = style.isObfuscated() && j != 32 ? fontSet.getRandomGlyph(glyphInfo) : fontSet.getGlyph(j);
			boolean bl = style.isBold();
			TextColor textColor = style.getColor();
			int k = textColor != null ? ARGB.color(ARGB.alpha(this.color), ARGB.scaleRGB(textColor.getValue(), this.dimFactor)) : this.color;
			float f = glyphInfo.getAdvance(bl);
			float g = i == 0 ? this.x - 1.0F : this.x;
			if (!(bakedGlyph instanceof EmptyGlyph)) {
				float h = bl ? glyphInfo.getBoldOffset() : 0.0F;
				float l = this.dropShadow ? glyphInfo.getShadowOffset() : 0.0F;
				this.glyphInstances.add(new BakedGlyph.GlyphInstance(this.x + l, this.y + l, k, bakedGlyph, style, h));
			}

			float h = this.dropShadow ? 1.0F : 0.0F;
			if (style.isStrikethrough()) {
				this.addEffect(new BakedGlyph.Effect(g + h, this.y + h + 4.5F, this.x + h + f, this.y + h + 4.5F - 1.0F, this.getOverTextEffectDepth(), k));
			}

			if (style.isUnderlined()) {
				this.addEffect(new BakedGlyph.Effect(g + h, this.y + h + 9.0F, this.x + h + f, this.y + h + 9.0F - 1.0F, this.getOverTextEffectDepth(), k));
			}

			this.x += f;
			return true;
		}

		float finish(float x) {
			BakedGlyph bakedGlyph = null;
			if (this.backgroundColor != 0) {
				BakedGlyph.Effect effect = new BakedGlyph.Effect(x - 1.0F, this.y + 9.0F, this.x, this.y - 1.0F, this.getUnderTextEffectDepth(), this.backgroundColor);
				bakedGlyph = Font.this.getFontSet(Style.DEFAULT_FONT).whiteGlyph();
				VertexConsumer vertexConsumer = this.bufferSource.getBuffer(bakedGlyph.renderType(this.mode));
				bakedGlyph.renderEffect(effect, this.pose, vertexConsumer, this.packedLightCoords);
			}

			this.renderCharacters();
			if (this.effects != null) {
				if (bakedGlyph == null) {
					bakedGlyph = Font.this.getFontSet(Style.DEFAULT_FONT).whiteGlyph();
				}

				VertexConsumer vertexConsumer2 = this.bufferSource.getBuffer(bakedGlyph.renderType(this.mode));

				for (BakedGlyph.Effect effect2 : this.effects) {
					bakedGlyph.renderEffect(effect2, this.pose, vertexConsumer2, this.packedLightCoords);
				}
			}

			return this.x;
		}

		void renderCharacters() {
			for (BakedGlyph.GlyphInstance glyphInstance : this.glyphInstances) {
				BakedGlyph bakedGlyph = glyphInstance.glyph();
				VertexConsumer vertexConsumer = this.bufferSource.getBuffer(bakedGlyph.renderType(this.mode));
				bakedGlyph.renderChar(glyphInstance, this.pose, vertexConsumer, this.packedLightCoords);
			}
		}

		private float getOverTextEffectDepth() {
			return this.inverseDepth ? 0.01F : -0.01F;
		}

		private float getUnderTextEffectDepth() {
			return this.inverseDepth ? -0.01F : 0.01F;
		}
	}
}
