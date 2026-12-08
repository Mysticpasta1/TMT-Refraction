package com.teamwizardry.refraction.common.caps;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/**
 * @author WireSegal
 *
 * <p>26.4: NeoForge replaced {@code EnergyStorage} with the transactional
 * {@link net.neoforged.neoforge.transfer.energy.EnergyHandler} API. This is a simple energy buffer
 * with the same capacity / transfer-rate configuration the mod used before.</p>
 */
public class DualEnergyStorage extends SimpleEnergyHandler {

	public DualEnergyStorage(int capacity) {
		super(capacity);
	}

	public DualEnergyStorage(int capacity, int maxTransfer) {
		super(capacity, maxTransfer);
	}

	public DualEnergyStorage(int capacity, int maxReceive, int maxExtract) {
		super(capacity, maxReceive, maxExtract);
	}

	/** Legacy {@code EnergyStorage#receiveEnergy}. */
	public int receiveEnergy(int amount, boolean simulate) {
		try (net.neoforged.neoforge.transfer.transaction.Transaction transaction =
					 net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
			int inserted = insert(amount, transaction);
			if (!simulate) transaction.commit();
			return inserted;
		}
	}

	/** Legacy {@code EnergyStorage#extractEnergy}. */
	public int extractEnergy(int amount, boolean simulate) {
		try (net.neoforged.neoforge.transfer.transaction.Transaction transaction =
					 net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
			int extracted = extract(amount, transaction);
			if (!simulate) transaction.commit();
			return extracted;
		}
	}

	/** Legacy {@code EnergyStorage#getEnergyStored}. */
	public int getEnergyStored() {
		return getAmountAsInt();
	}

	/** Legacy {@code EnergyStorage#getMaxEnergyStored}. */
	public int getMaxEnergyStored() {
		return getCapacityAsInt();
	}

	public void setEnergyStored(int amount) {
		set(amount);
	}

	public void serialize(ValueOutput output) {
		super.serialize(output);
	}

	public void deserialize(ValueInput input) {
		super.deserialize(input);
	}
}
