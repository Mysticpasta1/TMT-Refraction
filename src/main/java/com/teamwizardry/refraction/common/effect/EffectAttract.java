package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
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
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

import static com.teamwizardry.refraction.api.beam.EffectTracker.gravityReset;

/**
 * Created by Demoniaque
 * Will attract any entities that intersect with the beam. < 128 only attracts item entities.
 *
 * <p>1.20.1 port: motion setters ({@code motionX/Y/Z}) -> {@link Entity#setDeltaMovement},
 * {@code velocityChanged}->{@code hurtMarked}, {@code TileEntity}->{@link BlockEntity},
 * {@code IInventory}->{@link Container}, {@code EntityItem}->{@link ItemEntity}, capability access via
 * {@link ForgeCapabilities#ITEM_HANDLER}.</p>
 */
public class EffectAttract extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.CYAN;
	}

	@Override
	public EffectType getType() {
		return EffectType.BEAM;
	}

	private void setEntityMotion(Entity entity, double potency) {
		if (beam.finalLoc != null) {
			Vec3 pullDir = beam.initLoc.subtract(beam.finalLoc).normalize();
			entity.setNoGravity(true);
			entity.setDeltaMovement(pullDir.x * potency / 255.0, pullDir.y * potency / 255.0, pullDir.z * potency / 255.0);
			entity.fallDistance = 0;
		}
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof LivingEntity && Utils.entityWearsFullReflective((LivingEntity) entity)) return;
		if (entity instanceof Player player && player.isCreative()) return;
		setEntityMotion(entity, potency);
		gravityReset.put(entity, 10);

	}

	@Override
	public void runBlock(Level world, BlockPos pos, int potency) {
		if (!(beam.trace instanceof BlockHitResult hit)) return;
		BlockPos tracePos = hit.getBlockPos();
		BlockEntity tile = world.getBlockEntity(tracePos);
		if (tile == null) return;
		// Cyan pulls straight out of any inventory it shines into — no burn-a-hole step. Paced by
		// potency so weak beams trickle and strong beams stream.
		if (ThreadLocalRandom.current().nextInt(4) != 0) return;
		int amount = Math.max(1, potency / 50);

		if (tile instanceof Container inv) {
			int lastSlot = 0;
			for (int i = inv.getContainerSize() - 1; i > 0; i--) {
				if (!inv.getItem(i).isEmpty()) {
					lastSlot = i;
					break;
				}
			}
			ItemStack slotStack = inv.getItem(lastSlot);
			if (slotStack.isEmpty()) return;

			ItemStack stack = inv.removeItem(lastSlot, Math.min(slotStack.getCount(), amount));
			if (!stack.isEmpty()) extractItem(world, hit, stack);
		} else {
			ResourceHandler<ItemResource> cap = world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, tile.getBlockPos(), hit.getDirection());
			if (cap == null) return;
			int lastSlot = CapsUtils.getLastOccupiedSlot(cap);
			if (CapsUtils.getOccupiedSlotCount(cap) > 0) {
				ItemStack stack = CapsUtils.extractItem(cap, lastSlot, Math.min(CapsUtils.getStack(cap, lastSlot).getCount(), amount), false);
				if (!stack.isEmpty()) extractItem(world, hit, stack);
			}
		}
	}

	private static void extractItem(Level world, BlockHitResult trace, ItemStack stack) {
		BlockPos pos = trace.getBlockPos();
		Vec3 posVec = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		Vec3 popVec = posVec.add(trace.getLocation().subtract(posVec).scale(1.5));
		ItemEntity item = new ItemEntity(world, popVec.x, popVec.y, popVec.z, stack);
		item.setDeltaMovement(Vec3.ZERO);
		world.addFreshEntity(item);
	}
}
