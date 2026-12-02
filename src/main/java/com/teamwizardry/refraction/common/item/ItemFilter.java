package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.common.block.BlockFilter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;

/**
 * Block item for the filter, which stores its colour in the {@code FilterColor} custom-data key.
 * In 1.21 item damage is clamped to the item's max damage, so it cannot be used as a colour id.
 * On placement the colour is transferred to the block's {@link BlockFilter#TYPE} state so every
 * colour keeps its identity when placed.
 */
public class ItemFilter extends BlockItem {

	public ItemFilter(Block block, Properties properties) {
		super(block, properties);
	}

	@Nonnull
	@Override
	public Component getName(@Nonnull ItemStack stack) {
		BlockFilter.EnumFilterType[] types = BlockFilter.EnumFilterType.values();
		int meta = ItemData.getInt(stack, BlockFilter.FILTER_COLOR_TAG, 0);
		BlockFilter.EnumFilterType type = (meta >= 0 && meta < types.length) ? types[meta] : BlockFilter.EnumFilterType.WHITE;
		return Component.translatable("item." + Constants.MOD_ID + ".filter." + type.getSerializedName());
	}

	@Nullable
	@Override
	protected BlockState getPlacementState(BlockPlaceContext context) {
		BlockState state = super.getPlacementState(context);
		if (state == null) return null;
		BlockFilter.EnumFilterType[] types = BlockFilter.EnumFilterType.values();
		int meta = ItemData.getInt(context.getItemInHand(), BlockFilter.FILTER_COLOR_TAG, 0);
		if (meta >= 0 && meta < types.length) state = state.setValue(BlockFilter.TYPE, types[meta]);
		return state;
	}
}
