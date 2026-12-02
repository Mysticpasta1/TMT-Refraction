package com.teamwizardry.refraction.init.recipies;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class CraftingRecipes {

	@SubscribeEvent
	public static void register(RegisterEvent event) {
	}
}
