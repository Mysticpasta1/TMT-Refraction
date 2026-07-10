package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.api.IPrecision;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;

import javax.annotation.Nonnull;

public class DispenserScrewDriverBehavior extends DefaultDispenseItemBehavior {

	@Nonnull
	@Override
	protected ItemStack execute(BlockSource source, ItemStack stack) {
		Level world = source.getLevel();
		Direction facing = world.getBlockState(source.getPos()).getValue(DispenserBlock.FACING);
		BlockPos pos = source.getPos().relative(facing);
		Block block = world.getBlockState(pos).getBlock();
		if (block instanceof IPrecision precision) {
			CompoundTag tag = stack.getTag();
			boolean invert = tag != null && tag.getBoolean("invertX");
			precision.adjust(world, pos, stack, invert, facing.getOpposite());
			return stack;
		}
		return super.execute(source, stack);
	}
}
