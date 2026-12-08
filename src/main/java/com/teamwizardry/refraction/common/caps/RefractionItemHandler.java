package com.teamwizardry.refraction.common.caps;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Refraction's item inventory.
 *
 * <p>26.4 replaced the old {@code IItemHandler} API with the transactional
 * {@link ItemStacksResourceHandler} API. This subclass keeps the small "slot" facade the rest of the
 * mod is written against while exposing the modern {@code ResourceHandler<ItemResource>} capability
 * to the game.</p>
 */
public class RefractionItemHandler extends ItemStacksResourceHandler {

	public RefractionItemHandler(int size) {
		super(size);
	}

	/** Legacy {@code IItemHandler#getSlots()}. */
	public int getSlots() {
		return size();
	}

	/** Legacy {@code IItemHandler#getStackInSlot(int)}. */
	public ItemStack getStackInSlot(int slot) {
		return getResource(slot).toStack(getAmountAsInt(slot));
	}

	/** Legacy {@code IItemHandlerModifiable#setStackInSlot(int, ItemStack)}. */
	public void setStackInSlot(int slot, ItemStack stack) {
		set(slot, ItemResource.of(stack), stack.isEmpty() ? 0 : stack.getCount());
	}

	/** Legacy {@code IItemHandler#insertItem(int, ItemStack, boolean)}. */
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) return ItemStack.EMPTY;
		ItemResource resource = ItemResource.of(stack);
		try (Transaction transaction = Transaction.openRoot()) {
			int inserted = insert(slot, resource, stack.getCount(), transaction);
			if (!simulate) transaction.commit();
			ItemStack remainder = stack.copy();
			remainder.shrink(inserted);
			return remainder;
		}
	}

	/** Legacy {@code IItemHandler#extractItem(int, int, boolean)}. */
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		ItemResource resource = getResource(slot);
		if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			int extracted = extract(slot, resource, amount, transaction);
			if (!simulate) transaction.commit();
			return resource.toStack(extracted);
		}
	}

	/** Legacy {@code IItemHandler#isItemValid(int, ItemStack)}. */
	public boolean isItemValid(int slot, ItemStack stack) {
		return !stack.isEmpty() && isValid(slot, ItemResource.of(stack));
	}

	/** Legacy {@code IItemHandler#getSlotLimit(int)}. */
	public int getSlotLimit(int slot) {
		return 64;
	}

	/** Legacy {@code IItemHandler#getStackInSlot} setter used by {@code IItemHandlerModifiable}. */
	public void clear() {
		for (int i = 0; i < size(); i++) set(i, ItemResource.EMPTY, 0);
	}
}
