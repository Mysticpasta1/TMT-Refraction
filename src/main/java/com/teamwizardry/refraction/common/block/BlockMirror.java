package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.IPrecision;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.ILaserTrace;
import com.teamwizardry.refraction.common.tile.TileMirror;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Mirror block. <b>Reference port</b> demonstrating the 1.20.1 {@link Block} + {@link EntityBlock}
 * idioms every other Refraction block follows:
 *
 * <ul>
 *   <li>{@code Material} is gone; construction takes a {@link BlockBehaviour.Properties} chain
 *       ({@code .strength(...)}, {@code .sound(...)}, {@code .noOcclusion()}, {@code .randomTicks()}).</li>
 *   <li>{@code createTileEntity} -> {@link #newBlockEntity(BlockPos, BlockState)}; ticking comes
 *       from {@link #getTicker}.</li>
 *   <li>{@code neighborChanged} redstone checks use {@link Level#hasNeighborSignal} /
 *       {@link Level#getBestNeighborSignal}; {@code updateTick} -> {@link #randomTick}.</li>
 *   <li>The render layer (CUTOUT) is registered client-side in {@code ClientSetup} via
 *       {@code ItemBlockRenderTypes.setRenderLayer}, not on the block.</li>
 *   <li>Tooltips move to {@code appendHoverText}; place logic to {@link #setPlacedBy}.</li>
 * </ul>
 */
public class BlockMirror extends Block implements EntityBlock, ILaserTrace, IPrecision, ILightSink {

	public BlockMirror(BlockBehaviour.Properties properties) {
		super(properties
				.strength(1F)
				.sound(BlockSoundSets.METAL)
				.noOcclusion()
				.randomTicks());
	}

	@Nullable
	private TileMirror getTE(Level world, BlockPos pos) {
		BlockEntity be = world.getBlockEntity(pos);
		return be instanceof TileMirror ? (TileMirror) be : null;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileMirror(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.MIRROR.get() ? (lvl, pos, st, be) -> TileMirror.tick(lvl, pos, st, (TileMirror) be) : null;
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		TileMirror te = getTE(world, pos);
		if (te == null) return true;
		te.handle(beam);
		return true;
	}

	@Override
	public float getRotX(Level worldIn, BlockPos pos) {
		TileMirror te = getTE(worldIn, pos);
		return te == null ? 0 : te.getRotX();
	}

	@Override
	public void setRotX(Level worldIn, BlockPos pos, float x) {
		TileMirror te = getTE(worldIn, pos);
		if (te != null) te.setRotX(x);
	}

	@Override
	public float getRotY(Level worldIn, BlockPos pos) {
		TileMirror te = getTE(worldIn, pos);
		return te == null ? 0 : te.getRotY();
	}

	@Override
	public void setRotY(Level worldIn, BlockPos pos, float y) {
		TileMirror te = getTE(worldIn, pos);
		if (te != null) te.setRotY(y);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void neighborChanged(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Block blockIn, @Nullable net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
		TileMirror mirror = getTE(worldIn, pos);
		if (mirror == null) return;

		if (mirror.isPowered()) {
			if (!worldIn.hasNeighborSignal(pos) || worldIn.getBestNeighborSignal(pos) == 0) {
				mirror.setPowered(false);
			}
		} else {
			if (worldIn.hasNeighborSignal(pos) || worldIn.getBestNeighborSignal(pos) > 0)
				mirror.setPowered(true);
		}
	}

	@SuppressWarnings("deprecation")
	@Override
	public void randomTick(@Nonnull BlockState state, @Nonnull net.minecraft.server.level.ServerLevel worldIn, @Nonnull BlockPos pos, @Nonnull net.minecraft.util.RandomSource rand) {
		TileMirror mirror = getTE(worldIn, pos);
		if (mirror == null) return;
		if (mirror.isPowered() && !worldIn.hasNeighborSignal(pos)) {
			mirror.setPowered(false);
		}
	}

	@SuppressWarnings("deprecation")
	@Nullable
	@Override
	public BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
		double p = 1.0 / 16.0;

		AABB aabb = new AABB(p, 0, p, 1 - p, p, 1 - p).move(-0.5, -p / 2, -0.5);

		BlockHitResult superResult = blockState.getCollisionShape(worldIn, pos).clip(startRaw, endRaw, pos);

		TileMirror tile = getTE(worldIn, pos);
		if (tile == null) return null;

		Vec3 start = startRaw.subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(0.5, 0.5, 0.5);
		Vec3 end = endRaw.subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(0.5, 0.5, 0.5);

		Matrix4 matrix = new Matrix4();
		matrix.rotate(-Math.toRadians(tile.getRotX()), new Vec3(1, 0, 0));
		matrix.rotate(-Math.toRadians(tile.getRotY()), new Vec3(0, 1, 0));

		Matrix4 inverse = new Matrix4();
		inverse.rotate(Math.toRadians(tile.getRotY()), new Vec3(0, 1, 0));
		inverse.rotate(Math.toRadians(tile.getRotX()), new Vec3(1, 0, 0));

		start = matrix.apply(start);
		end = matrix.apply(end);
		Optional<Vec3> result = aabb.clip(start, end);
		if (result.isEmpty())
			return null;

		Vec3 a = inverse.apply(result.get()).add(0.5, 0.5, 0.5);

		Direction side = superResult == null ? Direction.UP : superResult.getDirection();
		return new BlockHitResult(a.add(Vec3.atLowerCornerOf(pos)), side, pos, false);
	}

	@Override
	public void setPlacedBy(@Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
		TileMirror mirror = getTE(worldIn, pos);
		if (mirror == null || placer == null) return;

		Vec3 look = placer.getViewVector(1.0F);
		Direction facing = Direction.getApproximateNearest((float) look.x, (float) look.y, (float) look.z);

		float x = 0, y = 0;
		switch (facing) {
			case WEST -> {
				x = -90;
				y = 270;
			}
			case EAST -> {
				x = 270;
				y = 90;
			}
			case NORTH -> {
				x = 90;
				y = 0;
			}
			case SOUTH -> {
				x = 90;
				y = 180;
			}
			default -> {
			}
		}

		mirror.rotDestX = x;
		mirror.rotDestY = y;
		mirror.rotPrevX = x;
		mirror.rotPrevY = y;
		mirror.rotXPowered = x;
		mirror.rotYPowered = y;
		mirror.rotXUnpowered = x;
		mirror.rotYUnpowered = y;
	}
}
