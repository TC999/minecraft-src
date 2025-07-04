package net.minecraft.world.phys.shapes;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;

public final class CubeVoxelShape extends VoxelShape {
	protected CubeVoxelShape(DiscreteVoxelShape discreteVoxelShape) {
		super(discreteVoxelShape);
	}

	@Override
	public DoubleList getCoords(Axis axis) {
		return new CubePointRange(this.shape.getSize(axis));
	}

	@Override
	protected int findIndex(Axis axis, double position) {
		int i = this.shape.getSize(axis);
		return Mth.floor(Mth.clamp(position * i, -1.0, (double)i));
	}
}
