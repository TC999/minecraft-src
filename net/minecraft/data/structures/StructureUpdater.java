package net.minecraft.data.structures;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.structures.SnbtToNbt.Filter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

public class StructureUpdater implements Filter {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String PREFIX = PackType.SERVER_DATA.getDirectory() + "/minecraft/structure/";

	@Override
	public CompoundTag apply(String string, CompoundTag compoundTag) {
		return string.startsWith(PREFIX) ? update(string, compoundTag) : compoundTag;
	}

	public static CompoundTag update(String structureLocationPath, CompoundTag tag) {
		StructureTemplate structureTemplate = new StructureTemplate();
		int i = NbtUtils.getDataVersion(tag, 500);
		int j = 4292;
		if (i < 4292) {
			LOGGER.warn("SNBT Too old, do not forget to update: {} < {}: {}", i, 4292, structureLocationPath);
		}

		CompoundTag compoundTag = DataFixTypes.STRUCTURE.updateToCurrentVersion(DataFixers.getDataFixer(), tag, i);
		structureTemplate.load(BuiltInRegistries.BLOCK, compoundTag);
		return structureTemplate.save(new CompoundTag());
	}
}
