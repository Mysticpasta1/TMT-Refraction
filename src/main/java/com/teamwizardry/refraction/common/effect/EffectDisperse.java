package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 * Will disperse any entities that intersect with the beam. Potency < 128 only disperses item entities.
 *
 * <p>1.20.1 port: the LibrarianLib {@code MethodHandleHelper} reflection to reach the item
 * {@code DataParameter} is gone — {@link ItemEntity#getItem()} is public. {@code BlockPos.getAllInBoxMutable}->
 * {@link BlockPos#betweenClosed}, {@code setDead}->{@link Entity#discard()}, capability access via
 * {@link ForgeCapabilities#ITEM_HANDLER}.</p>
 */
public class EffectDisperse extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.MAGENTA;
	}

	@Override
	public EffectType getType() {
		return EffectType.BEAM;
	}

	private void setEntityMotion(Entity entity, double potency) {
		if (beam.finalLoc == null) return;
		Vec3 pullDir = beam.finalLoc.subtract(beam.initLoc).normalize();

		entity.setNoGravity(true);
		entity.setDeltaMovement(pullDir.x * potency / 255.0, pullDir.y * potency / 255.0, pullDir.z * potency / 255.0);
		entity.fallDistance = 0;
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof LivingEntity && Utils.entityWearsFullReflective((LivingEntity) entity)) return;
		if (entity instanceof Player player && player.isCreative()) return;

		setEntityMotion(entity, potency);
		EffectTracker.gravityReset.put(entity, 10);

		if (entity instanceof Player player) player.hurtMarked = true;
		if (entity instanceof ItemEntity itemEntity) {

			ItemStack itemstack = itemEntity.getItem();
			if (itemstack.isEmpty()) return;
			if (!(beam.trace instanceof BlockHitResult hit)) return;

		// Magenta pushes carried items straight into any inventory near them — no burn-a-hole
			// step. The beam carries the item entity along; once it is beside the chest it pours in.
			for (BlockPos pos : BlockPos.betweenClosed(entity.blockPosition().offset(-1, -1, -1), entity.blockPosition().offset(1, 1, 1))) {
				BlockEntity tileEntity = world.getBlockEntity(pos);
				if (tileEntity == null) continue;

				IItemHandler handler = world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, tileEntity.getBlockPos(), hit.getDirection());
				if (handler == null) continue;

				ItemStack newStack = ItemHandlerHelper.insertItem(handler, itemEntity.getItem(), false);
				if (newStack.isEmpty()) {
					itemEntity.discard();
					return;
				}
				itemEntity.setItem(newStack);
			}
		}
	}
}
