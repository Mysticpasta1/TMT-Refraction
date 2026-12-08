package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code @Save} field -> explicit NBT; {@code world.setBlockToAir(pos)} ->
 * {@link Level#removeBlock(BlockPos, boolean)}.</p>
 */
public class TileInvisibleRedstone extends BlockEntity {

	public int expiry = 5;

	public TileInvisibleRedstone(BlockPos pos, BlockState state) {
		super(ModBlockEntities.INVISIBLE_REDSTONE.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileInvisibleRedstone tile) {
		if (tile.expiry > 0) tile.expiry--;
		else level.removeBlock(pos, false);
	}

	@Override
	protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("expiry", expiry);
	}

	@Override
	public void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		super.loadAdditional(input);
		expiry = input.getIntOr("expiry", 0);
	}
}
