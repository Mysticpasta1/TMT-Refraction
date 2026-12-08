package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Effect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;

import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 * Will set any block on fire if it can be set on fire.
 * Will set any entities that touch it on fire as well.
 *
 * <p>1.20.1 port: {@code TileEntity}->{@link BlockEntity}, {@code IInventory}->{@link Container},
 * {@code FurnaceRecipes}->{@link net.minecraft.world.item.crafting.RecipeManager}, {@code EntityItem}->
 * {@link ItemEntity}, {@code setFire}->{@code setSecondsOnFire}. The direct furnace burn-time poke is
 * dropped (the fields are now private on {@code AbstractFurnaceBlockEntity}).</p>
 */
public class EffectBurn extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.RED;
	}

	@Override
	public boolean stillFail() {
		return ConfigValues.EXTRA_FAIL_CHANCE_RED > 1 && ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_RED) == 0;
	}

	@Override
	public void runBlock(Level world, BlockPos pos, int potency) {
	}

	@Override
	public void runFinalBlock(Level world, BlockPos pos, int potency) {
		Direction side = beam.trace instanceof BlockHitResult hit ? hit.getDirection() : null;
		BlockEntity tile = world.getBlockEntity(pos);
		if (tile != null && (tile instanceof Container || world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, side) != null)) {
			// A red beam held on an inventory incinerates its contents, item by item.
			if (ThreadLocalRandom.current().nextInt(4) != 0) return;
			int amount = Math.max(1, potency / 50);
			boolean burned = false;

			ResourceHandler<ItemResource> cap = world.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, side);
			if (cap != null) {
				int lastSlot = CapsUtils.getLastOccupiedSlot(cap);
				if (CapsUtils.getOccupiedSlotCount(cap) > 0)
					burned = !CapsUtils.extractItem(cap, lastSlot, amount, false).isEmpty();
			} else if (tile instanceof Container inv) {
				for (int i = inv.getContainerSize() - 1; i >= 0; i--) {
					if (!inv.getItem(i).isEmpty()) {
						burned = !inv.removeItem(i, amount).isEmpty();
						break;
					}
				}
			}

			if (burned && world instanceof ServerLevel serverLevel) {
				Vec3 center = Vec3.atCenterOf(pos);
				serverLevel.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.4, center.z, 6, 0.25, 0.25, 0.25, 0.01);
				serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + 0.6, center.z, 4, 0.2, 0.2, 0.2, 0.01);
				world.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
			}
		} else {
			if (side != null) {
				pos = pos.relative(side);
				BlockState state = world.getBlockState(pos);
				if (state.isAir()) world.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
			}
		}
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof LivingEntity && Utils.entityWearsFullReflective((LivingEntity) entity)) return;
		boolean pass = true;
		if (entity instanceof ItemEntity item) {
			ItemStack stack = item.getItem();
			if (!world.isClientSide() && (ConfigValues.EXTRA_FAIL_CHANCE_ITEM_SMELTING == 1 || ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_ITEM_SMELTING) == 0)) {
				net.minecraft.world.item.crafting.SingleRecipeInput input =
						new net.minecraft.world.item.crafting.SingleRecipeInput(stack);
				ItemStack result = world.getServer() == null ? ItemStack.EMPTY
						: world.getServer().getRecipeManager()
						.getRecipeFor(RecipeType.SMELTING, input, world)
						.map(holder -> holder.value().assemble(input))
						.orElse(ItemStack.EMPTY);
				if (!result.isEmpty()) {
					ItemEntity cooked = new ItemEntity(world, item.getX(), item.getY(), item.getZ(), result.copy());
					cooked.setNoPickUpDelay();
					cooked.setDeltaMovement(entity.getDeltaMovement());
					world.addFreshEntity(cooked);
					stack.shrink(1);
					item.setItem(stack); // sync changes to client
				}
			}
			pass = false;
		}
		if (pass) entity.igniteForSeconds(potency);
	}
}
