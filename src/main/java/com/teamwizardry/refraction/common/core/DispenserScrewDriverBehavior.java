package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.api.IPrecision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;

import javax.annotation.Nonnull;

public class DispenserScrewDriverBehavior extends DefaultDispenseItemBehavior {

	@Nonnull
	@Override
	protected ItemStack execute(BlockSource source, ItemStack stack) {
		Level world = source.level();
		Direction facing = world.getBlockState(source.pos()).getValue(DispenserBlock.FACING);
		BlockPos pos = source.pos().relative(facing);
		Block block = world.getBlockState(pos).getBlock();
		if (block instanceof IPrecision precision) {
			boolean invert = com.teamwizardry.refraction.api.ItemData.getBoolean(stack, "invertX");
			precision.adjust(world, pos, stack, invert, facing.getOpposite());
			return stack;
		}
		return super.execute(source, stack);
	}
}
