package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.IBeamImmune;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

public class EffectBreak extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.YELLOW;
	}

	@Override
	public boolean stillFail() {
		return ConfigValues.EXTRA_FAIL_CHANCE_YELLOW > 1 && ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_YELLOW) == 0;
	}

	@Override
	public EffectType getType() {
		return EffectType.BEAM;
	}

	@Override
	public void runFinalBlock(Level world, BlockPos pos, int potency) {
		if (!world.isLoaded(pos)) {
			return;
		}
		BlockState block = world.getBlockState(pos);
		if (EffectTracker.gravityProtection.containsKey(pos)) return;
		if (block.getBlock() instanceof IBeamImmune && ((IBeamImmune) block.getBlock()).isImmune(world, pos)) return;

		float hardness = world.getBlockState(pos).getDestroySpeed(world, pos);
		if (hardness >= 0 && hardness * 32 * 2 / 3 < potency)
			world.destroyBlock(pos, true);
	}
}
