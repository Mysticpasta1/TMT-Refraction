package com.teamwizardry.refraction;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.soundmanager.SoundManager;
import com.teamwizardry.refraction.common.core.CatChaseHandler;
import com.teamwizardry.refraction.common.core.EventHandler;
import com.teamwizardry.refraction.common.core.ModCapabilities;
import com.teamwizardry.refraction.common.core.RefractionConfig;
import com.teamwizardry.refraction.common.network.PacketHandler;
import com.teamwizardry.refraction.common.proxy.CommonProxy;
import com.teamwizardry.refraction.init.*;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import com.teamwizardry.refraction.integration.IntegrationEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(Constants.MOD_ID)
public class Refraction {

	public static CommonProxy PROXY = new CommonProxy();

	public Refraction(IEventBus modBus, ModContainer modContainer) {
		modContainer.registerConfig(ModConfig.Type.COMMON, RefractionConfig.COMMON);

		ModBlocks.BLOCKS.register(modBus);
		ModItems.ITEMS.register(modBus);
		ModBlockEntities.BLOCK_ENTITIES.register(modBus);
		ModCreativeTabs.TABS.register(modBus);
		ModEntities.ENTITIES.register(modBus);
		ModSounds.SOUND_EVENTS.register(modBus);
		ModRecipes.RECIPE_SERIALIZERS.register(modBus);
		ModRecipes.RECIPE_TYPES.register(modBus);
		ModMenus.MENUS.register(modBus);

		modBus.addListener(ModCapabilities::register);
		modBus.addListener(PacketHandler::register);
		modBus.addListener(this::commonSetup);
	}

	private void commonSetup(final FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			PROXY.init();
			ModEffects.init();
			ModSounds.init();
			EventHandler.INSTANCE.getClass();
			CatChaseHandler.INSTANCE.getClass();
			SoundManager.INSTANCE.getClass();
			IntegrationEvents.init();
		});
	}
}
