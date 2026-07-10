package com.teamwizardry.refraction.api.soundmanager;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * Created by Demoniaque.
 */
public interface ISoundEmitter {

	boolean shouldEmit(@Nonnull Level world, @Nonnull BlockPos pos);
}
