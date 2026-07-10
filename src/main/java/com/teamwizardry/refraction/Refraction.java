package com.teamwizardry.refraction;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.soundmanager.SoundManager;
import com.teamwizardry.refraction.common.core.CatChaseHandler;
import com.teamwizardry.refraction.common.core.EventHandler;
import com.teamwizardry.refraction.common.network.PacketHandler;
import com.teamwizardry.refraction.common.core.RefractionConfig;
import com.teamwizardry.refraction.common.proxy.CommonProxy;
import com.teamwizardry.refraction.init.*;
import com.teamwizardry.refraction.integration.IntegrationEvents;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Constants.MOD_ID)
public class Refraction {

	public static CommonProxy PROXY = new CommonProxy();

	public Refraction() {
		ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RefractionConfig.COMMON);

		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

		ModBlocks.BLOCKS.register(modBus);
		ModItems.ITEMS.register(modBus);
		ModBlockEntities.BLOCK_ENTITIES.register(modBus);
		ModCreativeTabs.TABS.register(modBus);
		ModEntities.ENTITIES.register(modBus);
		ModSounds.SOUND_EVENTS.register(modBus);
		ModRecipes.RECIPE_SERIALIZERS.register(modBus);
		ModRecipes.RECIPE_TYPES.register(modBus);
		ModMenus.MENUS.register(modBus);

		modBus.addListener(this::commonSetup);

		MinecraftForge.EVENT_BUS.register(this);
	}

	private void commonSetup(final FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			PacketHandler.register();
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
