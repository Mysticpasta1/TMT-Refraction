package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.block.BlockFilter;
import com.teamwizardry.refraction.common.item.ItemGrenade;
import com.teamwizardry.refraction.common.item.ItemLightCartridge;
import com.teamwizardry.refraction.common.item.ItemPhotonCannon;
import com.teamwizardry.refraction.init.ModBlocks;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Tints the filter block/item model (which carries {@code tintindex: 0}) by its colour. The block
 * colour comes from its {@link BlockFilter#TYPE} state; the item colour comes from the stack's
 * meta/damage value.
 */
@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FilterColors {

	@SubscribeEvent
	public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
		event.register((state, level, pos, tintIndex) ->
				0xFF000000 | state.getValue(BlockFilter.TYPE).color, ModBlocks.FILTER.get());
	}

	@SubscribeEvent
	public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
		event.register((stack, tintIndex) -> {
			BlockFilter.EnumFilterType[] types = BlockFilter.EnumFilterType.values();
			int meta = stack.getDamageValue();
			int color = (meta >= 0 && meta < types.length) ? types[meta].color : 0xFFFFFF;
			return 0xFF000000 | color;
		}, ModItems.FILTER.get());

		// Colour-driven items: their models carry a tintindex-1 layer that should be tinted by the
		// stack's "color" NBT (was the 1.12 IItemColorProvider). Without this every colour variant
		// renders identically. tintIndex 0 (the base) stays white.
		event.register((stack, tintIndex) -> tintIndex == 1
				? 0xFF000000 | (((ItemPhotonCannon) stack.getItem()).getColor(stack).getRGB() & 0xFFFFFF)
				: 0xFFFFFFFF, ModItems.PHOTON_CANNON.get());
		event.register((stack, tintIndex) -> tintIndex == 1
				? 0xFF000000 | (((ItemGrenade) stack.getItem()).getColor(stack).getRGB() & 0xFFFFFF)
				: 0xFFFFFFFF, ModItems.GRENADE.get());
		event.register((stack, tintIndex) -> tintIndex == 1
				? 0xFF000000 | (((ItemLightCartridge) stack.getItem()).getColor(stack) & 0xFFFFFF)
				: 0xFFFFFFFF, ModItems.LIGHT_CARTRIDGE.get());
	}
}
