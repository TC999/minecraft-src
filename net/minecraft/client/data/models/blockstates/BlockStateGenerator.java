package net.minecraft.client.data.models.blockstates;

import com.google.gson.JsonElement;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.level.block.Block;

@Environment(EnvType.CLIENT)
public interface BlockStateGenerator extends Supplier<JsonElement> {
	Block getBlock();
}
