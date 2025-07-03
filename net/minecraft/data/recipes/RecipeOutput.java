package net.minecraft.data.recipes;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

public interface RecipeOutput {
	void accept(ResourceLocation location, Recipe<?> recipe, @Nullable AdvancementHolder advancement);

	Advancement.Builder advancement();
}
