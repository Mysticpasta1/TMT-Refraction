package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.tile.TileElectricLaser;
import com.teamwizardry.refraction.init.ModBlockEntities;
import mekanism.api.lasers.ILaserReceptor;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import javax.annotation.Nonnull;

/**
 * Bridges Refraction beams and Mekanism lasers in both directions.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("mekanism")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>Reflection off a Refraction mirror is not possible for a Mekanism laser:
 * {@link ILaserReceptor#receiveLaserEnergy(long)} reports only an amount, never a direction, and
 * Mekanism offers no hook to redirect a beam mid-flight. The bridge is therefore an energy bridge.</p>
 */
public final class MekanismIntegration {

	private MekanismIntegration() {
	}

	/** A Refraction beam landing on a Mekanism laser receptor (amplifier, tractor beam) feeds it Joules. */
	static IntegrationEvents.BeamAbsorber beamAbsorber() {
		return MekanismIntegration::feedLaserReceptor;
	}

	private static boolean feedLaserReceptor(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency) {
		// An electric laser carries a receptor of its own (see registerLaserReceptors). Feeding one from
		// a beam would let two lasers aimed at each other run as a generator.
		ResourceLocation id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
		if (id != null && Constants.MOD_ID.equals(id.getNamespace())) return false;

		double joules = potency * ConfigValues.JOULES_PER_POTENCY;
		if (joules <= 0) return false;

		ILaserReceptor receptor = level.getCapability(Capabilities.LASER_RECEPTOR, pos, IntegrationEvents.hitFace(beam));
		if (receptor == null) return false;
		receptor.receiveLaserEnergy((long) joules);
		return true;
	}

	/**
	 * Makes the electric laser a Mekanism laser receptor, so a Mekanism laser trained on one charges it
	 * instead of boring a hole through it.
	 */
	public static void registerLaserReceptors(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.LASER_RECEPTOR, ModBlockEntities.ELECTRIC_LASER.get(),
				(be, side) -> new ILaserReceptor() {
					@Override
					public void receiveLaserEnergy(long energy) {
						acceptJoules(be, energy);
					}

					@Override
					public boolean canLasersDig() {
						return false;
					}
				});
	}

	/**
	 * Joules land in the laser's NeoForge Energy buffer at the ratio implied by the two integration
	 * configs: {@code energy_per_potency} FE and {@code joules_per_potency} J both buy one point of beam
	 * potency, so one Joule is worth {@code energy_per_potency / joules_per_potency} FE.
	 */
	private static void acceptJoules(@Nonnull TileElectricLaser laser, long energy) {
		if (ConfigValues.JOULES_PER_POTENCY <= 0) return;
		long fe = (long) (energy * (ConfigValues.ENERGY_PER_POTENCY / ConfigValues.JOULES_PER_POTENCY));
		if (fe > 0) laser.receiveEnergy((int) Math.min(Integer.MAX_VALUE, fe), false);
	}
}
