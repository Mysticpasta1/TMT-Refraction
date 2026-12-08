package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code TileModTickable}->{@link BlockEntity}+static {@link #tick};
 * {@code world.getWorldTime()}->{@link Level#getDayTime()},
 * {@code canBlockSeeSky}->{@link Level#canSeeSky(BlockPos)}, {@code Vec3d}->{@link Vec3}.
 * References {@code ModBlocks.LENS}, which resolves once the Lens block is ported.</p>
 */
public class TileMagnifier extends BlockEntity {

	public TileMagnifier(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MAGNIFIER.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileMagnifier tile) {
		if (level.isClientSide() || level.getBlockEntity(pos) != tile) return;

		int worldTime = (int) (level.getOverworldClockTime() % 24000L);
		if (!(worldTime >= Constants.NIGHT_START && worldTime < Constants.NIGHT_END)
				&& !level.isRaining()) {
			for (int y = 1; y < 10; y++) {
				BlockPos lens = new BlockPos(pos.getX(), pos.getY() + y, pos.getZ());
				if (level.getBlockState(lens).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens))
					continue;
				if (level.getBlockState(lens.south()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.south()))
					continue;
				if (level.getBlockState(lens.north()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.north()))
					continue;
				if (level.getBlockState(lens.east()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.east()))
					continue;
				if (level.getBlockState(lens.west()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.west()))
					continue;
				if (level.getBlockState(lens.south().west()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.south().west()))
					continue;
				if (level.getBlockState(lens.south().east()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.south().east()))
					continue;
				if (level.getBlockState(lens.north().west()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.north().west()))
					continue;
				if (level.getBlockState(lens.north().east()).getBlock() != ModBlocks.LENS.get() || !level.canSeeSky(lens.north().east()))
					continue;
				Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5);
				Vec3 dir = new Vec3(0, -1, 0);
				Color color = new Color(Color.WHITE.getRed(), Color.WHITE.getGreen(), Color.WHITE.getBlue(), ConfigValues.SOLAR_ALPHA);

				new Beam(level, center, dir, EffectTracker.getEffect(color)).spawn();
				break;
			}
		}
	}
}
