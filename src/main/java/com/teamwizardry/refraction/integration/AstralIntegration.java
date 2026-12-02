package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.beam.Beam;
import hellfirepvp.astralsorcery.common.lib.LumenAS;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.awt.Color;
import java.util.List;

/**
 * Refraction beams feed Astral Sorcery's lumen network.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("astralsorcery")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>A beam that lands on a block exposing Astral's {@link ILumenHandler.BLOCK} capability fills it
 * with the lumen whose colour is closest to the beam's. That gives coloured optics a second use in
 * Astral's crafting chain (lumen arrays, crystallizers and tree beacons) while keeping the beam
 * colour meaningful instead of turning every beam into generic light.</p>
 */
public final class AstralIntegration {

	/**
	 * Every elemental/simple lumen with a fixed colour, plus the prismatic light lumen. Prismatic is
	 * last so an exact colour match always beats the rainbow fallback.
	 */
	private static final List<LumenAS.DeferredLumen<?>> LUMEN_BY_COLOUR = List.of(
			LumenAS.AEVITAS,
			LumenAS.ARMARA,
			LumenAS.DISCIDIA,
			LumenAS.EVORSIO,
			LumenAS.VICIO,
			LumenAS.VIREL,
			LumenAS.SOLYN,
			LumenAS.NULLAE,
			LumenAS.CALDOR,
			LumenAS.HYLE,
			LumenAS.DYNAMIS,
			LumenAS.AION,
			LumenAS.AKASHA
	);

	private AstralIntegration() {
	}

	static IntegrationEvents.BeamAbsorber beamAbsorber() {
		return AstralIntegration::feedLumen;
	}

	private static boolean feedLumen(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency) {
		int amount = (int) (potency * ConfigValues.LUMEN_PER_POTENCY);
		if (amount <= 0) return false;

		ILumenHandler handler = level.getCapability(ILumenHandler.BLOCK, pos, IntegrationEvents.hitFace(beam));
		if (handler == null) return false;
		Lumen lumen = lumenFor(beam.getColor());
		if (handler.getCapacity(lumen) <= 0) return false;
		return handler.fill(LumenStack.of(lumen, amount), ILumenHandler.Action.EXECUTE) > 0;
	}

	/**
	 * The Astral lumen closest to the beam colour in RGB space. White-ish beams map to Solyn (light),
	 * grey to Armara/Hyle and saturated beams to the matching constellation colour.
	 */
	private static Lumen lumenFor(Color beamColor) {
		int bestDistance = Integer.MAX_VALUE;
		Lumen best = LumenAS.SOLYN.get();

		for (LumenAS.DeferredLumen<?> holder : LUMEN_BY_COLOUR) {
			Lumen candidate = holder.get();
			// Lumen colours are only exposed through the game-time colour, which is the fixed colour
			// for every simple lumen. Sample tick 0 to avoid a dependency on a Level.
			Color rgb = new Color(candidate.getColor(0).getColor(), true);
			int dr = beamColor.getRed() - rgb.getRed();
			int dg = beamColor.getGreen() - rgb.getGreen();
			int db = beamColor.getBlue() - rgb.getBlue();
			int distance = dr * dr + dg * dg + db * db;
			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
			}
		}
		return best;
	}
}
