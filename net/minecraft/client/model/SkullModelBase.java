package net.minecraft.client.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;

@Environment(EnvType.CLIENT)
public abstract class SkullModelBase extends Model {
	public SkullModelBase(ModelPart modelPart) {
		super(modelPart, RenderType::entityTranslucent);
	}

	public abstract void setupAnim(float mouthAnimation, float yRot, float xRot);
}
