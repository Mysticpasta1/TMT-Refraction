package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.tile.TileElectricLaser;
import mekanism.api.lasers.ILaserReceptor;
import mekanism.api.math.FloatingLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Bridges Refraction beams and Mekanism lasers in both directions.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("mekanism")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>The capability is looked up through {@link CapabilityManager} keyed on Mekanism's
 * {@code api} interface rather than read off {@code mekanism.common.capabilities.Capabilities}, so
 * this class never touches Mekanism's internals. Both routes yield the same instance.</p>
 *
 * <p>Reflection off a Refraction mirror is not possible for a Mekanism laser:
 * {@link ILaserReceptor#receiveLaserEnergy} reports only an amount, never a direction, and Mekanism
 * offers no hook to redirect a beam mid-flight. The bridge is therefore an energy bridge.</p>
 */
public final class MekanismIntegration {

	private static final Capability<ILaserReceptor> LASER_RECEPTOR = CapabilityManager.get(new CapabilityToken<>() {
	});

	private static final ResourceLocation RECEPTOR_ID = new ResourceLocation(Constants.MOD_ID, "laser_receptor");

	private MekanismIntegration() {
	}

	/** A Refraction beam landing on a Mekanism laser receptor (amplifier, tractor beam) feeds it Joules. */
	static IntegrationEvents.BeamAbsorber beamAbsorber() {
		return MekanismIntegration::feedLaserReceptor;
	}

	private static boolean feedLaserReceptor(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency) {
		// An electric laser carries a receptor of its own (see attachReceptor). Feeding one from a beam
		// would let two lasers aimed at each other run as a generator.
		ResourceLocation id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType());
		if (id != null && Constants.MOD_ID.equals(id.getNamespace())) return false;

		double joules = potency * ConfigValues.JOULES_PER_POTENCY;
		if (joules <= 0) return false;

		return be.getCapability(LASER_RECEPTOR, IntegrationEvents.hitFace(beam)).map(receptor -> {
			receptor.receiveLaserEnergy(FloatingLong.create(joules));
			return true;
		}).orElse(false);
	}

	/**
	 * Makes the electric laser a Mekanism laser receptor, so a Mekanism laser trained on one charges it
	 * instead of boring a hole through it.
	 */
	static void registerLaserReceptors() {
		MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, MekanismIntegration::attachReceptor);
	}

	private static void attachReceptor(AttachCapabilitiesEvent<BlockEntity> event) {
		if (!(event.getObject() instanceof TileElectricLaser laser)) return;

		ReceptorProvider provider = new ReceptorProvider(laser);
		event.addCapability(RECEPTOR_ID, provider);
		// Attached capabilities are not invalidated with the block entity, so the LazyOptional would
		// otherwise outlive every electric laser that is ever unloaded.
		event.addListener(provider::invalidate);
	}

	/**
	 * Joules land in the laser's Forge Energy buffer at the ratio implied by the two integration configs:
	 * {@code energy_per_potency} FE and {@code joules_per_potency} J both buy one point of beam potency,
	 * so one Joule is worth {@code energy_per_potency / joules_per_potency} FE.
	 */
	private static void acceptJoules(TileElectricLaser laser, FloatingLong energy) {
		if (ConfigValues.JOULES_PER_POTENCY <= 0) return;
		int fe = (int) (energy.doubleValue() * (ConfigValues.ENERGY_PER_POTENCY / ConfigValues.JOULES_PER_POTENCY));
		if (fe > 0) laser.receiveEnergy(fe, false);
	}

	private static final class ReceptorProvider implements ICapabilityProvider {

		private final LazyOptional<ILaserReceptor> receptor;

		ReceptorProvider(TileElectricLaser laser) {
			this.receptor = LazyOptional.of(() -> new ILaserReceptor() {
				@Override
				public void receiveLaserEnergy(@Nonnull FloatingLong energy) {
					acceptJoules(laser, energy);
				}

				@Override
				public boolean canLasersDig() {
					return false;
				}
			});
		}

		@Nonnull
		@Override
		public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
			return capability == LASER_RECEPTOR ? receptor.cast() : LazyOptional.empty();
		}

		void invalidate() {
			receptor.invalidate();
		}
	}
}
