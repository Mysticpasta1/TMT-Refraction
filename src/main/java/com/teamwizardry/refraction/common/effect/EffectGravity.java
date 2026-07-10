package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import java.awt.Color;

import static com.teamwizardry.refraction.api.beam.EffectTracker.gravityReset;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code EntityFallingBlock}->{@link FallingBlockEntity} (created via
 * {@link FallingBlockEntity#fall}), {@code isAirBlock}->{@link Level#isEmptyBlock},
 * {@code getBlockHardness}->{@code getDestroySpeed}, {@code velocityChanged}->{@code hurtMarked}.</p>
 */
public class EffectGravity extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return new Color(0x0080FF);
	}

	@Override
	public EffectType getType() {
		return EffectType.BEAM;
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof LivingEntity && Utils.entityWearsFullReflective((LivingEntity) entity)) return;
		if (entity instanceof FallingBlockEntity) return;
		entity.setNoGravity(true);
		gravityReset.put(entity, 30);
		entity.fallDistance = 0;
		if (entity instanceof Player player)
			player.hurtMarked = true;
	}

	@Override
	public void runBlock(Level world, BlockPos pos, int potency) {
		if (world.isEmptyBlock(pos)) return;

		EffectTracker.gravityProtection.put(pos, 50);
		BlockState state = world.getBlockState(pos);

		if (world.isEmptyBlock(pos.below())) {
			double hardness = state.getDestroySpeed(world, pos);
			if (hardness >= 0 && hardness * 64 < potency && world.getBlockEntity(pos) == null) {
				FallingBlockEntity.fall(world, pos, state);
			}
		}
	}

	@SubscribeEvent
	public void interact1(PlayerInteractEvent.RightClickBlock event) {
		if (EffectTracker.gravityProtection.containsKey(event.getPos()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public void interact2(PlayerInteractEvent.LeftClickBlock event) {
		if (EffectTracker.gravityProtection.containsKey(event.getPos()))
			event.setCanceled(true);
	}
}
