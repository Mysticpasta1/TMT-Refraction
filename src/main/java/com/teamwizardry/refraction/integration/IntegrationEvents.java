package com.teamwizardry.refraction.integration;

import com.mojang.logging.LogUtils;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.BeamHitEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Routes {@link BeamHitEvent} (fired by {@link Beam#spawn()}) into whichever mods are installed, so
 * cross-mod compatibility needs no new blocks.
 *
 * <p>This class is loaded unconditionally, so it must never name a class from an optional mod. Each
 * per-mod handler lives in its own class and is only ever touched from inside a
 * {@link ModList#isLoaded(String)} guard in {@link #init()}; the JVM resolves the constant-pool entry
 * lazily at that call, so a handler for an absent mod is never loaded.</p>
 */
public final class IntegrationEvents {

	private static final Logger LOGGER = LogUtils.getLogger();

	/**
	 * Consumes the beam that landed on {@code be}, returning true when it took the beam's energy.
	 *
	 * <p>The first absorber to claim a block wins and the rest are skipped, so a block that speaks two
	 * energy languages is not paid twice. Mekanism machines, for instance, expose both a laser receptor
	 * and a Forge Energy acceptor backed by the same internal buffer.</p>
	 *
	 * <p>Handlers only apply side effects; none of them alter the {@link BeamHitEvent} result, so the
	 * beam terminates at the block the way it normally would.</p>
	 */
	@FunctionalInterface
	public interface BeamAbsorber {
		boolean absorb(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency);
	}

	/**
	 * Melts one item off an item entity held in a beam, returning true when it did.
	 *
	 * <p>Item entities never reach {@link #onBeamHit}; they are swept up by
	 * {@link com.teamwizardry.refraction.api.beam.EffectTracker} and handed to
	 * {@link com.teamwizardry.refraction.common.effect.EffectBurn#runEntity}, which is where this hook is
	 * called from.</p>
	 */
	@FunctionalInterface
	public interface ItemMelter {
		boolean melt(Level level, ItemEntity entity, int potency);
	}

	/**
	 * Shortens a beam so it stops before entering somewhere it is not allowed, returning the reach in the
	 * same parameter space as {@link Beam#range}.
	 */
	@FunctionalInterface
	public interface BeamRangeLimiter {
		double limit(Beam beam);
	}

	private static final List<BeamAbsorber> ABSORBERS = new ArrayList<>();

	@Nullable
	private static ItemMelter itemMelter = null;

	@Nullable
	private static BeamRangeLimiter rangeLimiter = null;

	private IntegrationEvents() {
	}

	/** Call once from common setup, on the main thread. */
	public static void init() {
		List<String> active = new ArrayList<>();

		// Order matters: the mod-specific absorbers get first refusal, and chargeForgeEnergy is the
		// fallback for everything that only speaks Forge Energy.
		if (ModList.get().isLoaded("mekanism")) {
			ABSORBERS.add(MekanismIntegration.beamAbsorber());
			MekanismIntegration.registerLaserReceptors();
			active.add("mekanism");
		}
		if (ModList.get().isLoaded("botania")) {
			ABSORBERS.add(BotaniaIntegration.beamAbsorber());
			active.add("botania");
		}
		if (ModList.get().isLoaded("tconstruct")) {
			itemMelter = TinkersIntegration::melt;
			active.add("tconstruct");
		}
		if (ModList.get().isLoaded("ftbchunks")) {
			rangeLimiter = FTBChunksIntegration.rangeLimiter();
			active.add("ftbchunks");
		}

		ABSORBERS.add(IntegrationEvents::chargeForgeEnergy);

		MinecraftForge.EVENT_BUS.register(IntegrationEvents.class);
		LOGGER.info("Refraction integrations active: {}", active.isEmpty() ? "none (Forge Energy only)" : String.join(", ", active));
	}

	/**
	 * Offers {@code entity} to whichever mod can melt it. False when nothing can, leaving the caller to
	 * smelt it the vanilla way.
	 */
	public static boolean tryMeltItem(Level level, ItemEntity entity, int potency) {
		return itemMelter != null && itemMelter.melt(level, entity, potency);
	}

	/**
	 * How far {@code beam} may actually reach. Falls through to the beam's own range when no claim
	 * protection is installed.
	 */
	public static double limitRange(Beam beam) {
		return rangeLimiter == null ? beam.range : rangeLimiter.limit(beam);
	}

	@SubscribeEvent
	public static void onBeamHit(BeamHitEvent event) {
		Level level = event.getWorld();
		if (level.isClientSide) return;

		Beam beam = event.getBeam();
		if (beam.isAesthetic()) return;

		BlockPos pos = event.getPos();
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null) return;

		int potency = potencyAt(beam, pos);
		if (potency <= 0) return;

		for (BeamAbsorber absorber : ABSORBERS)
			if (absorber.absorb(level, pos, be, beam, potency)) return;
	}

	/**
	 * The beam's strength once it reaches {@code pos}, using the same distance falloff
	 * {@link com.teamwizardry.refraction.api.beam.Effect} applies to its own targets.
	 */
	private static int potencyAt(Beam beam, BlockPos pos) {
		int loss = PosUtils.getDistance(beam.initLoc, beam.slope, pos) * ConfigValues.DISTANCE_LOSS;
		return Math.max(0, beam.getAlpha() - loss);
	}

	/**
	 * Charges any Forge Energy acceptor, which covers Mekanism's machines along with most other tech
	 * mods. Refraction's own block entities are skipped: the electric laser accepts energy, and
	 * letting a beam charge one would turn two lasers pointed at each other into a generator.
	 */
	private static boolean chargeForgeEnergy(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency) {
		ResourceLocation id = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType());
		if (id != null && Constants.MOD_ID.equals(id.getNamespace())) return false;

		int energy = (int) (potency * ConfigValues.ENERGY_PER_POTENCY);
		if (energy <= 0) return false;

		return be.getCapability(ForgeCapabilities.ENERGY, hitFace(beam)).map(storage -> {
			if (!storage.canReceive()) return false;
			return storage.receiveEnergy(energy, false) > 0;
		}).orElse(false);
	}

	/** The face the beam struck, or null when it did not land on a block face. */
	static net.minecraft.core.Direction hitFace(Beam beam) {
		return beam.trace instanceof net.minecraft.world.phys.BlockHitResult hit ? hit.getDirection() : null;
	}
}
