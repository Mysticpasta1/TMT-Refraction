package com.teamwizardry.refraction.client;

import com.mojang.serialization.MapCodec;
import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.common.block.BlockFilter;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Tints the filter item from its {@code FilterColor} ordinal. */
public record FilterColorTint() implements ItemTintSource {

	public static final FilterColorTint INSTANCE = new FilterColorTint();
	public static final MapCodec<FilterColorTint> MAP_CODEC = MapCodec.unit(INSTANCE);

	@Override
	public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
		BlockFilter.EnumFilterType[] types = BlockFilter.EnumFilterType.values();
		int meta = ItemData.getInt(stack, BlockFilter.FILTER_COLOR_TAG, 0);
		int color = meta >= 0 && meta < types.length ? types[meta].color : 0xFFFFFF;
		return 0xFF000000 | color;
	}

	@Override
	public MapCodec<? extends ItemTintSource> type() {
		return MAP_CODEC;
	}
}
