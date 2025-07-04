package net.minecraft.client.resources.model;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.core.BlockMath;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

@Environment(EnvType.CLIENT)
public enum BlockModelRotation implements ModelState {
	X0_Y0(Quadrant.R0, Quadrant.R0),
	X0_Y90(Quadrant.R0, Quadrant.R90),
	X0_Y180(Quadrant.R0, Quadrant.R180),
	X0_Y270(Quadrant.R0, Quadrant.R270),
	X90_Y0(Quadrant.R90, Quadrant.R0),
	X90_Y90(Quadrant.R90, Quadrant.R90),
	X90_Y180(Quadrant.R90, Quadrant.R180),
	X90_Y270(Quadrant.R90, Quadrant.R270),
	X180_Y0(Quadrant.R180, Quadrant.R0),
	X180_Y90(Quadrant.R180, Quadrant.R90),
	X180_Y180(Quadrant.R180, Quadrant.R180),
	X180_Y270(Quadrant.R180, Quadrant.R270),
	X270_Y0(Quadrant.R270, Quadrant.R0),
	X270_Y90(Quadrant.R270, Quadrant.R90),
	X270_Y180(Quadrant.R270, Quadrant.R180),
	X270_Y270(Quadrant.R270, Quadrant.R270);

	private static final BlockModelRotation[][] XY_TABLE = Util.make(
		new BlockModelRotation[Quadrant.values().length][Quadrant.values().length], blockModelRotations -> {
			for (BlockModelRotation blockModelRotation : values()) {
				blockModelRotations[blockModelRotation.xRotation.ordinal()][blockModelRotation.yRotation.ordinal()] = blockModelRotation;
			}
		}
	);
	private final Quadrant xRotation;
	private final Quadrant yRotation;
	final Transformation transformation;
	private final OctahedralGroup actualRotation;
	final Map<Direction, Matrix4fc> faceMapping = new EnumMap(Direction.class);
	final Map<Direction, Matrix4fc> inverseFaceMapping = new EnumMap(Direction.class);
	private final BlockModelRotation.WithUvLock withUvLock = new BlockModelRotation.WithUvLock(this);

	private BlockModelRotation(final Quadrant xRotation, final Quadrant yRotation) {
		this.xRotation = xRotation;
		this.yRotation = yRotation;
		this.actualRotation = OctahedralGroup.fromXYAngles(xRotation, yRotation);
		if (this.actualRotation != OctahedralGroup.IDENTITY) {
			this.transformation = new Transformation(new Matrix4f(this.actualRotation.transformation()));
		} else {
			this.transformation = Transformation.identity();
		}

		for (Direction direction : Direction.values()) {
			Matrix4fc matrix4fc = BlockMath.getFaceTransformation(this.transformation, direction).getMatrix();
			this.faceMapping.put(direction, matrix4fc);
			this.inverseFaceMapping.put(direction, matrix4fc.invertAffine(new Matrix4f()));
		}
	}

	@Override
	public Transformation transformation() {
		return this.transformation;
	}

	public static BlockModelRotation by(Quadrant xRot, Quadrant yRot) {
		return XY_TABLE[xRot.ordinal()][yRot.ordinal()];
	}

	public OctahedralGroup actualRotation() {
		return this.actualRotation;
	}

	public ModelState withUvLock() {
		return this.withUvLock;
	}

	@Environment(EnvType.CLIENT)
	record WithUvLock(BlockModelRotation parent) implements ModelState {
		@Override
		public Transformation transformation() {
			return this.parent.transformation;
		}

		@Override
		public Matrix4fc faceTransformation(Direction facing) {
			return (Matrix4fc)this.parent.faceMapping.getOrDefault(facing, NO_TRANSFORM);
		}

		@Override
		public Matrix4fc inverseFaceTransformation(Direction facing) {
			return (Matrix4fc)this.parent.inverseFaceMapping.getOrDefault(facing, NO_TRANSFORM);
		}
	}
}
