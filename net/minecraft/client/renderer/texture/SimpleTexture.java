package net.minecraft.client.renderer.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

@Environment(EnvType.CLIENT)
public class SimpleTexture extends AbstractTexture {
	static final Logger LOGGER = LogUtils.getLogger();
	protected final ResourceLocation location;

	public SimpleTexture(ResourceLocation location) {
		this.location = location;
	}

	@Override
	public void load(ResourceManager resourceManager) throws IOException {
		SimpleTexture.TextureImage textureImage = this.getTextureImage(resourceManager);
		textureImage.throwIfError();
		TextureMetadataSection textureMetadataSection = textureImage.getTextureMetadata();
		boolean bl;
		if (textureMetadataSection != null) {
			this.defaultBlur = textureMetadataSection.isBlur();
			bl = textureMetadataSection.isClamp();
		} else {
			this.defaultBlur = false;
			bl = false;
		}

		NativeImage nativeImage = textureImage.getImage();
		if (!RenderSystem.isOnRenderThreadOrInit()) {
			RenderSystem.recordRenderCall(() -> this.doLoad(nativeImage, this.defaultBlur, bl));
		} else {
			this.doLoad(nativeImage, this.defaultBlur, bl);
		}
	}

	private void doLoad(NativeImage image, boolean blur, boolean clamp) {
		TextureUtil.prepareImage(this.getId(), 0, image.getWidth(), image.getHeight());
		image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), blur, clamp, false, true);
	}

	protected SimpleTexture.TextureImage getTextureImage(ResourceManager resourceManager) {
		return SimpleTexture.TextureImage.load(resourceManager, this.location);
	}

	@Environment(EnvType.CLIENT)
	protected static class TextureImage implements Closeable {
		@Nullable
		private final TextureMetadataSection metadata;
		@Nullable
		private final NativeImage image;
		@Nullable
		private final IOException exception;

		public TextureImage(IOException exception) {
			this.exception = exception;
			this.metadata = null;
			this.image = null;
		}

		public TextureImage(@Nullable TextureMetadataSection metadata, NativeImage image) {
			this.exception = null;
			this.metadata = metadata;
			this.image = image;
		}

		public static SimpleTexture.TextureImage load(ResourceManager resourceManager, ResourceLocation location) {
			try {
				Resource resource = resourceManager.getResourceOrThrow(location);
				InputStream inputStream = resource.open();

				NativeImage nativeImage;
				try {
					nativeImage = NativeImage.read(inputStream);
				} catch (Throwable var9) {
					if (inputStream != null) {
						try {
							inputStream.close();
						} catch (Throwable var7) {
							var9.addSuppressed(var7);
						}
					}

					throw var9;
				}

				if (inputStream != null) {
					inputStream.close();
				}

				TextureMetadataSection textureMetadataSection = null;

				try {
					textureMetadataSection = (TextureMetadataSection)resource.metadata().getSection(TextureMetadataSection.SERIALIZER).orElse(null);
				} catch (RuntimeException var8) {
					SimpleTexture.LOGGER.warn("Failed reading metadata of: {}", location, var8);
				}

				return new SimpleTexture.TextureImage(textureMetadataSection, nativeImage);
			} catch (IOException var10) {
				return new SimpleTexture.TextureImage(var10);
			}
		}

		@Nullable
		public TextureMetadataSection getTextureMetadata() {
			return this.metadata;
		}

		public NativeImage getImage() throws IOException {
			if (this.exception != null) {
				throw this.exception;
			} else {
				return this.image;
			}
		}

		public void close() {
			if (this.image != null) {
				this.image.close();
			}
		}

		public void throwIfError() throws IOException {
			if (this.exception != null) {
				throw this.exception;
			}
		}
	}
}
