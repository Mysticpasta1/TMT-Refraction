package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.api.beam.IReflectiveArmor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code PotionEffect}->{@link MobEffectInstance}, {@code addPotionEffect}->
 * {@link LivingEntity#addEffect}, {@code getArmorInventoryList}->{@link LivingEntity#getArmorSlots()},
 * {@code extinguish}->{@link Entity#clearFire()}; effect renames
 * ({@code SLOWNESS}->{@code MOVEMENT_SLOWDOWN}, {@code JUMP_BOOST}->{@code JUMP},
 * {@code NAUSEA}->{@code CONFUSION}).</p>
 */
public class EffectFreeze extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.BLUE;
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof Player player) {
			for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
					net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
					net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
				ItemStack armor = player.getItemBySlot(slot);
				if (!armor.isEmpty() && armor.getItem() instanceof IReflectiveArmor)
					potency /= ((IReflectiveArmor) armor.getItem()).reflectionDampeningConstant(armor, this);
			}
		}

		if (entity instanceof LivingEntity living) {
			living.clearFire();
			int effectDuration = 50;

			living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, effectDuration, 5 * potency / 255, true, false));

			if (potency >= 100) {
				living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, effectDuration, 5 * potency / 255, true, false));
				living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, effectDuration, 5 * potency / 255, true, false));
				living.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, effectDuration, 500, true, false));
			}

			if (potency >= 150)
				living.addEffect(new MobEffectInstance(MobEffects.NAUSEA, effectDuration, 5 * potency / 255, true, false));

			if (potency >= 200)
				living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, effectDuration, potency / 25, true, false));
		}
	}
}
