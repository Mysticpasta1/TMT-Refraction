package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.block.BlockOpticFiber;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nonnull;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}; {@code INFINITE_EXTENT_AABB}->
 * ; {@code EnumFacing.getFacingFromVector}->{@link Direction#getNearest};
 * {@code pos.offset}->{@code pos.relative}. References {@code ModBlocks.OPTIC_FIBER} /
 * {@code BlockOpticFiber.FACING}, which resolve once the Optic Fiber block is ported.</p>
 */
public class TileReflectionChamber extends MultipleBeamTile {

	public TileReflectionChamber(BlockPos pos, BlockState state) {
		super(ModBlockEntities.REF_CHAMBER.get(), pos, state);
	}

	@Nonnull
	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(getBlockPos()).inflate(256);
	}

	@Override
	public void serverTick() {
		if (level.isClientSide) return;
		super.serverTick();
		Beam beam = outputBeam;
		if (beam == null || level.getBlockEntity(worldPosition) != this) return;
		Direction facing = Direction.getNearest((float) beam.slope.x, (float) beam.slope.y, (float) beam.slope.z);
		BlockState state = level.getBlockState(worldPosition.relative(facing));
		if (state.getBlock() == ModBlocks.OPTIC_FIBER.get() && state.getValue(BlockOpticFiber.FACING).contains(facing))
			beam.setSlope(PosUtils.getVecFromFacing(facing)).spawn();
		else beam.spawn();
	}
}
