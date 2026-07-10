package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.effect.EffectBonemeal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import vazkii.botania.api.BotaniaForgeCapabilities;

/**
 * Green beams generate mana.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("botania")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>Restricted to {@link EffectBonemeal} — the green beam that already coaxes growth out of crops, so
 * feeding a mana pool is the same idea pointed at a different block. Any other colour hitting a pool
 * does nothing.</p>
 */
public final class BotaniaIntegration {

	private BotaniaIntegration() {
	}

	static IntegrationEvents.BeamAbsorber beamAbsorber() {
		return BotaniaIntegration::feedMana;
	}

	private static boolean feedMana(Level level, BlockPos pos, BlockEntity be, Beam beam, int potency) {
		if (!(beam.effect instanceof EffectBonemeal)) return false;

		int mana = (int) (potency * ConfigValues.MANA_PER_POTENCY);
		if (mana <= 0) return false;

		return be.getCapability(BotaniaForgeCapabilities.MANA_RECEIVER, IntegrationEvents.hitFace(beam)).map(receiver -> {
			// canReceiveManaFromBursts() is false for mana collectors (spreaders), which pull mana rather
			// than take it; honouring it keeps a beam from filling a block the mod says cannot be filled.
			if (!receiver.canReceiveManaFromBursts() || receiver.isFull()) return false;
			receiver.receiveMana(mana);
			return true;
		}).orElse(false);
	}
}
