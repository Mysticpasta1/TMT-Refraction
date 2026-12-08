package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.RefractionTooltips;
import net.minecraft.network.chat.Component;
import com.teamwizardry.refraction.api.ItemData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; item NBT is stored through {@link com.teamwizardry.refraction.api.ItemData};
 * durability via {@link Item.Properties#durability}; the item colour handler (was
 * {@code IItemColorProvider}) is registered client-side in {@code ClientSetup} using {@link #getColor}.</p>
 */
public class ItemLightCartridge extends Item implements IAmmo {

	public ItemLightCartridge(Item.Properties properties) {
		super(properties.stacksTo(1).durability(1000));
	}

	@Override
	public boolean hasColor(@Nonnull ItemStack stack) {
		return ItemData.contains(stack, "color");
	}

	@Override
	public boolean drain(@Nonnull ItemStack stack, int amount, boolean simulate) {
		if (stack.getDamageValue() + amount >= stack.getMaxDamage()) return false;
		if (!simulate) stack.setDamageValue(amount + stack.getDamageValue());
		return true;
	}

	@Override
	public float remainingPercentage(@Nonnull ItemStack stack) {
		return (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage();
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> tooltip, @Nonnull TooltipFlag flag) {
		java.util.List<Component> lines = new java.util.ArrayList<>(); RefractionTooltips.colorLine(stack, lines); lines.forEach(tooltip);
	}

	public int getColor(@Nonnull ItemStack stack) {
		Color c = new Color(ItemData.getInt(stack, "color", 0xFFFFFF));
		float[] comps = c.getRGBComponents(null);
		c = new Color(
				(float) Math.max(comps[0] - 0.12, 0),
				(float) Math.max(comps[1] - 0.12, 0),
				(float) Math.max(comps[2] - 0.12, 0));
		return ColorUtils.pulseColor(c).getRGB();
	}

	@Override
	public int getInternalColor(@Nonnull ItemStack stack) {
		return ItemData.getInt(stack, "color", 0xFFFFFF);
	}
}
