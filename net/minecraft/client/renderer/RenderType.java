package net.minecraft.client.renderer;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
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
		4194304,
		true,
		false,
		RenderPipelines.SOLID,
		RenderType.CompositeState.builder().setLightmapState(LIGHTMAP).setTextureState(BLOCK_SHEET_MIPPED).createCompositeState(true)
	);
	private static final RenderType CUTOUT_MIPPED = create(
		"cutout_mipped",
		4194304,
		true,
		false,
		RenderPipelines.CUTOUT_MIPPED,
		RenderType.CompositeState.builder().setLightmapState(LIGHTMAP).setTextureState(BLOCK_SHEET_MIPPED).createCompositeState(true)
	);
	private static final RenderType CUTOUT = create(
		"cutout",
		786432,
		true,
		false,
		RenderPipelines.CUTOUT,
		RenderType.CompositeState.builder().setLightmapState(LIGHTMAP).setTextureState(BLOCK_SHEET).createCompositeState(true)
	);
	private static final RenderType TRANSLUCENT = create(
		"translucent",
		786432,
		true,
		true,
		RenderPipelines.TRANSLUCENT,
		RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setOutputState(TRANSLUCENT_TARGET)
			.createCompositeState(true)
	);
	private static final RenderType TRANSLUCENT_MOVING_BLOCK = create(
		"translucent_moving_block",
		786432,
		false,
		true,
		RenderPipelines.TRANSLUCENT_MOVING_BLOCK,
		RenderType.CompositeState.builder()
			.setLightmapState(LIGHTMAP)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(true)
	);
	private static final Function<ResourceLocation, RenderType> ARMOR_CUTOUT_NO_CULL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(true);
			return create("armor_cutout_no_cull", 1536, true, false, RenderPipelines.ARMOR_CUTOUT_NO_CULL, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ARMOR_TRANSLUCENT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(true);
			return create("armor_translucent", 1536, true, true, RenderPipelines.ARMOR_TRANSLUCENT, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SOLID = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("entity_solid", 1536, true, false, RenderPipelines.ENTITY_SOLID, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SOLID_Z_OFFSET_FORWARD = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING_FORWARD)
				.createCompositeState(true);
			return create("entity_solid_z_offset_forward", 1536, true, false, RenderPipelines.ENTITY_SOLID_Z_OFFSET_FORWARD, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_CUTOUT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("entity_cutout", 1536, true, false, RenderPipelines.ENTITY_CUTOUT, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_CUTOUT_NO_CULL = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_cutout_no_cull", 1536, true, false, RenderPipelines.ENTITY_CUTOUT_NO_CULL, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_CUTOUT_NO_CULL_Z_OFFSET = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(boolean_);
			return create("entity_cutout_no_cull_z_offset", 1536, true, false, RenderPipelines.ENTITY_CUTOUT_NO_CULL_Z_OFFSET, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ITEM_ENTITY_TRANSLUCENT_CULL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setOutputState(ITEM_ENTITY_TARGET)
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("item_entity_translucent_cull", 1536, true, true, RenderPipelines.ITEM_ENTITY_TRANSLUCENT_CULL, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_TRANSLUCENT = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_translucent", 1536, true, true, RenderPipelines.ENTITY_TRANSLUCENT, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> ENTITY_TRANSLUCENT_EMISSIVE = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setOverlayState(OVERLAY)
				.createCompositeState(boolean_);
			return create("entity_translucent_emissive", 1536, true, true, RenderPipelines.ENTITY_TRANSLUCENT_EMISSIVE, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SMOOTH_CUTOUT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(true);
			return create("entity_smooth_cutout", 1536, RenderPipelines.ENTITY_SMOOTH_CUTOUT, compositeState);
		})
	);
	private static final BiFunction<ResourceLocation, Boolean, RenderType> BEACON_BEAM = Util.memoize(
		(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false);
			return create("beacon_beam", 1536, false, true, boolean_ ? RenderPipelines.BEACON_BEAM_TRANSLUCENT : RenderPipelines.BEACON_BEAM_OPAQUE, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_DECAL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(false);
			return create("entity_decal", 1536, RenderPipelines.ENTITY_DECAL, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_NO_OUTLINE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.createCompositeState(false);
			return create("entity_no_outline", 1536, false, true, RenderPipelines.ENTITY_NO_OUTLINE, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> ENTITY_SHADOW = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(OVERLAY)
				.setLayeringState(VIEW_OFFSET_Z_LAYERING)
				.createCompositeState(false);
			return create("entity_shadow", 1536, false, false, RenderPipelines.ENTITY_SHADOW, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> DRAGON_EXPLOSION_ALPHA = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(true);
			return create("entity_alpha", 1536, RenderPipelines.DRAGON_EXPLOSION_ALPHA, compositeState);
		})
	);
	private static final Function<ResourceLocation, RenderType> EYES = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderStateShard.TextureStateShard textureStateShard = new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false);
			return create(
				"eyes", 1536, false, true, RenderPipelines.EYES, RenderType.CompositeState.builder().setTextureState(textureStateShard).createCompositeState(false)
			);
		})
	);
	private static final RenderType LEASH = create(
		"leash", 1536, RenderPipelines.LEASH, RenderType.CompositeState.builder().setTextureState(NO_TEXTURE).setLightmapState(LIGHTMAP).createCompositeState(false)
	);
	private static final RenderType WATER_MASK = create(
		"water_mask", 1536, RenderPipelines.WATER_MASK, RenderType.CompositeState.builder().setTextureState(NO_TEXTURE).createCompositeState(false)
	);
	private static final RenderType ARMOR_ENTITY_GLINT = create(
		"armor_entity_glint",
		1536,
		RenderPipelines.GLINT,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ARMOR, TriState.DEFAULT, false))
			.setTexturingState(ARMOR_ENTITY_GLINT_TEXTURING)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.createCompositeState(false)
	);
	private static final RenderType GLINT_TRANSLUCENT = create(
		"glint_translucent",
		1536,
		RenderPipelines.GLINT,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, TriState.DEFAULT, false))
			.setTexturingState(GLINT_TEXTURING)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(false)
	);
	private static final RenderType GLINT = create(
		"glint",
		1536,
		RenderPipelines.GLINT,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, TriState.DEFAULT, false))
			.setTexturingState(GLINT_TEXTURING)
			.createCompositeState(false)
	);
	private static final RenderType ENTITY_GLINT = create(
		"entity_glint",
		1536,
		RenderPipelines.GLINT,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(ItemRenderer.ENCHANTED_GLINT_ITEM, TriState.DEFAULT, false))
			.setTexturingState(ENTITY_GLINT_TEXTURING)
			.createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> CRUMBLING = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> {
			RenderStateShard.TextureStateShard textureStateShard = new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false);
			return create(
				"crumbling",
				1536,
				false,
				true,
				RenderPipelines.CRUMBLING,
				RenderType.CompositeState.builder().setTextureState(textureStateShard).createCompositeState(false)
			);
		})
	);
	private static final Function<ResourceLocation, RenderType> TEXT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text",
			786432,
			false,
			false,
			RenderPipelines.TEXT,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final RenderType TEXT_BACKGROUND = create(
		"text_background",
		1536,
		false,
		true,
		RenderPipelines.TEXT_BACKGROUND,
		RenderType.CompositeState.builder().setTextureState(NO_TEXTURE).setLightmapState(LIGHTMAP).createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity",
			786432,
			false,
			false,
			RenderPipelines.TEXT_INTENSITY,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_POLYGON_OFFSET = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_polygon_offset",
			1536,
			false,
			true,
			RenderPipelines.TEXT_POLYGON_OFFSET,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY_POLYGON_OFFSET = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity_polygon_offset",
			1536,
			false,
			true,
			RenderPipelines.TEXT_INTENSITY,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TEXT_SEE_THROUGH = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_see_through",
			1536,
			false,
			false,
			RenderPipelines.TEXT_SEE_THROUGH,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final RenderType TEXT_BACKGROUND_SEE_THROUGH = create(
		"text_background_see_through",
		1536,
		false,
		true,
		RenderPipelines.TEXT_BACKGROUND_SEE_THROUGH,
		RenderType.CompositeState.builder().setTextureState(NO_TEXTURE).setLightmapState(LIGHTMAP).createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> TEXT_INTENSITY_SEE_THROUGH = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"text_intensity_see_through",
			1536,
			false,
			true,
			RenderPipelines.TEXT_INTENSITY_SEE_THROUGH,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final RenderType LIGHTNING = create(
		"lightning", 1536, false, true, RenderPipelines.LIGHTNING, RenderType.CompositeState.builder().setOutputState(WEATHER_TARGET).createCompositeState(false)
	);
	private static final RenderType DRAGON_RAYS = create(
		"dragon_rays", 1536, false, false, RenderPipelines.DRAGON_RAYS, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType DRAGON_RAYS_DEPTH = create(
		"dragon_rays_depth", 1536, false, false, RenderPipelines.DRAGON_RAYS_DEPTH, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType TRIPWIRE = create(
		"tripwire",
		1536,
		true,
		true,
		RenderPipelines.TRIPWIRE,
		RenderType.CompositeState.builder().setLightmapState(LIGHTMAP).setTextureState(BLOCK_SHEET_MIPPED).setOutputState(WEATHER_TARGET).createCompositeState(true)
	);
	private static final RenderType END_PORTAL = create(
		"end_portal",
		1536,
		false,
		false,
		RenderPipelines.END_PORTAL,
		RenderType.CompositeState.builder()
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
		1536,
		false,
		false,
		RenderPipelines.END_GATEWAY,
		RenderType.CompositeState.builder()
			.setTextureState(
				RenderStateShard.MultiTextureStateShard.builder()
					.add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
					.add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false)
					.build()
			)
			.createCompositeState(false)
	);
	public static final RenderType.CompositeRenderType LINES = create(
		"lines",
		1536,
		RenderPipelines.LINES,
		RenderType.CompositeState.builder()
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(false)
	);
	public static final RenderType.CompositeRenderType SECONDARY_BLOCK_OUTLINE = create(
		"secondary_block_outline",
		1536,
		RenderPipelines.SECONDARY_BLOCK_OUTLINE,
		RenderType.CompositeState.builder()
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(7.0)))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(false)
	);
	public static final RenderType.CompositeRenderType LINE_STRIP = create(
		"line_strip",
		1536,
		RenderPipelines.LINE_STRIP,
		RenderType.CompositeState.builder()
			.setLineState(new RenderStateShard.LineStateShard(OptionalDouble.empty()))
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.setOutputState(ITEM_ENTITY_TARGET)
			.createCompositeState(false)
	);
	private static final Function<Double, RenderType.CompositeRenderType> DEBUG_LINE_STRIP = Util.memoize(
		(Function<Double, RenderType.CompositeRenderType>)(double_ -> create(
			"debug_line_strip",
			1536,
			RenderPipelines.DEBUG_LINE_STRIP,
			RenderType.CompositeState.builder().setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(double_))).createCompositeState(false)
		))
	);
	private static final Function<Double, RenderType.CompositeRenderType> DEBUG_LINE = Util.memoize(
		(Function<Double, RenderType.CompositeRenderType>)(double_ -> create(
			"debug_line",
			1536,
			RenderPipelines.LINES,
			RenderType.CompositeState.builder().setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(double_))).createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType DEBUG_FILLED_BOX = create(
		"debug_filled_box",
		1536,
		false,
		true,
		RenderPipelines.DEBUG_FILLED_BOX,
		RenderType.CompositeState.builder().setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_QUADS = create(
		"debug_quads", 1536, false, true, RenderPipelines.DEBUG_QUADS, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_TRIANGLE_FAN = create(
		"debug_triangle_fan", 1536, false, true, RenderPipelines.DEBUG_TRIANGLE_FAN, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_STRUCTURE_QUADS = create(
		"debug_structure_quads", 1536, false, true, RenderPipelines.DEBUG_STRUCTURE_QUADS, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType DEBUG_SECTION_QUADS = create(
		"debug_section_quads",
		1536,
		false,
		true,
		RenderPipelines.DEBUG_SECTION_QUADS,
		RenderType.CompositeState.builder().setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> OPAQUE_PARTICLE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"opaque_particle",
			1536,
			false,
			false,
			RenderPipelines.OPAQUE_PARTICLE,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> TRANSLUCENT_PARTICLE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"translucent_particle",
			1536,
			false,
			false,
			RenderPipelines.TRANSLUCENT_PARTICLE,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.setOutputState(PARTICLES_TARGET)
				.setLightmapState(LIGHTMAP)
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> WEATHER_DEPTH_WRITE = createWeather(RenderPipelines.WEATHER_DEPTH_WRITE);
	private static final Function<ResourceLocation, RenderType> WEATHER_NO_DEPTH_WRITE = createWeather(RenderPipelines.WEATHER_NO_DEPTH_WRITE);
	private static final RenderType SUNRISE_SUNSET = create(
		"sunrise_sunset", 1536, false, false, RenderPipelines.SUNRISE_SUNSET, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> CELESTIAL = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"celestial",
			1536,
			false,
			false,
			RenderPipelines.CELESTIAL,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> BLOCK_SCREEN_EFFECT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"block_screen_effect",
			1536,
			false,
			false,
			RenderPipelines.BLOCK_SCREEN_EFFECT,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> FIRE_SCREEN_EFFECT = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"fire_screen_effect",
			1536,
			false,
			false,
			RenderPipelines.FIRE_SCREEN_EFFECT,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType GUI = create(
		"gui", 786432, RenderPipelines.GUI, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_OVERLAY = create(
		"gui_overlay", 1536, RenderPipelines.GUI_OVERLAY, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> GUI_TEXTURED_OVERLAY = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_textured_overlay",
			1536,
			RenderPipelines.GUI_TEXTURED_OVERLAY,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.DEFAULT, false))
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> GUI_OPAQUE_TEXTURED_BACKGROUND = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_opaque_textured_background",
			786432,
			RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType GUI_NAUSEA_OVERLAY = create(
		"gui_nausea_overlay",
		1536,
		RenderPipelines.GUI_NAUSEA_OVERLAY,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(Gui.NAUSEA_LOCATION, TriState.DEFAULT, false))
			.createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_TEXT_HIGHLIGHT = create(
		"gui_text_highlight", 1536, RenderPipelines.GUI_TEXT_HIGHLIGHT, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final RenderType.CompositeRenderType GUI_GHOST_RECIPE_OVERLAY = create(
		"gui_ghost_recipe_overlay", 1536, RenderPipelines.GUI_GHOST_RECIPE_OVERLAY, RenderType.CompositeState.builder().createCompositeState(false)
	);
	private static final Function<ResourceLocation, RenderType> GUI_TEXTURED = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"gui_textured",
			786432,
			RenderPipelines.GUI_TEXTURED,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> VIGNETTE = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"vignette",
			786432,
			RenderPipelines.VIGNETTE,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.DEFAULT, false))
				.createCompositeState(false)
		))
	);
	private static final Function<ResourceLocation, RenderType> CROSSHAIR = Util.memoize(
		(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
			"crosshair",
			786432,
			RenderPipelines.CROSSHAIR,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
				.createCompositeState(false)
		))
	);
	private static final RenderType.CompositeRenderType MOJANG_LOGO = create(
		"mojang_logo",
		786432,
		RenderPipelines.MOJANG_LOGO,
		RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(LoadingOverlay.MOJANG_STUDIOS_LOGO_LOCATION, TriState.DEFAULT, false))
			.createCompositeState(false)
	);
	private static final ImmutableList<RenderType> CHUNK_BUFFER_LAYERS = ImmutableList.of(solid(), cutoutMipped(), cutout(), translucent(), tripwire());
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

	public static RenderType translucent() {
		return TRANSLUCENT;
	}

	public static RenderType translucentMovingBlock() {
		return TRANSLUCENT_MOVING_BLOCK;
	}

	public static RenderType armorCutoutNoCull(ResourceLocation location) {
		return (RenderType)ARMOR_CUTOUT_NO_CULL.apply(location);
	}

	public static RenderType createArmorDecalCutoutNoCull(ResourceLocation id) {
		RenderType.CompositeState compositeState = RenderType.CompositeState.builder()
			.setTextureState(new RenderStateShard.TextureStateShard(id, TriState.FALSE, false))
			.setLightmapState(LIGHTMAP)
			.setOverlayState(OVERLAY)
			.setLayeringState(VIEW_OFFSET_Z_LAYERING)
			.createCompositeState(true);
		return create("armor_decal_cutout_no_cull", 1536, true, false, RenderPipelines.ARMOR_DECAL_CUTOUT_NO_CULL, compositeState);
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
		return (RenderType)EYES.apply(location);
	}

	public static RenderType breezeEyes(ResourceLocation location) {
		return (RenderType)ENTITY_TRANSLUCENT_EMISSIVE.apply(location, false);
	}

	public static RenderType breezeWind(ResourceLocation location, float u, float v) {
		return create(
			"breeze_wind",
			1536,
			false,
			true,
			RenderPipelines.BREEZE_WIND,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(location, TriState.FALSE, false))
				.setTexturingState(new RenderStateShard.OffsetTexturingStateShard(u, v))
				.setLightmapState(LIGHTMAP)
				.setOverlayState(NO_OVERLAY)
				.createCompositeState(false)
		);
	}

	public static RenderType energySwirl(ResourceLocation location, float u, float v) {
		return create(
			"energy_swirl",
			1536,
			false,
			true,
			RenderPipelines.ENERGY_SWIRL,
			RenderType.CompositeState.builder()
				.setTextureState(new RenderStateShard.TextureStateShard(location, TriState.FALSE, false))
				.setTexturingState(new RenderStateShard.OffsetTexturingStateShard(u, v))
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
		return (RenderType)RenderType.CompositeRenderType.OUTLINE.apply(location, false);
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

	public static RenderType tripwire() {
		return TRIPWIRE;
	}

	public static RenderType endPortal() {
		return END_PORTAL;
	}

	public static RenderType endGateway() {
		return END_GATEWAY;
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

	public static RenderType debugLine(double width) {
		return (RenderType)DEBUG_LINE.apply(width);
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

	public static RenderType opaqueParticle(ResourceLocation texture) {
		return (RenderType)OPAQUE_PARTICLE.apply(texture);
	}

	public static RenderType translucentParticle(ResourceLocation texture) {
		return (RenderType)TRANSLUCENT_PARTICLE.apply(texture);
	}

	private static Function<ResourceLocation, RenderType> createWeather(RenderPipeline renderPipeline) {
		return Util.memoize(
			(Function<ResourceLocation, RenderType>)(resourceLocation -> create(
				"weather",
				1536,
				false,
				false,
				renderPipeline,
				RenderType.CompositeState.builder()
					.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
					.setOutputState(WEATHER_TARGET)
					.setLightmapState(LIGHTMAP)
					.createCompositeState(false)
			))
		);
	}

	public static RenderType weather(ResourceLocation texture, boolean depthWrite) {
		return (RenderType)(depthWrite ? WEATHER_DEPTH_WRITE : WEATHER_NO_DEPTH_WRITE).apply(texture);
	}

	public static RenderType sunriseSunset() {
		return SUNRISE_SUNSET;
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

	public RenderType(String name, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
		super(name, setupState, clearState);
		this.bufferSize = bufferSize;
		this.affectsCrumbling = affectsCrumbling;
		this.sortOnUpload = sortOnUpload;
	}

	static RenderType.CompositeRenderType create(String name, int bufferSize, RenderPipeline renderPipeline, RenderType.CompositeState state) {
		return create(name, bufferSize, false, false, renderPipeline, state);
	}

	private static RenderType.CompositeRenderType create(
		String name, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderPipeline renderPipeline, RenderType.CompositeState state
	) {
		return new RenderType.CompositeRenderType(name, bufferSize, affectsCrumbling, sortOnUpload, renderPipeline, state);
	}

	public abstract void draw(MeshData meshData);

	public abstract RenderTarget getRenderTarget();

	public abstract RenderPipeline getRenderPipeline();

	public static List<RenderType> chunkBufferLayers() {
		return CHUNK_BUFFER_LAYERS;
	}

	public int bufferSize() {
		return this.bufferSize;
	}

	public abstract VertexFormat format();

	public abstract VertexFormat.Mode mode();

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
		return !this.mode().connectedPrimitives;
	}

	public boolean sortOnUpload() {
		return this.sortOnUpload;
	}

	@Environment(EnvType.CLIENT)
	static final class CompositeRenderType extends RenderType {
		static final BiFunction<ResourceLocation, Boolean, RenderType> OUTLINE = Util.memoize(
			(BiFunction<ResourceLocation, Boolean, RenderType>)((resourceLocation, boolean_) -> RenderType.create(
				"outline",
				1536,
				boolean_ ? RenderPipelines.OUTLINE_CULL : RenderPipelines.OUTLINE_NO_CULL,
				RenderType.CompositeState.builder()
					.setTextureState(new RenderStateShard.TextureStateShard(resourceLocation, TriState.FALSE, false))
					.setOutputState(OUTLINE_TARGET)
					.createCompositeState(RenderType.OutlineProperty.IS_OUTLINE)
			))
		);
		private final RenderType.CompositeState state;
		private final RenderPipeline renderPipeline;
		private final Optional<RenderType> outline;
		private final boolean isOutline;

		CompositeRenderType(
			String name, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderPipeline renderPipeline, RenderType.CompositeState state
		) {
			super(
				name,
				bufferSize,
				affectsCrumbling,
				sortOnUpload,
				() -> state.states.forEach(RenderStateShard::setupRenderState),
				() -> state.states.forEach(RenderStateShard::clearRenderState)
			);
			this.state = state;
			this.renderPipeline = renderPipeline;
			this.outline = state.outlineProperty == RenderType.OutlineProperty.AFFECTS_OUTLINE
				? state.textureState.cutoutTexture().map(resourceLocation -> (RenderType)OUTLINE.apply(resourceLocation, renderPipeline.isCull()))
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

		@Override
		public RenderPipeline getRenderPipeline() {
			return this.renderPipeline;
		}

		@Override
		public VertexFormat format() {
			return this.renderPipeline.getVertexFormat();
		}

		@Override
		public VertexFormat.Mode mode() {
			return this.renderPipeline.getVertexFormatMode();
		}

		@Override
		public void draw(MeshData meshData) {
			RenderPipeline renderPipeline = this.getRenderPipeline();
			this.setupRenderState();
			MeshData var3 = meshData;

			try {
				GpuBuffer gpuBuffer = renderPipeline.getVertexFormat().uploadImmediateVertexBuffer(meshData.vertexBuffer());
				GpuBuffer gpuBuffer2;
				VertexFormat.IndexType indexType;
				if (meshData.indexBuffer() == null) {
					RenderSystem.AutoStorageIndexBuffer autoStorageIndexBuffer = RenderSystem.getSequentialBuffer(meshData.drawState().mode());
					gpuBuffer2 = autoStorageIndexBuffer.getBuffer(meshData.drawState().indexCount());
					indexType = autoStorageIndexBuffer.type();
				} else {
					gpuBuffer2 = renderPipeline.getVertexFormat().uploadImmediateIndexBuffer(meshData.indexBuffer());
					indexType = meshData.drawState().indexType();
				}

				RenderTarget renderTarget = this.state.outputState.getRenderTarget();

				try (RenderPass renderPass = RenderSystem.getDevice()
						.createCommandEncoder()
						.createRenderPass(
							renderTarget.getColorTexture(), OptionalInt.empty(), renderTarget.useDepth ? renderTarget.getDepthTexture() : null, OptionalDouble.empty()
						)) {
					renderPass.setPipeline(renderPipeline);
					renderPass.setVertexBuffer(0, gpuBuffer);
					if (RenderSystem.SCISSOR_STATE.isEnabled()) {
						renderPass.enableScissor(RenderSystem.SCISSOR_STATE);
					}

					for (int i = 0; i < 12; i++) {
						GpuTexture gpuTexture = RenderSystem.getShaderTexture(i);
						if (gpuTexture != null) {
							renderPass.bindSampler("Sampler" + i, gpuTexture);
						}
					}

					renderPass.setIndexBuffer(gpuBuffer2, indexType);
					renderPass.drawIndexed(0, meshData.drawState().indexCount());
				}
			} catch (Throwable var14) {
				if (meshData != null) {
					try {
						var3.close();
					} catch (Throwable var11) {
						var14.addSuppressed(var11);
					}
				}

				throw var14;
			}

			if (meshData != null) {
				meshData.close();
			}

			this.clearRenderState();
		}

		@Override
		public RenderTarget getRenderTarget() {
			return this.state.outputState.getRenderTarget();
		}

		@Override
		public String toString() {
			return "RenderType[" + this.name + ":" + this.state + "]";
		}
	}

	@Environment(EnvType.CLIENT)
	protected static final class CompositeState {
		final RenderStateShard.EmptyTextureStateShard textureState;
		final RenderStateShard.OutputStateShard outputState;
		final RenderType.OutlineProperty outlineProperty;
		final ImmutableList<RenderStateShard> states;

		CompositeState(
			RenderStateShard.EmptyTextureStateShard textureState,
			RenderStateShard.LightmapStateShard lightmapState,
			RenderStateShard.OverlayStateShard overlayState,
			RenderStateShard.LayeringStateShard layeringState,
			RenderStateShard.OutputStateShard outputState,
			RenderStateShard.TexturingStateShard texturingState,
			RenderStateShard.LineStateShard lineState,
			RenderType.OutlineProperty outlineProperty
		) {
			this.textureState = textureState;
			this.outputState = outputState;
			this.outlineProperty = outlineProperty;
			this.states = ImmutableList.of(textureState, lightmapState, overlayState, layeringState, outputState, texturingState, lineState);
		}

		public String toString() {
			return "CompositeState[" + this.states + ", outlineProperty=" + this.outlineProperty + "]";
		}

		public static CompositeStateBuilder builder() {
			return new CompositeStateBuilder();
		}
	}

	@Environment(EnvType.CLIENT)
	protected static enum OutlineProperty {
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
