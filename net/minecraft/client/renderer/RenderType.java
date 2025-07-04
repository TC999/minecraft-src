package net.minecraft.client.renderer;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderType.CompositeState.CompositeStateBuilder;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.TriState;

@Environment(EnvType.CLIENT)
public abstract class RenderType extends RenderStateShard {
	private static final int MEGABYTE = 1048576;
	public static final int BIG_BUFFER_SIZE = 4194304;
	public static final int SMALL_BUFFER_SIZE = 786432;
	public static final int TRANSIENT_BUFFER_SIZE = 1536;
	private static final RenderType SOLID = create(
		"solid",
		DefaultVertexFormat.BLOCK,
		Mode.QUADS,
		4194304,
		true,
		false,
		RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(RENDERTYPE_SOLID_SHADER)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.createCompositeState(true)
	);
	private static final RenderType CUTOUT_MIPPED = create(
		"cutout_mipped",
		DefaultVertexFormat.BLOCK,
		Mode.QUADS,
		4194304,
		true,
		false,
		RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(RENDERTYPE_CUTOUT_MIPPED_SHADER)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.createCompositeState(true)
	);
	private static final RenderType CUTOUT = create(
		"cutout",
		DefaultVertexFormat.BLOCK,
		Mode.QUADS,
		786432,
		true,
		false,
		RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(RENDERTYPE_CUTOUT_SHADER)
			.setTextureState(BLOCK_SHEET)
			.createCompositeState(true)
	);
	private static final RenderType TRANSLUCENT = create(
		"translucent", DefaultVertexFormat.BLOCK, Mode.QUADS, 786432, true, true, translucentState(RENDERTYPE_TRANSLUCENT_SHADER)
	);
	private static final RenderType TRANSLUCENT_MOVING_BLOCK = create(
		"translucent_moving_block", DefaultVertexFormat.BLOCK, Mode.QUADS, 786432, false, true, translucentMovingBlockState()
	);
	private static final Function<ResourceLocation, RenderType> ARMOR_CUTOUT_NO_CULL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> createArmorCutoutNoCull("armor_cutout_no_cull", resourceLocation, false))
	);
	private static final Function<ResourceLocation, RenderType> ARMOR_TRANSLUCENT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ARMOR_TRANSLUCENT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(true);
			return create("armor_translucent", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, true, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SOLID = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_SOLID_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(NO_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("entity_solid", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SOLID_Z_OFFSET_FORWARD = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_SOLID_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(NO_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING_FORWARD)
				.createCompositeState(true);
			return create("entity_solid_z_offset_forward", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_CUTOUT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_CUTOUT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(NO_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("entity_cutout", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_CUTOUT_NO_CULL = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(NO_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_cutout_no_cull", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_CUTOUT_NO_CULL_Z_OFFSET = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_Z_OFFSET_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(NO_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(boolean_);
			return create("entity_cutout_no_cull_z_offset", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ITEM_ENTITY_TRANSLUCENT_CULL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ITEM_ENTITY_TRANSLUCENT_CULL_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setOutputState(ITEM_ENTITY_TARGET)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setWriteMaskState(COLOR_DEPTH_WRITE)
				.createCompositeState(true);
			return create("item_entity_translucent_cull", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, true, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_TRANSLUCENT = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_translucent", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, true, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_TRANSLUCENT_EMISSIVE = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setWriteMaskState(COLOR_WRITE)
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_translucent_emissive", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, true, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SMOOTH_CUTOUT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_SMOOTH_CUTOUT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.createCompositeState(true);
			return create("entity_smooth_cutout", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> BEACON_BEAM = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_BEACON_BEAM_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(boolean_ ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
				.setWriteMaskState(boolean_ ? COLOR_WRITE : COLOR_DEPTH_WRITE)
				.createCompositeState(false);
			return create("beacon_beam", DefaultVertexFormat.BLOCK, Mode.QUADS, 1536, false, true, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_DECAL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_DECAL_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setDepthTestState(EQUAL_DEPTH_TEST)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(false);
			return create("entity_decal", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_NO_OUTLINE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_NO_OUTLINE_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false);
			return create("entity_no_outline", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, false, true, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SHADOW = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_SHADOW_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setWriteMaskState(COLOR_WRITE)
				.setDepthTestState(LEQUAL_DEPTH_TEST)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(false);
			return create("entity_shadow", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, false, false, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> DRAGON_EXPLOSION_ALPHA = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENTITY_ALPHA_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setCullState(NO_CULL)
				.createCompositeState(true);
			return create("entity_alpha", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, RenderStateShard.TransparencyStateShard, RenderType> EYES = Util.memoize(
		(BiFunction<ResourceLocation, RenderStateShard.TransparencyStateShard, RenderType>)((resourceLocation, transparencyStateShard) -> {
			RenderStateShard.TextureStateShard textureStateShard = new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false);
			return create(
				"eyes",
				DefaultVertexFormat.NEW_ENTITY,
				Mode.QUADS,
				1536,
				false,
				true,
				RenderType.CompositeState.builder()
					.setShaderState(RENDERTYPE_EYES_SHADER)
					.setTextureState(textureStateShard)
					.setTransparencyState(transparencyStateShard)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false)
			);
		})
	);
	private static final RenderType LEASH = create(
		"leash",
		DefaultVertexFormat.POSITION_COLOR_LIGHTMAP,
		Mode.TRIANGLE_STRIP,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LEASH_SHADER)
			.setTextureState(NO_TEXTURE)
			.setCullState(NO_CULL)
			.setLightmapState(LIGHTMAP)
			.createCompositeState(false)
	);
	private static final RenderType WATER_MASK = create(
		"water_mask",
		DefaultVertexFormat.POSITION,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_WATER_MASK_SHADER)
			.setTextureState(NO_TEXTURE)
			.setWriteMaskState(DEPTH_WRITE)
			.createCompositeState(false)
	);
	private static final RenderType ARMOR_ENTITY_GLINT = create(
		"armor_entity_glint",
		DefaultVertexFormat.POSITION_TEX,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ENTITY, TriState.DEFAULT, false))
			.setWriteMaskState(COLOR_WRITE)
			.setCullState(NO_CULL)
			.setDepthTestState(EQUAL_DEPTH_TEST)
			.setTransparencyState(GLINT_TRANSPARENCY)
			.setTexturingState(ENTITY_GLINT_TEXTURING)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.createCompositeState(false)
	);
	private static final RenderType GLINT_TRANSLUCENT = create(
		"glint_translucent",
		DefaultVertexFormat.POSITION_TEX,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GLINT_TRANSLUCENT_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, TriState.DEFAULT, false))
			.setWriteMaskState(COLOR_WRITE)
			.setCullState(NO_CULL)
			.setDepthTestState(EQUAL_DEPTH_TEST)
			.setTransparencyState(GLINT_TRANSPARENCY)
			.setTexturingState(GLINT_TEXTURING)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(false)
	);
	private static final RenderType GLINT = create(
		"glint",
		DefaultVertexFormat.POSITION_TEX,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GLINT_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, TriState.DEFAULT, false))
			.setWriteMaskState(COLOR_WRITE)
			.setCullState(NO_CULL)
			.setDepthTestState(EQUAL_DEPTH_TEST)
			.setTransparencyState(GLINT_TRANSPARENCY)
			.setTexturingState(GLINT_TEXTURING)
			.createCompositeState(false)
	);
	private static final RenderType ENTITY_GLINT = create(
		"entity_glint",
		DefaultVertexFormat.POSITION_TEX,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_ENTITY_GLINT_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ENTITY, TriState.DEFAULT, false))
			.setWriteMaskState(COLOR_WRITE)
			.setCullState(NO_CULL)
			.setDepthTestState(EQUAL_DEPTH_TEST)
			.setTransparencyState(GLINT_TRANSPARENCY)
			.setTexturingState(ENTITY_GLINT_TEXTURING)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> CRUMBLING = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderStateShard.TextureStateShard textureStateShard = new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false);
			return create(
				"crumbling",
				DefaultVertexFormat.BLOCK,
				Mode.QUADS,
				1536,
				false,
				true,
				RenderType.CompositeState.builder()
					.setShaderState(RENDERTYPE_CRUMBLING_SHADER)
					.setTextureState(textureStateShard)
					.setTransparencyState(CRUMBLING_TRANSPARENCY)
					.setWriteMaskState(COLOR_WRITE)
					.setLayeringState(POLYGON_OFFSET_LAYERING)
					.createCompositeState(false)
			);
		})
	);
	private static final Function<ResourceLocation, RenderType> TEXT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			786432,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final RenderType TEXT_BACKGROUND = create(
		"text_background",
		DefaultVertexFormat.POSITION_COLOR_LIGHTMAP,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_TEXT_BACKGROUND_SHADER)
			.setTextureState(NO_TEXTURE)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setLightmapState(LIGHTMAP)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			786432,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_INTENSITY_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_POLYGON_OFFSET = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_polygon_offset",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			1536,
			false,
			true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setLayeringState(POLYGON_OFFSET_LAYERING)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY_POLYGON_OFFSET = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity_polygon_offset",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			1536,
			false,
			true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_INTENSITY_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setLayeringState(POLYGON_OFFSET_LAYERING)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_SEE_THROUGH = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_see_through",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_SEE_THROUGH_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false)
		))
	);
	private static final RenderType TEXT_BACKGROUND_SEE_THROUGH = create(
		"text_background_see_through",
		DefaultVertexFormat.POSITION_COLOR_LIGHTMAP,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_TEXT_BACKGROUND_SEE_THROUGH_SHADER)
			.setTextureState(NO_TEXTURE)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setLightmapState(LIGHTMAP)
			.setDepthTestState(NO_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY_SEE_THROUGH = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity_see_through",
			DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
			Mode.QUADS,
			1536,
			false,
			true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_TEXT_INTENSITY_SEE_THROUGH_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false)
		))
	);
	private static final RenderType LIGHTNING = create(
		"lightning",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LIGHTNING_SHADER)
			.setWriteMaskState(COLOR_DEPTH_WRITE)
			.setTransparencyState(LIGHTNING_TRANSPARENCY)
			.setOutputState(WEATHER_TARGET)
			.createCompositeState(false)
	);
	private static final RenderType DRAGON_RAYS = create(
		"dragon_rays",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.TRIANGLES,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LIGHTNING_SHADER)
			.setWriteMaskState(COLOR_WRITE)
			.setTransparencyState(LIGHTNING_TRANSPARENCY)
			.createCompositeState(false)
	);
	private static final RenderType DRAGON_RAYS_DEPTH = create(
		"dragon_rays_depth",
		DefaultVertexFormat.POSITION,
		Mode.TRIANGLES,
		1536,
		false,
		false,
		RenderType.CompositeState.builder().setShaderState(POSITION_SHADER).setWriteMaskState(DEPTH_WRITE).createCompositeState(false)
	);
	private static final RenderType TRIPWIRE = create("tripwire", DefaultVertexFormat.BLOCK, Mode.QUADS, 1536, true, true, tripwireState());
	private static final RenderType END_PORTAL = create(
		"end_portal",
		DefaultVertexFormat.POSITION,
		Mode.QUADS,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_END_PORTAL_SHADER)
			.setTextureState(
				RenderStateShard.MultiTextureStateShard.builder()
					.add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
					.add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false)
					.build()
			)
			.createCompositeState(false)
	);
	private static final RenderType END_GATEWAY = create(
		"end_gateway",
		DefaultVertexFormat.POSITION,
		Mode.QUADS,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_END_GATEWAY_SHADER)
			.setTextureState(
				RenderStateShard.MultiTextureStateShard.builder()
					.add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
					.add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false)
					.build()
			)
			.createCompositeState(false)
	);
	private static final RenderType FLAT_CLOUDS = createClouds(false, false);
	private static final RenderType CLOUDS = createClouds(false, true);
	private static final RenderType CLOUDS_DEPTH_ONLY = createClouds(true, true);
	public static final RenderType.CompositeRenderType LINES = create(
		"lines",
		DefaultVertexFormat.POSITION_COLOR_NORMAL,
		Mode.LINES,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LINES_SHADER)
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setOutputState(ITEM_ENTITY_TARGET)
			.setWriteMaskState(COLOR_DEPTH_WRITE)
			.setCullState(NO_CULL)
			.createCompositeState(false)
	);
	public static final RenderType.CompositeRenderType SECONDARY_BLOCK_OUTLINE = create(
		"secondary_block_outline",
		DefaultVertexFormat.POSITION_COLOR_NORMAL,
		Mode.LINES,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LINES_SHADER)
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(7.0)))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
			.setOutputState(ITEM_ENTITY_TARGET)
			.setWriteMaskState(COLOR_WRITE)
			.setCullState(NO_CULL)
			.createCompositeState(false)
	);
	public static final RenderType.CompositeRenderType LINE_STRIP = create(
		"line_strip",
		DefaultVertexFormat.POSITION_COLOR_NORMAL,
		Mode.LINE_STRIP,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_LINES_SHADER)
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setOutputState(ITEM_ENTITY_TARGET)
			.setWriteMaskState(COLOR_DEPTH_WRITE)
			.setCullState(NO_CULL)
			.createCompositeState(false)
	);
	private static final Function<Double, RenderType.CompositeRenderType> DEBUG_LINE_STRIP = Util.memoize(
		(Function<Double, RenderType.CompositeRenderType>)(double_ -> create(
			"debug_line_strip",
			DefaultVertexFormat.POSITION_COLOR,
			Mode.DEBUG_LINE_STRIP,
			1536,
			RenderType.CompositeState.builder()
				.setShaderState(POSITION_COLOR_SHADER)
				.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(double_)))
				.setTransparencyState(NO_TRANSPARENCY)
				.setCullState(NO_CULL)
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType DEBUG_FILLED_BOX = create(
		"debug_filled_box",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.TRIANGLE_STRIP,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_QUADS = create(
		"debug_quads",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setCullState(NO_CULL)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_TRIANGLE_FAN = create(
		"debug_triangle_fan",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.TRIANGLE_FAN,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setCullState(NO_CULL)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_STRUCTURE_QUADS = create(
		"debug_structure_quads",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setCullState(NO_CULL)
			.setDepthTestState(LEQUAL_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_SECTION_QUADS = create(
		"debug_section_quads",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		false,
		true,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setCullState(CULL)
			.createCompositeState(false)
	);
	private static final RenderType WORLD_BORDER_NO_DEPTH_WRITE = createWorldBorder(false);
	private static final RenderType WORLD_BORDER_DEPTH_WRITE = createWorldBorder(true);
	private static final Function<ResourceLocation, RenderType> OPAQUE_PARTICLE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"opaque_particle",
			DefaultVertexFormat.PARTICLE,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(PARTICLE_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setWriteMaskState(COLOR_DEPTH_WRITE)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TRANSLUCENT_PARTICLE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"translucent_particle",
			DefaultVertexFormat.PARTICLE,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(PARTICLE_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setOutputState(PARTICLES_TARGET)
				.setLightmapState(LIGHTMAP)
				.setWriteMaskState(COLOR_DEPTH_WRITE)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> WEATHER_DEPTH_WRITE = createWeather(true);
	private static final Function<ResourceLocation, RenderType> WEATHER_NO_DEPTH_WRITE = createWeather(false);
	private static final RenderType SKY = create(
		"sky",
		DefaultVertexFormat.POSITION,
		Mode.QUADS,
		1536,
		false,
		false,
		RenderType.CompositeState.builder().setShaderState(POSITION_SHADER).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
	);
	private static final RenderType END_SKY = create(
		"end_sky",
		DefaultVertexFormat.POSITION_TEX_COLOR,
		Mode.QUADS,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(SkyRenderer.END_SKY_LOCATION, TriState.FALSE, false))
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final RenderType SUNRISE_SUNSET = create(
		"sunrise_sunset",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.TRIANGLE_FAN,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_COLOR_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final RenderType STARS = create(
		"stars",
		DefaultVertexFormat.POSITION,
		Mode.QUADS,
		1536,
		false,
		false,
		RenderType.CompositeState.builder()
			.setShaderState(POSITION_SHADER)
			.setTransparencyState(OVERLAY_TRANSPARENCY)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> CELESTIAL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"celestial",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setTransparencyState(OVERLAY_TRANSPARENCY)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> BLOCK_SCREEN_EFFECT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"block_screen_effect",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> FIRE_SCREEN_EFFECT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"fire_screen_effect",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType GUI = create(
		"gui",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		786432,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GUI_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setDepthTestState(LEQUAL_DEPTH_TEST)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_OVERLAY = create(
		"gui_overlay",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GUI_OVERLAY_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setDepthTestState(NO_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> GUI_TEXTURED_OVERLAY = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_textured_overlay",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			1536,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.DEFAULT, false))
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> GUI_OPAQUE_TEXTURED_BACKGROUND = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_opaque_textured_background",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			786432,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTransparencyState(NO_TRANSPARENCY)
				.setDepthTestState(LEQUAL_DEPTH_TEST)
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType GUI_NAUSEA_OVERLAY = create(
		"gui_nausea_overlay",
		DefaultVertexFormat.POSITION_TEX_COLOR,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(Gui.NAUSEA_LOCATION, TriState.DEFAULT, false))
			.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
			.setTransparencyState(NAUSEA_OVERLAY_TRANSPARENCY)
			.setDepthTestState(NO_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_TEXT_HIGHLIGHT = create(
		"gui_text_highlight",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GUI_TEXT_HIGHLIGHT_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setDepthTestState(NO_DEPTH_TEST)
			.setColorLogicState(OR_REVERSE_COLOR_LOGIC)
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_GHOST_RECIPE_OVERLAY = create(
		"gui_ghost_recipe_overlay",
		DefaultVertexFormat.POSITION_COLOR,
		Mode.QUADS,
		1536,
		RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_GUI_GHOST_RECIPE_OVERLAY_SHADER)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setDepthTestState(GREATER_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> GUI_TEXTURED = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_textured",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			786432,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setDepthTestState(LEQUAL_DEPTH_TEST)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> VIGNETTE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"vignette",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			786432,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.DEFAULT, false))
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTransparencyState(VIGNETTE_TRANSPARENCY)
				.setDepthTestState(NO_DEPTH_TEST)
				.setWriteMaskState(COLOR_WRITE)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> CROSSHAIR = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"crosshair",
			DefaultVertexFormat.POSITION_TEX_COLOR,
			Mode.QUADS,
			786432,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
				.setTransparencyState(CROSSHAIR_TRANSPARENCY)
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType MOJANG_LOGO = create(
		"mojang_logo",
		DefaultVertexFormat.POSITION_TEX_COLOR,
		Mode.QUADS,
		786432,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(LoadingOverlay.MOJANG_STUDIOS_LOGO_LOCATION, TriState.DEFAULT, false))
			.setShaderState(POSITION_TEXTURE_COLOR_SHADER)
			.setTransparencyState(MOJANG_LOGO_TRANSPARENCY)
			.setDepthTestState(NO_DEPTH_TEST)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false)
	);
	private static final ImmutableList<RenderType> CHUNK_BUFFER_LAYERS = ImmutableList.of(solid(), cutoutMipped(), cutout(), translucent(), tripwire());
	private final VertexFormat format;
	private final Mode mode;
	private final int bufferSize;
	private final boolean affectsCrumbling;
	private final boolean sortOnUpload;

	public static RenderType solid() {
		return SOLID;
	}

	public static RenderType cutoutMipped() {
		return CUTOUT_MIPPED;
	}

	public static RenderType cutout() {
		return CUTOUT;
	}

	private static RenderType.CompositeState translucentState(RenderStateShard.ShaderStateShard state) {
		return RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(state)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setOutputState(TRANSLUCENT_TARGET)
			.createCompositeState(true);
	}

	public static RenderType translucent() {
		return TRANSLUCENT;
	}

	private static RenderType.CompositeState translucentMovingBlockState() {
		return RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(RENDERTYPE_TRANSLUCENT_MOVING_BLOCK_SHADER)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(true);
	}

	public static RenderType translucentMovingBlock() {
		return TRANSLUCENT_MOVING_BLOCK;
	}

	private static RenderType.CompositeRenderType createArmorCutoutNoCull(String name, ResourceLocation id, boolean equalDepthTest) {
		RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
			.setShaderState(RENDERTYPE_ARMOR_CUTOUT_NO_CULL_SHADER)
			.setTextureState(new RenderStateShard.TextureStateShard(id, TriState.FALSE, false))
			.setTransparencyState(NO_TRANSPARENCY)
			.setCullState(NO_CULL)
			.setLightmapState(LIGHTMAP)
			.setOverlayState(OVERLAY)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setDepthTestState(equalDepthTest ? EQUAL_DEPTH_TEST : LEQUAL_DEPTH_TEST)
			.createCompositeState(true);
		return create(name, DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 1536, true, false, compositeState);
	}

	public static RenderType armorCutoutNoCull(ResourceLocation location) {
		return (RenderType)ARMOR_CUTOUT_NO_CULL.apply(location);
	}

	public static RenderType createArmorDecalCutoutNoCull(ResourceLocation id) {
		return createArmorCutoutNoCull("armor_decal_cutout_no_cull", id, true);
	}

	public static RenderType armorTranslucent(ResourceLocation id) {
		return (RenderType)ARMOR_TRANSLUCENT.apply(id);
	}

	public static RenderType entitySolid(ResourceLocation location) {
		return (RenderType)ENTITY_SOLID.apply(location);
	}

	public static RenderType entitySolidZOffsetForward(ResourceLocation location) {
		return (RenderType)ENTITY_SOLID_Z_OFFSET_FORWARD.apply(location);
	}

	public static RenderType entityCutout(ResourceLocation location) {
		return (RenderType)ENTITY_CUTOUT.apply(location);
	}

	public static RenderType entityCutoutNoCull(ResourceLocation location, boolean outline) {
		return (RenderType)ENTITY_CUTOUT_NO_CULL.apply(location, outline);
	}

	public static RenderType entityCutoutNoCull(ResourceLocation location) {
		return entityCutoutNoCull(location, true);
	}

	public static RenderType entityCutoutNoCullZOffset(ResourceLocation location, boolean outline) {
		return (RenderType)ENTITY_CUTOUT_NO_CULL_Z_OFFSET.apply(location, outline);
	}

	public static RenderType entityCutoutNoCullZOffset(ResourceLocation location) {
		return entityCutoutNoCullZOffset(location, true);
	}

	public static RenderType itemEntityTranslucentCull(ResourceLocation location) {
		return (RenderType)ITEM_ENTITY_TRANSLUCENT_CULL.apply(location);
	}

	public static RenderType entityTranslucent(ResourceLocation location, boolean outline) {
		return (RenderType)ENTITY_TRANSLUCENT.apply(location, outline);
	}

	public static RenderType entityTranslucent(ResourceLocation location) {
		return entityTranslucent(location, true);
	}

	public static RenderType entityTranslucentEmissive(ResourceLocation location, boolean outline) {
		return (RenderType)ENTITY_TRANSLUCENT_EMISSIVE.apply(location, outline);
	}

	public static RenderType entityTranslucentEmissive(ResourceLocation location) {
		return entityTranslucentEmissive(location, true);
	}

	public static RenderType entitySmoothCutout(ResourceLocation location) {
		return (RenderType)ENTITY_SMOOTH_CUTOUT.apply(location);
	}

	public static RenderType beaconBeam(ResourceLocation location, boolean colorFlag) {
		return (RenderType)BEACON_BEAM.apply(location, colorFlag);
	}

	public static RenderType entityDecal(ResourceLocation location) {
		return (RenderType)ENTITY_DECAL.apply(location);
	}

	public static RenderType entityNoOutline(ResourceLocation location) {
		return (RenderType)ENTITY_NO_OUTLINE.apply(location);
	}

	public static RenderType entityShadow(ResourceLocation location) {
		return (RenderType)ENTITY_SHADOW.apply(location);
	}

	public static RenderType dragonExplosionAlpha(ResourceLocation id) {
		return (RenderType)DRAGON_EXPLOSION_ALPHA.apply(id);
	}

	public static RenderType eyes(ResourceLocation location) {
		return (RenderType)EYES.apply(location, TRANSLUCENT_TRANSPARENCY);
	}

	public static RenderType breezeEyes(ResourceLocation location) {
		return (RenderType)ENTITY_TRANSLUCENT_EMISSIVE.apply(location, false);
	}

	public static RenderType breezeWind(ResourceLocation location, float u, float v) {
		return create(
			"breeze_wind",
			DefaultVertexFormat.NEW_ENTITY,
			Mode.QUADS,
			1536,
			false,
			true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_BREEZE_WIND_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(location, TriState.FALSE, false))
				.setTexturingState(new RenderStateShard.OffsetTexturingStateShard(u, v))
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(NO_OVERLAY)
				.createCompositeState(false)
		);
	}

	public static RenderType energySwirl(ResourceLocation location, float u, float v) {
		return create(
			"energy_swirl",
			DefaultVertexFormat.NEW_ENTITY,
			Mode.QUADS,
			1536,
			false,
			true,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(location, TriState.FALSE, false))
				.setTexturingState(new RenderStateShard.OffsetTexturingStateShard(u, v))
				.setTransparencyState(ADDITIVE_TRANSPARENCY)
				.setCullState(NO_CULL)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(false)
		);
	}

	public static RenderType leash() {
		return LEASH;
	}

	public static RenderType waterMask() {
		return WATER_MASK;
	}

	public static RenderType outline(ResourceLocation location) {
		return (RenderType)RenderType.CompositeRenderType.OUTLINE.apply(location, NO_CULL);
	}

	public static RenderType armorEntityGlint() {
		return ARMOR_ENTITY_GLINT;
	}

	public static RenderType glintTranslucent() {
		return GLINT_TRANSLUCENT;
	}

	public static RenderType glint() {
		return GLINT;
	}

	public static RenderType entityGlint() {
		return ENTITY_GLINT;
	}

	public static RenderType crumbling(ResourceLocation location) {
		return (RenderType)CRUMBLING.apply(location);
	}

	public static RenderType text(ResourceLocation location) {
		return (RenderType)TEXT.apply(location);
	}

	public static RenderType textBackground() {
		return TEXT_BACKGROUND;
	}

	public static RenderType textIntensity(ResourceLocation id) {
		return (RenderType)TEXT_INTENSITY.apply(id);
	}

	public static RenderType textPolygonOffset(ResourceLocation id) {
		return (RenderType)TEXT_POLYGON_OFFSET.apply(id);
	}

	public static RenderType textIntensityPolygonOffset(ResourceLocation id) {
		return (RenderType)TEXT_INTENSITY_POLYGON_OFFSET.apply(id);
	}

	public static RenderType textSeeThrough(ResourceLocation location) {
		return (RenderType)TEXT_SEE_THROUGH.apply(location);
	}

	public static RenderType textBackgroundSeeThrough() {
		return TEXT_BACKGROUND_SEE_THROUGH;
	}

	public static RenderType textIntensitySeeThrough(ResourceLocation id) {
		return (RenderType)TEXT_INTENSITY_SEE_THROUGH.apply(id);
	}

	public static RenderType lightning() {
		return LIGHTNING;
	}

	public static RenderType dragonRays() {
		return DRAGON_RAYS;
	}

	public static RenderType dragonRaysDepth() {
		return DRAGON_RAYS_DEPTH;
	}

	private static RenderType.CompositeState tripwireState() {
		return RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setShaderState(RENDERTYPE_TRIPWIRE_SHADER)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
			.setOutputState(WEATHER_TARGET)
			.createCompositeState(true);
	}

	public static RenderType tripwire() {
		return TRIPWIRE;
	}

	public static RenderType endPortal() {
		return END_PORTAL;
	}

	public static RenderType endGateway() {
		return END_GATEWAY;
	}

	private static RenderType.CompositeRenderType createClouds(boolean color, boolean cull) {
		return create(
			"clouds",
			DefaultVertexFormat.POSITION_COLOR,
			Mode.QUADS,
			786432,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(RENDERTYPE_CLOUDS_SHADER)
				.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
				.setCullState(cull ? CULL : NO_CULL)
				.setWriteMaskState(color ? DEPTH_WRITE : COLOR_DEPTH_WRITE)
				.setOutputState(CLOUDS_TARGET)
				.createCompositeState(true)
		);
	}

	public static RenderType flatClouds() {
		return FLAT_CLOUDS;
	}

	public static RenderType clouds() {
		return CLOUDS;
	}

	public static RenderType cloudsDepthOnly() {
		return CLOUDS_DEPTH_ONLY;
	}

	public static RenderType lines() {
		return LINES;
	}

	public static RenderType secondaryBlockOutline() {
		return SECONDARY_BLOCK_OUTLINE;
	}

	public static RenderType lineStrip() {
		return LINE_STRIP;
	}

	public static RenderType debugLineStrip(double width) {
		return (RenderType)DEBUG_LINE_STRIP.apply(width);
	}

	public static RenderType debugFilledBox() {
		return DEBUG_FILLED_BOX;
	}

	public static RenderType debugQuads() {
		return DEBUG_QUADS;
	}

	public static RenderType debugTriangleFan() {
		return DEBUG_TRIANGLE_FAN;
	}

	public static RenderType debugStructureQuads() {
		return DEBUG_STRUCTURE_QUADS;
	}

	public static RenderType debugSectionQuads() {
		return DEBUG_SECTION_QUADS;
	}

	private static RenderType createWorldBorder(boolean depthWrite) {
		return create(
			"world_border",
			DefaultVertexFormat.POSITION_TEX,
			Mode.QUADS,
			1536,
			false,
			false,
			RenderType.CompositeState.builder()
				.setShaderState(POSITION_TEX_SHADER)
				.setTextureState(new RenderStateShard.TextureStateShard(WorldBorderRenderer.FORCEFIELD_LOCATION, TriState.FALSE, false))
				.setTransparencyState(OVERLAY_TRANSPARENCY)
				.setLightmapState(LIGHTMAP)
				.setOutputState(WEATHER_TARGET)
				.setWriteMaskState(depthWrite ? COLOR_DEPTH_WRITE : COLOR_WRITE)
				.setLayeringState(WORLD_BORDER_LAYERING)
				.setCullState(NO_CULL)
				.createCompositeState(false)
		);
	}

	public static RenderType worldBorder(boolean depthWrite) {
		return depthWrite ? WORLD_BORDER_DEPTH_WRITE : WORLD_BORDER_NO_DEPTH_WRITE;
	}

	public static RenderType opaqueParticle(ResourceLocation texture) {
		return (RenderType)OPAQUE_PARTICLE.apply(texture);
	}

	public static RenderType translucentParticle(ResourceLocation texture) {
		return (RenderType)TRANSLUCENT_PARTICLE.apply(texture);
	}

	private static Function<ResourceLocation, RenderType> createWeather(boolean depthWrite) {
		return Util.memoize(
			(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
				"weather",
				DefaultVertexFormat.PARTICLE,
				Mode.QUADS,
				1536,
				false,
				false,
				RenderType.CompositeState.builder()
					.setShaderState(PARTICLE_SHADER)
					.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setOutputState(WEATHER_TARGET)
					.setLightmapState(LIGHTMAP)
					.setWriteMaskState(depthWrite ? COLOR_DEPTH_WRITE : COLOR_WRITE)
					.setCullState(NO_CULL)
					.createCompositeState(false)
			))
		);
	}

	public static RenderType weather(ResourceLocation texture, boolean depthWrite) {
		return (RenderType)(depthWrite ? WEATHER_DEPTH_WRITE : WEATHER_NO_DEPTH_WRITE).apply(texture);
	}

	public static RenderType sky() {
		return SKY;
	}

	public static RenderType endSky() {
		return END_SKY;
	}

	public static RenderType sunriseSunset() {
		return SUNRISE_SUNSET;
	}

	public static RenderType stars() {
		return STARS;
	}

	public static RenderType celestial(ResourceLocation texture) {
		return (RenderType)CELESTIAL.apply(texture);
	}

	public static RenderType blockScreenEffect(ResourceLocation texture) {
		return (RenderType)BLOCK_SCREEN_EFFECT.apply(texture);
	}

	public static RenderType fireScreenEffect(ResourceLocation texture) {
		return (RenderType)FIRE_SCREEN_EFFECT.apply(texture);
	}

	public static RenderType gui() {
		return GUI;
	}

	public static RenderType guiOverlay() {
		return GUI_OVERLAY;
	}

	public static RenderType guiTexturedOverlay(ResourceLocation location) {
		return (RenderType)GUI_TEXTURED_OVERLAY.apply(location);
	}

	public static RenderType guiOpaqueTexturedBackground(ResourceLocation location) {
		return (RenderType)GUI_OPAQUE_TEXTURED_BACKGROUND.apply(location);
	}

	public static RenderType guiNauseaOverlay() {
		return GUI_NAUSEA_OVERLAY;
	}

	public static RenderType guiTextHighlight() {
		return GUI_TEXT_HIGHLIGHT;
	}

	public static RenderType guiGhostRecipeOverlay() {
		return GUI_GHOST_RECIPE_OVERLAY;
	}

	public static RenderType guiTextured(ResourceLocation location) {
		return (RenderType)GUI_TEXTURED.apply(location);
	}

	public static RenderType vignette(ResourceLocation location) {
		return (RenderType)VIGNETTE.apply(location);
	}

	public static RenderType crosshair(ResourceLocation location) {
		return (RenderType)CROSSHAIR.apply(location);
	}

	public static RenderType mojangLogo() {
		return MOJANG_LOGO;
	}

	public RenderType(
		String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
	) {
		super(name, setupState, clearState);
		this.format = format;
		this.mode = mode;
		this.bufferSize = bufferSize;
		this.affectsCrumbling = affectsCrumbling;
		this.sortOnUpload = sortOnUpload;
	}

	static RenderType.CompositeRenderType create(String name, VertexFormat format, Mode mode, int bufferSize, RenderType.CompositeState state) {
		return create(name, format, mode, bufferSize, false, false, state);
	}

	private static RenderType.CompositeRenderType create(
		String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state
	) {
		return new RenderType.CompositeRenderType(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, state);
	}

	public void draw(MeshData meshData) {
		this.setupRenderState();
		BufferUploader.drawWithShader(meshData);
		this.clearRenderState();
	}

	@Override
	public String toString() {
		return this.name;
	}

	public static List<RenderType> chunkBufferLayers() {
		return CHUNK_BUFFER_LAYERS;
	}

	public int bufferSize() {
		return this.bufferSize;
	}

	public VertexFormat format() {
		return this.format;
	}

	public Mode mode() {
		return this.mode;
	}

	public Optional<RenderType> outline() {
		return Optional.empty();
	}

	public boolean isOutline() {
		return false;
	}

	public boolean affectsCrumbling() {
		return this.affectsCrumbling;
	}

	public boolean canConsolidateConsecutiveGeometry() {
		return !this.mode.connectedPrimitives;
	}

	public boolean sortOnUpload() {
		return this.sortOnUpload;
	}

	@Environment(EnvType.CLIENT)
	static final class CompositeRenderType extends RenderType {
		static final BiFunction<ResourceLocation, RenderStateShard.CullStateShard, RenderType> OUTLINE = Util.memoize(
			(BiFunction<ResourceLocation, RenderStateShard.CullStateShard, RenderType>)((resourceLocation, cullStateShard) -> RenderType.create(
				"outline",
				DefaultVertexFormat.POSITION_TEX_COLOR,
				Mode.QUADS,
				1536,
				RenderType.CompositeState.builder()
					.setShaderState(RENDERTYPE_OUTLINE_SHADER)
					.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
					.setCullState(cullStateShard)
					.setDepthTestState(NO_DEPTH_TEST)
					.setOutputState(OUTLINE_TARGET)
					.createCompositeState(RenderType.OutlineProperty.IS_OUTLINE)
			))
		);
		private final RenderType.CompositeState state;
		private final Optional<RenderType> outline;
		private final boolean isOutline;

		CompositeRenderType(
			String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state
		) {
			super(
				name,
				format,
				mode,
				bufferSize,
				affectsCrumbling,
				sortOnUpload,
				() -> state.states.forEach(RenderStateShard::setupRenderState),
				() -> state.states.forEach(RenderStateShard::clearRenderState)
			);
			this.state = state;
			this.outline = state.outlineProperty == RenderType.OutlineProperty.AFFECTS_OUTLINE
				? state.textureState.cutoutTexture().map(resourceLocation -> (RenderType)OUTLINE.apply(resourceLocation, state.cullState))
				: Optional.empty();
			this.isOutline = state.outlineProperty == RenderType.OutlineProperty.IS_OUTLINE;
		}

		@Override
		public Optional<RenderType> outline() {
			return this.outline;
		}

		@Override
		public boolean isOutline() {
			return this.isOutline;
		}

		protected final RenderType.CompositeState state() {
			return this.state;
		}

		@Override
		public String toString() {
			return "RenderType[" + this.name + ":" + this.state + "]";
		}
	}

	@Environment(EnvType.CLIENT)
	protected static final class CompositeState {
		final RenderStateShard.EmptyTextureStateShard textureState;
		private final RenderStateShard.ShaderStateShard shaderState;
		private final RenderStateShard.TransparencyStateShard transparencyState;
		private final RenderStateShard.DepthTestStateShard depthTestState;
		final RenderStateShard.CullStateShard cullState;
		private final RenderStateShard.LightmapStateShard lightmapState;
		private final RenderStateShard.OverlayStateShard overlayState;
		private final RenderStateShard.LayeringStateShard layeringState;
		private final RenderStateShard.OutputStateShard outputState;
		private final RenderStateShard.TexturingStateShard texturingState;
		private final RenderStateShard.WriteMaskStateShard writeMaskState;
		private final RenderStateShard.LineStateShard lineState;
		private final RenderStateShard.ColorLogicStateShard colorLogicState;
		final RenderType.OutlineProperty outlineProperty;
		final ImmutableList<RenderStateShard> states;

		CompositeState(
			RenderStateShard.EmptyTextureStateShard textureState,
			RenderStateShard.ShaderStateShard shaderState,
			RenderStateShard.TransparencyStateShard transparencyState,
			RenderStateShard.DepthTestStateShard depthState,
			RenderStateShard.CullStateShard cullState,
			RenderStateShard.LightmapStateShard lightmapState,
			RenderStateShard.OverlayStateShard overlayState,
			RenderStateShard.LayeringStateShard layeringState,
			RenderStateShard.OutputStateShard outputState,
			RenderStateShard.TexturingStateShard texturingState,
			RenderStateShard.WriteMaskStateShard writeMaskState,
			RenderStateShard.LineStateShard lineState,
			RenderStateShard.ColorLogicStateShard colorLogicState,
			RenderType.OutlineProperty outlineProperty
		) {
			this.textureState = textureState;
			this.shaderState = shaderState;
			this.transparencyState = transparencyState;
			this.depthTestState = depthState;
			this.cullState = cullState;
			this.lightmapState = lightmapState;
			this.overlayState = overlayState;
			this.layeringState = layeringState;
			this.outputState = outputState;
			this.texturingState = texturingState;
			this.writeMaskState = writeMaskState;
			this.lineState = lineState;
			this.colorLogicState = colorLogicState;
			this.outlineProperty = outlineProperty;
			this.states = ImmutableList.of(
				this.textureState,
				this.shaderState,
				this.transparencyState,
				this.depthTestState,
				this.cullState,
				this.lightmapState,
				this.overlayState,
				this.layeringState,
				this.outputState,
				this.texturingState,
				this.writeMaskState,
				this.colorLogicState,
				this.lineState
			);
		}

		public String toString() {
			return "CompositeState[" + this.states + ", outlineProperty=" + this.outlineProperty + "]";
		}

		public static CompositeStateBuilder builder() {
			return new CompositeStateBuilder();
		}
	}

	@Environment(EnvType.CLIENT)
	static enum OutlineProperty {
		NONE("none"),
		IS_OUTLINE("is_outline"),
		AFFECTS_OUTLINE("affects_outline");

		private final String name;

		private OutlineProperty(final String name) {
			this.name = name;
		}

		public String toString() {
			return this.name;
		}
	}
}
