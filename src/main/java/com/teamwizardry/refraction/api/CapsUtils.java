package com.teamwizardry.refraction.api;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 */
public final class CapsUtils {

	public static int getOccupiedSlotCount(IItemHandler inventory) {
		int x = 0;
		for (int i = 0; i < inventory.getSlots(); i++) if (!inventory.getStackInSlot(i).isEmpty()) x++;
		return x;
	}

	public static int getLastOccupiedSlot(IItemHandler inventory) {
		for (int i = inventory.getSlots() - 1; i > 0; i--) if (!inventory.getStackInSlot(i).isEmpty()) return i;
		return 0;
	}

	public static List<ItemStack> getListOfItems(IItemHandler inventory) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < inventory.getSlots(); i++)
			if (!inventory.getStackInSlot(i).isEmpty()) stacks.add(inventory.getStackInSlot(i));
		return stacks;
	}

	public static void clearInventory(IItemHandlerModifiable inventory) {
		for (int i = 0; i < inventory.getSlots(); i++)
			inventory.setStackInSlot(i, ItemStack.EMPTY);
	}
}
