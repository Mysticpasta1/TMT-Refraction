package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.RefractionTooltips;
import net.minecraft.network.chat.Component;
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
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code ItemNBTHelper}->{@link ItemStack#getOrCreateTag()};
 * durability via {@link Item.Properties#durability}; the item colour handler (was
 * {@code IItemColorProvider}) is registered client-side in {@code ClientSetup} using {@link #getColor}.</p>
 */
public class ItemLightCartridge extends Item implements IAmmo {

	public ItemLightCartridge() {
		super(new Item.Properties().stacksTo(1).durability(1000));
	}

	@Override
	public boolean hasColor(@Nonnull ItemStack stack) {
		return stack.getOrCreateTag().contains("color");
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
	public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.colorLine(stack, tooltip);
	}

	public int getColor(@Nonnull ItemStack stack) {
		Color c = new Color(stack.getOrCreateTag().contains("color") ? stack.getOrCreateTag().getInt("color") : 0xFFFFFF);
		float[] comps = c.getRGBComponents(null);
		c = new Color(
				(float) Math.max(comps[0] - 0.12, 0),
				(float) Math.max(comps[1] - 0.12, 0),
				(float) Math.max(comps[2] - 0.12, 0));
		return ColorUtils.pulseColor(c).getRGB();
	}

	@Override
	public int getInternalColor(@Nonnull ItemStack stack) {
		return stack.getOrCreateTag().contains("color") ? stack.getOrCreateTag().getInt("color") : 0xFFFFFF;
	}
}
