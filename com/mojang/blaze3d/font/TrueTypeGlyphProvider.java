package com.mojang.blaze3d.font;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider.Glyph.1;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Locale;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.font.CodepointMap;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;

@Environment(EnvType.CLIENT)
public class TrueTypeGlyphProvider implements GlyphProvider {
	@Nullable
	private ByteBuffer fontMemory;
	@Nullable
	private FT_Face face;
	final float oversample;
	private final CodepointMap<TrueTypeGlyphProvider.GlyphEntry> glyphs = new CodepointMap<>(
		TrueTypeGlyphProvider.GlyphEntry[]::new, TrueTypeGlyphProvider.GlyphEntry[][]::new
	);

	public TrueTypeGlyphProvider(ByteBuffer fontMemory, FT_Face face, float size, float oversample, float shiftX, float shiftY, String skip) {
		this.fontMemory = fontMemory;
		this.face = face;
		this.oversample = oversample;
		IntSet intSet = new IntArraySet();
		skip.codePoints().forEach(intSet::add);
		int i = Math.round(size * oversample);
		FreeType.FT_Set_Pixel_Sizes(face, i, i);
		float f = shiftX * oversample;
		float g = -shiftY * oversample;

		try (MemoryStack memoryStack = MemoryStack.stackPush()) {
			FT_Vector fT_Vector = FreeTypeUtil.setVector(FT_Vector.malloc(memoryStack), f, g);
			FreeType.FT_Set_Transform(face, null, fT_Vector);
			IntBuffer intBuffer = memoryStack.mallocInt(1);
			int j = (int)FreeType.FT_Get_First_Char(face, intBuffer);

			while (true) {
				int k = intBuffer.get(0);
				if (k == 0) {
					return;
				}

				if (!intSet.contains(j)) {
					this.glyphs.put(j, new TrueTypeGlyphProvider.GlyphEntry(k));
				}

				j = (int)FreeType.FT_Get_Next_Char(face, j, intBuffer);
			}
		}
	}

	@Nullable
	@Override
	public GlyphInfo getGlyph(int character) {
		TrueTypeGlyphProvider.GlyphEntry glyphEntry = this.glyphs.get(character);
		return glyphEntry != null ? this.getOrLoadGlyphInfo(character, glyphEntry) : null;
	}

	private GlyphInfo getOrLoadGlyphInfo(int i, TrueTypeGlyphProvider.GlyphEntry glyphEntry) {
		GlyphInfo glyphInfo = glyphEntry.glyph;
		if (glyphInfo == null) {
			FT_Face fT_Face = this.validateFontOpen();
			synchronized (fT_Face) {
				glyphInfo = glyphEntry.glyph;
				if (glyphInfo == null) {
					glyphInfo = this.loadGlyph(i, fT_Face, glyphEntry.index);
					glyphEntry.glyph = glyphInfo;
				}
			}
		}

		return glyphInfo;
	}

	private GlyphInfo loadGlyph(int i, FT_Face fT_Face, int j) {
		int k = FreeType.FT_Load_Glyph(fT_Face, j, 4194312);
		if (k != 0) {
			FreeTypeUtil.assertError(k, String.format(Locale.ROOT, "Loading glyph U+%06X", i));
		}

		FT_GlyphSlot fT_GlyphSlot = fT_Face.glyph();
		if (fT_GlyphSlot == null) {
			throw new NullPointerException(String.format(Locale.ROOT, "Glyph U+%06X not initialized", i));
		} else {
			float f = FreeTypeUtil.x(fT_GlyphSlot.advance());
			FT_Bitmap fT_Bitmap = fT_GlyphSlot.bitmap();
			int l = fT_GlyphSlot.bitmap_left();
			int m = fT_GlyphSlot.bitmap_top();
			int n = fT_Bitmap.width();
			int o = fT_Bitmap.rows();
			return (GlyphInfo)(n > 0 && o > 0 ? new TrueTypeGlyphProvider.Glyph(l, m, n, o, f, j) : () -> f / this.oversample);
		}
	}

	FT_Face validateFontOpen() {
		if (this.fontMemory != null && this.face != null) {
			return this.face;
		} else {
			throw new IllegalStateException("Provider already closed");
		}
	}

	@Override
	public void close() {
		if (this.face != null) {
			synchronized (FreeTypeUtil.LIBRARY_LOCK) {
				FreeTypeUtil.checkError(FreeType.FT_Done_Face(this.face), "Deleting face");
			}

			this.face = null;
		}

		MemoryUtil.memFree(this.fontMemory);
		this.fontMemory = null;
	}

	@Override
	public IntSet getSupportedGlyphs() {
		return this.glyphs.keySet();
	}

	@Environment(EnvType.CLIENT)
	class Glyph implements GlyphInfo {
		final int width;
		final int height;
		final float bearingX;
		final float bearingY;
		private final float advance;
		final int index;

		Glyph(final float bearingX, final float bearingY, final int width, final int height, final float advance, final int index) {
			this.width = width;
			this.height = height;
			this.advance = advance / TrueTypeGlyphProvider.this.oversample;
			this.bearingX = bearingX / TrueTypeGlyphProvider.this.oversample;
			this.bearingY = bearingY / TrueTypeGlyphProvider.this.oversample;
			this.index = index;
		}

		@Override
		public float getAdvance() {
			return this.advance;
		}

		@Override
		public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> function) {
			return (BakedGlyph)function.apply(new 1(this));
		}
	}

	@Environment(EnvType.CLIENT)
	static class GlyphEntry {
		final int index;
		@Nullable
		volatile GlyphInfo glyph;

		GlyphEntry(int i) {
			this.index = i;
		}
	}
}
