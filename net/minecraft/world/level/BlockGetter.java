package net.minecraft.world.level;

import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public interface BlockGetter extends LevelHeightAccessor {
	int MAX_BLOCK_ITERATIONS_ALONG_TRAVEL = 16;

	@Nullable
	BlockEntity getBlockEntity(BlockPos pos);

	default <T extends BlockEntity> Optional<T> getBlockEntity(BlockPos pos, BlockEntityType<T> blockEntityType) {
		BlockEntity blockEntity = this.getBlockEntity(pos);
		return blockEntity != null && blockEntity.getType() == blockEntityType ? Optional.of(blockEntity) : Optional.empty();
	}

	BlockState getBlockState(BlockPos pos);

	FluidState getFluidState(BlockPos pos);

	default int getLightEmission(BlockPos pos) {
		return this.getBlockState(pos).getLightEmission();
	}

	default Stream<BlockState> getBlockStates(AABB area) {
		return BlockPos.betweenClosedStream(area).map(this::getBlockState);
	}

	default BlockHitResult isBlockInLine(ClipBlockStateContext context) {
		return traverseBlocks(
			context.getFrom(),
			context.getTo(),
			context,
			(clipBlockStateContext, blockPos) -> {
				BlockState blockState = this.getBlockState(blockPos);
				Vec3 vec3 = clipBlockStateContext.getFrom().subtract(clipBlockStateContext.getTo());
				return clipBlockStateContext.isTargetBlock().test(blockState)
					? new BlockHitResult(
						clipBlockStateContext.getTo(), Direction.getApproximateNearest(vec3.x, vec3.y, vec3.z), BlockPos.containing(clipBlockStateContext.getTo()), false
					)
					: null;
			},
			clipBlockStateContext -> {
				Vec3 vec3 = clipBlockStateContext.getFrom().subtract(clipBlockStateContext.getTo());
				return BlockHitResult.miss(
					clipBlockStateContext.getTo(), Direction.getApproximateNearest(vec3.x, vec3.y, vec3.z), BlockPos.containing(clipBlockStateContext.getTo())
				);
			}
		);
	}

	/**
	 * Checks if there's block between {@code from} and {@code to} of context.
	 * This uses the collision shape of provided block.
	 */
	default BlockHitResult clip(ClipContext context) {
		return traverseBlocks(context.getFrom(), context.getTo(), context, (clipContext, blockPos) -> {
			BlockState blockState = this.getBlockState(blockPos);
			FluidState fluidState = this.getFluidState(blockPos);
			Vec3 vec3 = clipContext.getFrom();
			Vec3 vec32 = clipContext.getTo();
			VoxelShape voxelShape = clipContext.getBlockShape(blockState, this, blockPos);
			BlockHitResult blockHitResult = this.clipWithInteractionOverride(vec3, vec32, blockPos, voxelShape, blockState);
			VoxelShape voxelShape2 = clipContext.getFluidShape(fluidState, this, blockPos);
			BlockHitResult blockHitResult2 = voxelShape2.clip(vec3, vec32, blockPos);
			double d = blockHitResult == null ? Double.MAX_VALUE : clipContext.getFrom().distanceToSqr(blockHitResult.getLocation());
			double e = blockHitResult2 == null ? Double.MAX_VALUE : clipContext.getFrom().distanceToSqr(blockHitResult2.getLocation());
			return d <= e ? blockHitResult : blockHitResult2;
		}, clipContext -> {
			Vec3 vec3 = clipContext.getFrom().subtract(clipContext.getTo());
			return BlockHitResult.miss(clipContext.getTo(), Direction.getApproximateNearest(vec3.x, vec3.y, vec3.z), BlockPos.containing(clipContext.getTo()));
		});
	}

	@Nullable
	default BlockHitResult clipWithInteractionOverride(Vec3 startVec, Vec3 endVec, BlockPos pos, VoxelShape shape, BlockState state) {
		BlockHitResult blockHitResult = shape.clip(startVec, endVec, pos);
		if (blockHitResult != null) {
			BlockHitResult blockHitResult2 = state.getInteractionShape(this, pos).clip(startVec, endVec, pos);
			if (blockHitResult2 != null && blockHitResult2.getLocation().subtract(startVec).lengthSqr() < blockHitResult.getLocation().subtract(startVec).lengthSqr()) {
				return blockHitResult.withDirection(blockHitResult2.getDirection());
			}
		}

		return blockHitResult;
	}

	default double getBlockFloorHeight(VoxelShape shape, Supplier<VoxelShape> belowShapeSupplier) {
		if (!shape.isEmpty()) {
			return shape.max(Direction.Axis.Y);
		} else {
			double d = ((VoxelShape)belowShapeSupplier.get()).max(Direction.Axis.Y);
			return d >= 1.0 ? d - 1.0 : Double.NEGATIVE_INFINITY;
		}
	}

	default double getBlockFloorHeight(BlockPos pos) {
		return this.getBlockFloorHeight(this.getBlockState(pos).getCollisionShape(this, pos), () -> {
			BlockPos blockPos2 = pos.below();
			return this.getBlockState(blockPos2).getCollisionShape(this, blockPos2);
		});
	}

	static <T, C> T traverseBlocks(Vec3 from, Vec3 to, C context, BiFunction<C, BlockPos, T> tester, Function<C, T> onFail) {
		if (from.equals(to)) {
			return (T)onFail.apply(context);
		} else {
			double d = Mth.lerp(-1.0E-7, to.x, from.x);
			double e = Mth.lerp(-1.0E-7, to.y, from.y);
			double f = Mth.lerp(-1.0E-7, to.z, from.z);
			double g = Mth.lerp(-1.0E-7, from.x, to.x);
			double h = Mth.lerp(-1.0E-7, from.y, to.y);
			double i = Mth.lerp(-1.0E-7, from.z, to.z);
			int j = Mth.floor(g);
			int k = Mth.floor(h);
			int l = Mth.floor(i);
			BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos(j, k, l);
			T object = (T)tester.apply(context, mutableBlockPos);
			if (object != null) {
				return object;
			} else {
				double m = d - g;
				double n = e - h;
				double o = f - i;
				int p = Mth.sign(m);
				int q = Mth.sign(n);
				int r = Mth.sign(o);
				double s = p == 0 ? Double.MAX_VALUE : p / m;
				double t = q == 0 ? Double.MAX_VALUE : q / n;
				double u = r == 0 ? Double.MAX_VALUE : r / o;
				double v = s * (p > 0 ? 1.0 - Mth.frac(g) : Mth.frac(g));
				double w = t * (q > 0 ? 1.0 - Mth.frac(h) : Mth.frac(h));
				double x = u * (r > 0 ? 1.0 - Mth.frac(i) : Mth.frac(i));

				while (v <= 1.0 || w <= 1.0 || x <= 1.0) {
					if (v < w) {
						if (v < x) {
							j += p;
							v += s;
						} else {
							l += r;
							x += u;
						}
					} else if (w < x) {
						k += q;
						w += t;
					} else {
						l += r;
						x += u;
					}

					T object2 = (T)tester.apply(context, mutableBlockPos.set(j, k, l));
					if (object2 != null) {
						return object2;
					}
				}

				return (T)onFail.apply(context);
			}
		}
	}

	static Iterable<BlockPos> boxTraverseBlocks(Vec3 vec3, Vec3 vec32, AABB aABB) {
		Vec3 vec33 = vec32.subtract(vec3);
		Iterable<BlockPos> iterable = BlockPos.betweenClosed(aABB);
		if (vec33.lengthSqr() < Mth.square(0.99999F)) {
			return iterable;
		} else {
			Set<BlockPos> set = new ObjectLinkedOpenHashSet<>();
			Vec3 vec34 = vec33.normalize().scale(1.0E-7);
			Vec3 vec35 = aABB.getMinPosition().add(vec34);
			Vec3 vec36 = aABB.getMinPosition().subtract(vec33).subtract(vec34);
			addCollisionsAlongTravel(set, vec36, vec35, aABB);

			for (BlockPos blockPos : iterable) {
				set.add(blockPos.immutable());
			}

			return set;
		}
	}

	private static void addCollisionsAlongTravel(Set<BlockPos> set, Vec3 vec3, Vec3 vec32, AABB aABB) {
		Vec3 vec33 = vec32.subtract(vec3);
		int i = Mth.floor(vec3.x);
		int j = Mth.floor(vec3.y);
		int k = Mth.floor(vec3.z);
		int l = Mth.sign(vec33.x);
		int m = Mth.sign(vec33.y);
		int n = Mth.sign(vec33.z);
		double d = l == 0 ? Double.MAX_VALUE : l / vec33.x;
		double e = m == 0 ? Double.MAX_VALUE : m / vec33.y;
		double f = n == 0 ? Double.MAX_VALUE : n / vec33.z;
		double g = d * (l > 0 ? 1.0 - Mth.frac(vec3.x) : Mth.frac(vec3.x));
		double h = e * (m > 0 ? 1.0 - Mth.frac(vec3.y) : Mth.frac(vec3.y));
		double o = f * (n > 0 ? 1.0 - Mth.frac(vec3.z) : Mth.frac(vec3.z));
		int p = 0;

		while (g <= 1.0 || h <= 1.0 || o <= 1.0) {
			if (g < h) {
				if (g < o) {
					i += l;
					g += d;
				} else {
					k += n;
					o += f;
				}
			} else if (h < o) {
				j += m;
				h += e;
			} else {
				k += n;
				o += f;
			}

			if (p++ > 16) {
				break;
			}

			Optional<Vec3> optional = AABB.clip(i, j, k, i + 1, j + 1, k + 1, vec3, vec32);
			if (!optional.isEmpty()) {
				Vec3 vec34 = (Vec3)optional.get();
				double q = Mth.clamp(vec34.x, i + 1.0E-5F, i + 1.0 - 1.0E-5F);
				double r = Mth.clamp(vec34.y, j + 1.0E-5F, j + 1.0 - 1.0E-5F);
				double s = Mth.clamp(vec34.z, k + 1.0E-5F, k + 1.0 - 1.0E-5F);
				int t = Mth.floor(q + aABB.getXsize());
				int u = Mth.floor(r + aABB.getYsize());
				int v = Mth.floor(s + aABB.getZsize());

				for (int w = i; w <= t; w++) {
					for (int x = j; x <= u; x++) {
						for (int y = k; y <= v; y++) {
							set.add(new BlockPos(w, x, y));
						}
					}
				}
			}
		}
	}
}
