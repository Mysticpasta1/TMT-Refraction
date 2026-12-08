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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.UUID;

/**
 * Created by Demoniaque
 *
 * <p>Energy is exposed as a NeoForge {@code EnergyHandler} capability by {@code ModCapabilities}.
 * The tile keeps the {@link DualEnergyStorage} buffer directly.</p>
 */
public class TileElectricLaser extends BlockEntity implements IBeamOwner {

	public DualEnergyStorage energy = new DualEnergyStorage(ConfigValues.MAX_TESLA, ConfigValues.TESLA_PER_TICK * 2, ConfigValues.TESLA_PER_TICK);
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
		return level != null && level.getBlockEntity(worldPosition) == this && !level.isClientSide() && !level.hasNeighborSignal(worldPosition) &&
				energy.extractEnergy(ConfigValues.TESLA_PER_TICK, true) == ConfigValues.TESLA_PER_TICK;
	}

	@Override
	public void loadAdditional(@Nonnull ValueInput input) {
		super.loadAdditional(input);
		energy.deserialize(input.childOrEmpty("energy"));
		beamOwner = IBeamOwner.load(input);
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
	protected void saveAdditional(@Nonnull ValueOutput output) {
		super.saveAdditional(output);
		energy.serialize(output.child("energy"));
		IBeamOwner.save(output, beamOwner);
	}
}
