package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.IBeamOwner;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.UUID;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code TileModTickable}->{@link BlockEntity}+static {@link #tick};
 * {@code BlockDirectional.FACING}->{@link BlockStateProperties#FACING};
 * {@code world.isBlockPowered}/{@code getRedstonePowerFromNeighbors}->
 * {@code level.hasNeighborSignal}/{@code getBestNeighborSignal}.</p>
 */
public class TileCreativeLaser extends BlockEntity implements IBeamOwner {

	@Nullable
	private UUID beamOwner;

	public TileCreativeLaser(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CREATIVE_LASER.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileCreativeLaser tile) {
		if (level.getBlockEntity(pos) != tile || level.hasNeighborSignal(pos) || level.getBestNeighborSignal(pos) > 0)
			return;
		Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		Direction face = state.getValue(BlockStateProperties.FACING);
		Vec3 vec = PosUtils.getVecFromFacing(face);
		new Beam(level, center, vec, EffectTracker.getEffect(Color.WHITE)).setOwner(tile.beamOwner).spawn();
	}

	@Nullable
	@Override
	public UUID getBeamOwner() {
		return beamOwner;
	}

	@Override
	public void setBeamOwner(@Nullable UUID owner) {
		this.beamOwner = owner;
		setChanged();
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		IBeamOwner.save(tag, beamOwner);
	}

	@Override
	public void loadAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		beamOwner = IBeamOwner.load(tag);
	}
}
