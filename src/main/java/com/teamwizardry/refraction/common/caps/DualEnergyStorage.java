package com.teamwizardry.refraction.common.caps;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.energy.EnergyStorage;

/**
 * @author WireSegal
 *
 * <p>1.20.1 port: the Tesla mod (net.darkhax.tesla) is dead, so all {@code ITesla*} interfaces and
 * the {@code @Optional}/{@code @CapabilityInject} machinery are removed. This is now a plain Forge
 * Energy {@link EnergyStorage} exposed through {@link net.minecraftforge.common.capabilities.ForgeCapabilities#ENERGY}
 * by the owning block-entity. {@code NBTTagCompound}->{@link CompoundTag} ({@code setInteger}->{@code putInt},
 * {@code getInteger}->{@code getInt}).</p>
 */
public class DualEnergyStorage extends EnergyStorage {

	public DualEnergyStorage(int capacity) {
		super(capacity);
	}

	public DualEnergyStorage(int capacity, int maxTransfer) {
		super(capacity, maxTransfer);
	}

	public DualEnergyStorage(int capacity, int maxReceive, int maxExtract) {
		super(capacity, maxReceive, maxExtract);
	}

	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();
		compound.putInt("energy", energy);
		compound.putInt("capacity", capacity);
		compound.putInt("maxReceive", maxReceive);
		compound.putInt("maxExtract", maxExtract);
		return compound;
	}

	public void deserializeNBT(CompoundTag nbt) {
		energy = nbt.getInt("energy");
		capacity = nbt.getInt("capacity");
		maxReceive = nbt.getInt("maxReceive");
		maxExtract = nbt.getInt("maxExtract");
	}
}
