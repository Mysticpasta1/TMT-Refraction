package com.teamwizardry.refraction.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.common.item.ItemGrenade;
import com.teamwizardry.refraction.common.item.ItemLightCartridge;
import com.teamwizardry.refraction.common.item.ItemPhotonCannon;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Item tint driven by Refraction's {@code color} custom-data key.
 *
 * <p>1.21.4+ removed the item color-handler registry; item tints are now declared by the item
 * model. This source lets the existing beam-color value tint the grayscale filter, grenade,
 * cartridge and photon-cannon models.</p>
 */
public record CustomColorTint(int defaultColor) implements ItemTintSource {

	public static final MapCodec<CustomColorTint> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.INT.optionalFieldOf("default", 0xFFFFFF).forGetter(CustomColorTint::defaultColor)
	).apply(instance, CustomColorTint::new));

	@Override
	public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
		if (stack.getItem() instanceof ItemPhotonCannon cannon)
			return 0xFF000000 | (cannon.getColor(stack).getRGB() & 0xFFFFFF);
		if (stack.getItem() instanceof ItemGrenade grenade)
			return 0xFF000000 | (grenade.getColor(stack).getRGB() & 0xFFFFFF);
		if (stack.getItem() instanceof ItemLightCartridge cartridge)
			return 0xFF000000 | (cartridge.getColor(stack) & 0xFFFFFF);
		int rgb = ItemData.contains(stack, "color") ? ItemData.getInt(stack, "color", defaultColor) : defaultColor;
		return 0xFF000000 | (rgb & 0xFFFFFF);
	}

	@Override
	public MapCodec<? extends ItemTintSource> type() {
		return MAP_CODEC;
	}
}
