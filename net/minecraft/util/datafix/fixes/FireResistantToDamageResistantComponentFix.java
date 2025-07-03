package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class FireResistantToDamageResistantComponentFix extends ItemStackComponentRemainderFix {
	public FireResistantToDamageResistantComponentFix(Schema schema) {
		super(schema, "FireResistantToDamageResistantComponentFix", "minecraft:fire_resistant", "minecraft:damage_resistant");
	}

	@Override
	protected <T> Dynamic<T> fixComponent(Dynamic<T> tag) {
		return tag.emptyMap().set("types", tag.createString("#minecraft:is_fire"));
	}
}
