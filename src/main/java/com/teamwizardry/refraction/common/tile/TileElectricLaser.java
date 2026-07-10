package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.IBeamOwner;
import com.teamwizardry.refraction.common.caps.DualEnergyStorage;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.UUID;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: Tesla is gone; energy is exposed as a Forge Energy capability
 * ({@link ForgeCapabilities#ENERGY}) via a {@link LazyOptional} instead of the old
 * {@code hasCapability}/{@code getCapability} pair keyed on {@code CapabilityEnergy}. The tile still
 * implements {@link IEnergyStorage} (delegating to {@link DualEnergyStorage}) for convenience.</p>
 */
public class TileElectricLaser extends BlockEntity implements IEnergyStorage, IBeamOwner {

	public DualEnergyStorage energy = new DualEnergyStorage(ConfigValues.MAX_TESLA, ConfigValues.TESLA_PER_TICK * 2, ConfigValues.TESLA_PER_TICK);
	private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);

	@Nullable
	private UUID beamOwner;

	public TileElectricLaser(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ELECTRIC_LASER.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileElectricLaser tile) {
		if (tile.canFire()) {
			Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			Direction face = state.getValue(BlockStateProperties.FACING);
			Vec3 vec = PosUtils.getVecFromFacing(face);

			Color color = new Color(255, 255, 255, ConfigValues.ELECTRIC_ALPHA);
			new Beam(level, center, vec, EffectTracker.getEffect(color)).setOwner(tile.beamOwner).spawn();

			tile.energy.extractEnergy(ConfigValues.TESLA_PER_TICK, false);
		}
	}

	public boolean canFire() {
		return level != null && level.getBlockEntity(worldPosition) == this && !level.isClientSide && !level.hasNeighborSignal(worldPosition) &&
				energy.extractEnergy(ConfigValues.TESLA_PER_TICK, true) == ConfigValues.TESLA_PER_TICK;
	}

	@Override
	public void load(@Nonnull CompoundTag compound) {
		super.load(compound);
		energy.deserializeNBT(compound.getCompound("energy"));
		beamOwner = IBeamOwner.load(compound);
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
	protected void saveAdditional(@Nonnull CompoundTag compound) {
		super.saveAdditional(compound);
		compound.put("energy", energy.serializeNBT());
		IBeamOwner.save(compound, beamOwner);
	}

	@Nonnull
	@Override
	public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction facing) {
		if (capability == ForgeCapabilities.ENERGY) return energyCap.cast();
		return super.getCapability(capability, facing);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		energyCap.invalidate();
	}

	@Override
	public int receiveEnergy(int maxReceive, boolean simulate) {
		return this.energy.receiveEnergy(maxReceive, simulate);
	}

	@Override
	public int extractEnergy(int maxExtract, boolean simulate) {
		return this.energy.extractEnergy(maxExtract, simulate);
	}

	@Override
	public int getEnergyStored() {
		return this.energy.getEnergyStored();
	}

	@Override
	public int getMaxEnergyStored() {
		return this.energy.getMaxEnergyStored();
	}

	@Override
	public boolean canExtract() {
		return this.energy.canExtract();
	}

	@Override
	public boolean canReceive() {
		return this.energy.canReceive();
	}
}
