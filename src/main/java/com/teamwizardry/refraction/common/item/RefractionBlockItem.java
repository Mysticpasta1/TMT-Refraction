package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.RefractionTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Block item that keeps the mod's {@code simple_name.<block>} tooltip line now that blocks no
 * longer receive {@code appendHoverText}.
 */
public class RefractionBlockItem extends BlockItem {

	public RefractionBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context,
								@Nonnull TooltipDisplay display, @Nonnull Consumer<Component> tooltip,
								@Nonnull TooltipFlag flag) {
		List<Component> lines = new ArrayList<>();
		RefractionTooltips.simpleName(getBlock(), lines);
		lines.forEach(tooltip);
	}
}
