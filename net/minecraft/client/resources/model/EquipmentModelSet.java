package net.minecraft.client.resources.model;

import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.equipment.EquipmentModel;

@Environment(EnvType.CLIENT)
public class EquipmentModelSet extends SimpleJsonResourceReloadListener<EquipmentModel> {
	public static final EquipmentModel MISSING_MODEL = new EquipmentModel(Map.of());
	private Map<ResourceLocation, EquipmentModel> models = Map.of();

	public EquipmentModelSet() {
		super(EquipmentModel.CODEC, "models/equipment");
	}

	protected void apply(Map<ResourceLocation, EquipmentModel> object, ResourceManager resourceManager, ProfilerFiller profiler) {
		this.models = Map.copyOf(object);
	}

	public EquipmentModel get(ResourceLocation name) {
		return (EquipmentModel)this.models.getOrDefault(name, MISSING_MODEL);
	}
}
