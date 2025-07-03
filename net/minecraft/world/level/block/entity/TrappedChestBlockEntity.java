package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class TrappedChestBlockEntity extends ChestBlockEntity {
	public TrappedChestBlockEntity(BlockPos blockPos, BlockState blockState) {
		super(BlockEntityType.TRAPPED_CHEST, blockPos, blockState);
	}

	@Override
	protected void signalOpenCount(Level level, BlockPos pos, BlockState state, int eventId, int eventParam) {
		super.signalOpenCount(level, pos, state, eventId, eventParam);
		if (eventId != eventParam) {
			Block block = state.getBlock();
			level.updateNeighborsAt(pos, block);
			level.updateNeighborsAt(pos.below(), block);
		}
	}
}
