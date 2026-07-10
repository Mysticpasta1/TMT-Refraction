package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * @author WireSegal
 *
 * <p>1.20.1: {@code net.minecraft.world.World} is now {@link Level}, and {@code BlockPos} moved to
 * {@code net.minecraft.core}.</p>
 */
public interface IBeamImmune {
	boolean isImmune(@Nonnull Level world, @Nonnull BlockPos pos);
}
