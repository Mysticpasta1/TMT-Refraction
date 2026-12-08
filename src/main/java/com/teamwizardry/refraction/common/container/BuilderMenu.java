package com.teamwizardry.refraction.common.container;

import com.teamwizardry.refraction.init.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * The builder's material inventory. Slot count scales with the multiblock: 27 for a lone builder,
 * 54 for a 2³ cube bank, 81 for a 3³ bank (always the group anchor's container). 27/54 lay out as
 * classic 9-wide chests; 81 uses 12 columns so the tallest variant still fits a 240px-high screen.
 */
public class BuilderMenu extends AbstractContainerMenu {

	private final Container container;
	private final int size;
	private final int columns;
	private final int rows;

	/** Client factory: container size travels in the open-screen buffer. */
	public BuilderMenu(int id, Inventory playerInv, int size) {
		this(id, playerInv, new SimpleContainer(size), size);
	}

	public BuilderMenu(int id, Inventory playerInv, Container container, int size) {
		super(ModMenus.BUILDER.get(), id);
		this.container = container;
		this.size = size;
		// Always 9 columns wide: 27 → 3×9, 54 → 6×9, 81 (3³ bank) → a clean 9×9 grid.
		this.columns = 9;
		this.rows = (size + columns - 1) / columns;
		container.startOpen(playerInv.player);

		int imageWidth = imageWidth();
		int gridX = (imageWidth - columns * 18) / 2 + 1;
		for (int i = 0; i < size; i++)
			addSlot(new Slot(container, i, gridX + (i % columns) * 18, 18 + (i / columns) * 18, Slot.Section.CONTAINER));

		int invX = (imageWidth - 162) / 2 + 1;
		int invY = inventoryY();
		for (int r = 0; r < 3; r++)
			for (int c = 0; c < 9; c++)
				addSlot(new Slot(playerInv, 9 + r * 9 + c, invX + c * 18, invY + r * 18, Slot.Section.INVENTORY));
		for (int c = 0; c < 9; c++)
			addSlot(new Slot(playerInv, c, invX + c * 18, invY + 58, Slot.Section.HOTBAR));
	}

	public int size() {
		return size;
	}

	public int columns() {
		return columns;
	}

	public int rows() {
		return rows;
	}

	public int imageWidth() {
		return Math.max(176, 14 + columns * 18);
	}

	public int inventoryY() {
		return 18 + rows * 18 + 12;
	}

	public int imageHeight() {
		return inventoryY() + 82;
	}

	@Nonnull
	@Override
	public ItemStack quickMoveStack(@Nonnull Player player, int index) {
		ItemStack out = ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			out = stack.copy();
			if (index < size) {
				if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, 0, size, false)) {
				return ItemStack.EMPTY;
			}
			if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
			else slot.setChanged();
		}
		return out;
	}

	@Override
	public boolean stillValid(@Nonnull Player player) {
		return container.stillValid(player);
	}

	@Override
	public void removed(@Nonnull Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
