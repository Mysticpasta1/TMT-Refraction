package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code IGrowable}->{@link BonemealableBlock},
 * {@code ItemDye.applyBonemeal}->{@link BoneMealItem#growCrop},
 * {@code player.getFoodStats().addStats}->{@link net.minecraft.world.food.FoodData#eat(int, float)}.</p>
 */
public class EffectBonemeal extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.GREEN;
	}

	@Override
	public boolean stillFail() {
		return ConfigValues.EXTRA_FAIL_CHANCE_GREEN > 1 && ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_GREEN) == 0;
	}

	@Override
	public void runFinalBlock(Level world, BlockPos pos, int potency) {
		if (world.getBlockState(pos).getBlock() instanceof BonemealableBlock)
			BoneMealItem.growCrop(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_MEAL), world, pos);
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof Player player && !Utils.entityWearsFullReflective((LivingEntity) entity)) {
			player.getFoodData().eat(1, 0.5f);
		}
	}
}
