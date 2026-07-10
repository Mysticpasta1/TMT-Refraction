package com.teamwizardry.refraction.api;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code EntityPlayer}->{@link Player}, {@code EnumHand}->{@link InteractionHand},
 * {@code getHeldItem}->{@link Player#getItemInHand}, {@code player.inventory}->
 * {@link Player#getInventory()} ({@code getSizeInventory}->{@code getContainerSize},
 * {@code getStackInSlot}->{@code getItem}).</p>
 */
public interface IAmmoConsumer {

	@Nonnull
	static List<ItemStack> findAllAmmo(Player player) {
		List<ItemStack> stacks = new ArrayList<>();
		if (isAmmo(player.getItemInHand(InteractionHand.OFF_HAND))) {
			stacks.add(player.getItemInHand(InteractionHand.OFF_HAND));
		}
		if (isAmmo(player.getItemInHand(InteractionHand.MAIN_HAND))) {
			stacks.add(player.getItemInHand(InteractionHand.MAIN_HAND));
		}
		for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
			ItemStack itemstack = player.getInventory().getItem(i);

			if (isAmmo(itemstack)) stacks.add(itemstack);
		}

		return stacks;
	}

	@Nonnull
	static List<ItemStack> findAllAmmo(Player player, Color color) {
		List<ItemStack> stacks = new ArrayList<>();
		if (isAmmo(player.getItemInHand(InteractionHand.OFF_HAND), color)) {
			stacks.add(player.getItemInHand(InteractionHand.OFF_HAND));
		}
		if (isAmmo(player.getItemInHand(InteractionHand.MAIN_HAND), color)) {
			stacks.add(player.getItemInHand(InteractionHand.MAIN_HAND));
		}
		for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
			ItemStack itemstack = player.getInventory().getItem(i);

			if (isAmmo(itemstack, color)) stacks.add(itemstack);
		}

		return stacks;
	}

	@Nullable
	static ItemStack findAmmo(Player player, Color color) {
		if (isAmmo(player.getItemInHand(InteractionHand.OFF_HAND), color)) {
			return player.getItemInHand(InteractionHand.OFF_HAND);
		} else if (isAmmo(player.getItemInHand(InteractionHand.MAIN_HAND), color)) {
			return player.getItemInHand(InteractionHand.MAIN_HAND);
		} else {
			for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
				ItemStack itemstack = player.getInventory().getItem(i);

				if (isAmmo(itemstack, color)) return itemstack;
			}
			return null;
		}
	}

	static boolean isAmmo(@Nullable ItemStack stack) {
		return stack != null
				&& stack.getItem() instanceof IAmmo
				&& ((IAmmo) stack.getItem()).hasColor(stack)
				&& ((IAmmo) stack.getItem()).drain(stack, 1, true);
	}

	static boolean isAmmo(@Nullable ItemStack stack, Color color) {
		return isAmmo(stack)
				&& Utils.doColorsMatchNoAlpha(color, new Color(((IAmmo) stack.getItem()).getInternalColor(stack)));
	}
}