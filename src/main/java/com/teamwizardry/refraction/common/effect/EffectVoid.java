package com.teamwizardry.refraction.common.effect;


import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

public class EffectVoid extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return new Color(128, 0, 255, 255); //Purple
	}

	@Override
	public boolean stillFail() {
		return ConfigValues.EXTRA_FAIL_CHANCE_PURPLE > 1 && ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_PURPLE) == 0;
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof Player && Utils.entityWearsFullReflective((LivingEntity) entity)) return;
		if (entity instanceof ItemEntity) {
			entity.discard();
		} else if (entity instanceof LivingEntity living) {
			if (potency >= 200) {
				living.setHealth(living.getHealth() - 1);
			}
		}
	}
}
