package net.minecraft.client.gui.screens.inventory.tooltip;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public interface ClientTooltipComponent {
	static ClientTooltipComponent create(FormattedCharSequence text) {
		return new ClientTextTooltip(text);
	}

	static ClientTooltipComponent create(TooltipComponent visualTooltipComponent) {
		if (visualTooltipComponent instanceof BundleTooltip bundleTooltip) {
			return new ClientBundleTooltip(bundleTooltip.contents());
		} else if (visualTooltipComponent instanceof ClientActivePlayersTooltip.ActivePlayersTooltip activePlayersTooltip) {
			return new ClientActivePlayersTooltip(activePlayersTooltip);
		} else {
			throw new IllegalArgumentException("Unknown TooltipComponent");
		}
	}

	int getHeight();

	int getWidth(Font font);

	default void renderText(Font font, int mouseX, int mouseY, Matrix4f matrix, MultiBufferSource.BufferSource bufferSource) {
	}

	default void renderImage(Font font, int x, int y, GuiGraphics guiGraphics) {
	}
}
