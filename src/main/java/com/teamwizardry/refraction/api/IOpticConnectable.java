package com.teamwizardry.refraction.api;

import com.teamwizardry.refraction.api.beam.Beam;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * @author WireSegal
 *
 * <p>Attach to blocks that should connect to adjacent Fiber Optic Cables.</p>
 *
 * <p>1.20.1: {@code IBlockState}->{@link BlockState}, {@code EnumFacing}->{@link Direction},
 * {@code IBlockAccess}->{@link BlockGetter}, {@code World}->{@link Level}.</p>
 */
public interface IOpticConnectable {
	@Nonnull
	List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing);

	@Nonnull
	default List<Direction> getAllFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		return getAvailableFacings(state, source, pos, facing);
	}

	void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam);
}
