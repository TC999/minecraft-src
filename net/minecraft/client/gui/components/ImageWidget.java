package net.minecraft.client.gui.components;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public abstract class ImageWidget extends AbstractWidget {
	ImageWidget(int x, int y, int width, int height) {
		super(x, y, width, height, CommonComponents.EMPTY);
	}

	public static ImageWidget texture(int width, int height, ResourceLocation texture, int textureWidth, int textureHeight) {
		return new ImageWidget.Texture(0, 0, width, height, texture, textureWidth, textureHeight);
	}

	public static ImageWidget sprite(int width, int height, ResourceLocation sprite) {
		return new ImageWidget.Sprite(0, 0, width, height, sprite);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
	}

	@Override
	public void playDownSound(SoundManager handler) {
	}

	@Override
	public boolean isActive() {
		return false;
	}

	@Nullable
	@Override
	public ComponentPath nextFocusPath(FocusNavigationEvent event) {
		return null;
	}

	@Environment(EnvType.CLIENT)
	static class Sprite extends ImageWidget {
		private final ResourceLocation sprite;

		public Sprite(int x, int y, int width, int height, ResourceLocation sprite) {
			super(x, y, width, height);
			this.sprite = sprite;
		}

		@Override
		public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
			guiGraphics.blitSprite(RenderType::guiTextured, this.sprite, this.getX(), this.getY(), this.getWidth(), this.getHeight());
		}
	}

	@Environment(EnvType.CLIENT)
	static class Texture extends ImageWidget {
		private final ResourceLocation texture;
		private final int textureWidth;
		private final int textureHeight;

		public Texture(int x, int y, int width, int height, ResourceLocation texture, int textureWidth, int textureHeight) {
			super(x, y, width, height);
			this.texture = texture;
			this.textureWidth = textureWidth;
			this.textureHeight = textureHeight;
		}

		@Override
		protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
			guiGraphics.blit(
				RenderType::guiTextured, this.texture, this.getX(), this.getY(), 0.0F, 0.0F, this.getWidth(), this.getHeight(), this.textureWidth, this.textureHeight
			);
		}
	}
}
