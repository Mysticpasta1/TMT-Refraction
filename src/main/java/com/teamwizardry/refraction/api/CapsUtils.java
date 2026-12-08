package com.teamwizardry.refraction.api;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>26.4: inventories are {@link ResourceHandler}s of {@link ItemResource}. These helpers bridge
 * the handful of slot-oriented operations the mod still performs.</p>
 */
public final class CapsUtils {

	public static ItemStack getStack(ResourceHandler<ItemResource> inventory, int slot) {
		return inventory.getResource(slot).toStack(inventory.getAmountAsInt(slot));
	}

	public static int getOccupiedSlotCount(ResourceHandler<ItemResource> inventory) {
		int x = 0;
		for (int i = 0; i < inventory.size(); i++) if (!inventory.getResource(i).isEmpty()) x++;
		return x;
	}

	public static int getLastOccupiedSlot(ResourceHandler<ItemResource> inventory) {
		for (int i = inventory.size() - 1; i > 0; i--) if (!inventory.getResource(i).isEmpty()) return i;
		return 0;
	}

	public static List<ItemStack> getListOfItems(ResourceHandler<ItemResource> inventory) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < inventory.size(); i++) {
			ItemStack stack = getStack(inventory, i);
			if (!stack.isEmpty()) stacks.add(stack);
		}
		return stacks;
	}

	public static void clearInventory(ResourceHandler<ItemResource> inventory) {
		try (Transaction transaction = Transaction.openRoot()) {
			for (int i = 0; i < inventory.size(); i++) {
				ItemResource resource = inventory.getResource(i);
				if (!resource.isEmpty()) inventory.extract(i, resource, inventory.getAmountAsInt(i), transaction);
			}
			transaction.commit();
		}
	}

	/** Extracts up to {@code amount} from a slot, returning the extracted stack. */
	public static ItemStack extractItem(ResourceHandler<ItemResource> inventory, int slot, int amount, boolean simulate) {
		ItemResource resource = inventory.getResource(slot);
		if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			int extracted = inventory.extract(slot, resource, amount, transaction);
			if (!simulate) transaction.commit();
			return resource.toStack(extracted);
		}
	}

	/** Inserts as much of {@code stack} as possible, returning the remainder. */
	public static ItemStack insertItem(ResourceHandler<ItemResource> inventory, ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemStack remainder = stack.copy();
		try (Transaction transaction = Transaction.openRoot()) {
			for (int i = 0; i < inventory.size() && !remainder.isEmpty(); i++) {
				ItemResource resource = ItemResource.of(remainder);
				if (!inventory.isValid(i, resource)) continue;
				int inserted = inventory.insert(i, resource, remainder.getCount(), transaction);
				remainder.shrink(inserted);
			}
			if (!simulate) transaction.commit();
		}
		return remainder;
	}

	/** Gives an item to a player, dropping it if the inventory is full. */
	public static void giveItemToPlayer(net.minecraft.world.entity.player.Player player, ItemStack stack) {
		if (stack.isEmpty()) return;
		ItemStack copy = stack.copy();
		if (!player.getInventory().add(copy)) player.drop(copy, false, net.minecraft.util.Prediction.PREDICTED);
	}
}
