package net.minecraft.client.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.Zombie;

@Environment(EnvType.CLIENT)
public class ZombieModel<T extends Zombie> extends AbstractZombieModel<T> {
	public ZombieModel(ModelPart root) {
		super(root);
	}

	public boolean isAggressive(T entity) {
		return entity.isAggressive();
	}
}
