package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.common.block.BlockElectronExciter;
import com.teamwizardry.refraction.common.block.BlockLightBridgeBase;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code TileMod}+{@code ITickable}->{@link BlockEntity}+static {@link #tick};
 * {@code @Save} fields -> explicit NBT; {@code pos.offset(facing,n)}->{@code pos.relative(facing,n)};
 * {@code world.setBlockToAir}->{@link Level#removeBlock(BlockPos, boolean)}. References
 * {@code BlockElectronExciter.FACING} / {@code BlockLightBridgeBase}, which resolve once those
 * blocks are ported.</p>
 */
public class TileElectronExciter extends BlockEntity {

	public int expire;
	public boolean hasCardinalBeam = false;

	public TileElectronExciter(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ELECTRON_EXCITER.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileElectronExciter tile) {
		if (level.isClientSide || level.getBlockEntity(pos) != tile) return;
		if (tile.expire > 0) tile.expire--;
		else {
			tile.hasCardinalBeam = false;
			Direction facing = state.getValue(BlockElectronExciter.FACING);
			int size = 1;
			while (size < ConfigValues.BEAM_RANGE) {
				BlockPos bridgePos = pos.relative(facing, size);
				if (level.getBlockState(bridgePos).getBlock() instanceof BlockLightBridgeBase) {
					level.removeBlock(bridgePos, false);
					size++;
				} else break;
			}
		}
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("expire", expire);
		tag.putBoolean("hasCardinalBeam", hasCardinalBeam);
	}

	@Override
	public void loadAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		expire = tag.getInt("expire");
		hasCardinalBeam = tag.getBoolean("hasCardinalBeam");
	}
}
