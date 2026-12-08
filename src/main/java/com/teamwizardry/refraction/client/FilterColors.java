package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.block.BlockFilter;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;
import java.util.Set;

/**
 * Tints the filter block model (which carries {@code tintindex: 0}) by its colour.
 *
 * <p>26.4 replaced the old item/block colour events with data-driven tint sources. Block colours
 * are still registered through {@link RegisterColorHandlersEvent.BlockTintSources}; item colours
 * are declared by the item model's own {@code tints} list and therefore need resource-side data
 * (out of this port's file scope).</p>
 */
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class FilterColors {

	@SubscribeEvent
	public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
		event.register(List.of(new BlockTintSource() {
			@Override
			public int color(BlockState state) {
				return 0xFF000000 | state.getValue(BlockFilter.TYPE).color;
			}

			@Override
			public Set<Property<?>> relevantProperties() {
				return Set.of(BlockFilter.TYPE);
			}
		}), ModBlocks.FILTER.get());
	}
}
