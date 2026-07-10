package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * Implemented by blocks that absorb/redirect a {@link Beam}.
 *
 * <p>1.20.1 mapping: {@code World} -> {@link Level}, {@code net.minecraft.util.math.BlockPos} ->
 * {@code net.minecraft.core.BlockPos}.</p>
 */
public interface ILightSink extends IBeamImmune {
	/**
	 * Handle a beam.
	 *
	 * @param world the level the block is in
	 * @param pos   the position of the block
	 * @param beam  the beam being handled
	 * @return whether the beam should be stopped here
	 */
	default boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		handleBeams(world, pos, beam);
		return true;
	}

	/**
	 * @deprecated override {@link #handleBeam}
	 */
	@Deprecated
	default void handleBeams(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam... beams) {
		// NO-OP
	}

	@Override
	default boolean isImmune(@Nonnull Level world, @Nonnull BlockPos pos) {
		return true;
	}
}
