package com.teamwizardry.refraction.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired when the assembly table finishes crafting.
 *
 * <p>1.20.1: {@code World}->{@link Level}, {@code ItemStack}/{@code BlockPos} moved packages, and the
 * event base class is now {@code net.minecraftforge.eventbus.api.Event}.</p>
 */
public class EventAssemblyTableCraft extends Event {

	private final ItemStack output;
	private final Level world;
	private final BlockPos pos;

	public EventAssemblyTableCraft(Level world, BlockPos pos, ItemStack output) {
		this.output = output;
		this.world = world;
		this.pos = pos;
	}

	public ItemStack getOutput() {
		return output;
	}

	public Level getWorld() {
		return world;
	}

	public BlockPos getPos() {
		return pos;
	}
}
