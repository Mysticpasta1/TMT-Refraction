package com.teamwizardry.refraction.api.raytrace;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A block that provides a custom raytrace for beams (e.g. the tilted mirror plane).
 *
 * <p>1.20.1 mapping: {@code IBlockState} -> {@link BlockState}, {@code World} -> {@link Level},
 * {@code Vec3d} -> {@link Vec3}, and {@code RayTraceResult} -> {@link BlockHitResult}.</p>
 */
public interface ILaserTrace {
	@Nullable
	BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw);
}
