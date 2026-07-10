package com.teamwizardry.refraction.api.beam;

import com.teamwizardry.refraction.api.ConfigValues;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * @author WireSegal
 *
 * <p>1.20.1: {@code net.minecraft.item.ItemStack} -> {@code net.minecraft.world.item.ItemStack}.</p>
 */
public interface IReflectiveArmor {
	default double reflectionDampeningConstant(@Nonnull ItemStack stack, @Nonnull Effect effect) {
		return ConfigValues.PLAYER_BEAM_REFLECT_STRENGTH_DIVSION;
	}
}
