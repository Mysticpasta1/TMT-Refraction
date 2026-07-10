package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code TileMod}+{@code ITickable}->{@link BlockEntity} with a static
 * {@link #tick}. (The projector block is currently disabled in {@code ModBlocks}.)</p>
 */
public class TileProjector extends BlockEntity {

	public TileProjector(BlockPos pos, BlockState state) {
		super(ModBlockEntities.PROJECTOR.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileProjector tile) {
		// no-op
	}
}
