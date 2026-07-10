package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.beam.Effect;

import javax.annotation.Nonnull;
import java.awt.Color;

public class EffectMundane extends Effect {

	@Nonnull
	@Override
	protected Color getEffectColor() {
		return Color.WHITE;
	}
}
