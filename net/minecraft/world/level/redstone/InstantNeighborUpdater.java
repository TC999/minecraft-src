package net.minecraft.world.level.redstone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class InstantNeighborUpdater implements NeighborUpdater {
	private final Level level;

	public InstantNeighborUpdater(Level level) {
		this.level = level;
	}

	@Override
	public void shapeUpdate(Direction direction, BlockState state, BlockPos pos, BlockPos neighborPos, int flags, int recursionLevel) {
		NeighborUpdater.executeShapeUpdate(this.level, direction, pos, neighborPos, state, flags, recursionLevel - 1);
	}

	@Override
	public void neighborChanged(BlockPos blockPos, Block block, @Nullable Orientation orientation) {
		BlockState blockState = this.level.getBlockState(blockPos);
		this.neighborChanged(blockState, blockPos, block, orientation, false);
	}

	@Override
	public void neighborChanged(BlockState blockState, BlockPos blockPos, Block block, @Nullable Orientation orientation, boolean bl) {
		NeighborUpdater.executeUpdate(this.level, blockState, blockPos, block, orientation, bl);
	}
}
