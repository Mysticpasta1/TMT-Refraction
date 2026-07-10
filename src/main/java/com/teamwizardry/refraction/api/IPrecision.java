package com.teamwizardry.refraction.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block whose two rotation axes can be nudged by the screwdriver.
 *
 * <p>1.20.1 mapping: {@code World} -> {@link Level}, {@code EnumFacing} -> {@link Direction},
 * {@code MathHelper} -> {@link Mth}, {@code world.isRemote} -> {@code level.isClientSide}. The
 * LibrarianLib {@code ItemNBTHelper} is replaced by {@link ItemStack#getOrCreateTag()}.</p>
 */
public interface IPrecision {

	default void adjust(Level worldIn, BlockPos pos, ItemStack stack, boolean sneaking, Direction side) {
		BlockState state = worldIn.getBlockState(pos);
		if (state.getBlock() instanceof IPrecision && !worldIn.isClientSide) {
			float jump = Helper.getRotationMultiplier(stack) * (sneaking ? -1 : 1);

			if (side.getAxis() == Direction.Axis.Y) {
				setRotY(worldIn, pos, (getRotY(worldIn, pos) + jump) % 360);
			} else {
				setRotX(worldIn, pos, (getRotX(worldIn, pos) + jump) % 360);
			}
		}
	}

	float getRotX(Level worldIn, BlockPos pos);

	void setRotX(Level worldIn, BlockPos pos, float x);

	float getRotY(Level worldIn, BlockPos pos);

	void setRotY(Level worldIn, BlockPos pos, float y);

	final class Helper {

		public static final String MODE_TAG = "mode";
		public static final int DEFAULT_MULTIPLIER = 4;

		public static final float[] multipliers = {
				0.125f, 0.25f, 0.5f, 1,
				5, 22.5f, 45, 90
		};

		private Helper() {
		}

		public static float getRotationMultiplier(ItemStack stack) {
			return multipliers[getRotationIndex(stack)];
		}

		public static int getRotationIndex(ItemStack stack) {
			int i = stack.getOrCreateTag().contains(MODE_TAG)
					? stack.getOrCreateTag().getInt(MODE_TAG)
					: DEFAULT_MULTIPLIER;
			return Mth.clamp(i, 0, multipliers.length - 1);
		}
	}
}
