package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.client.core.GunOverlay;
import com.teamwizardry.refraction.client.core.ScrewdriverOverlay;
import com.teamwizardry.refraction.client.render.*;
import com.teamwizardry.refraction.common.entity.EntityGrenade;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.ModBlocks;
import com.teamwizardry.refraction.init.ModEntities;
import com.teamwizardry.refraction.init.ModGuiPages;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			// The integrated server and client share Utils.HANDLER; use a handler that still sends
			// the laser packet server-side (beams only spawn server-side) but runs client runnables.
			Utils.HANDLER = new ClientInternalHandler();

			LaserRenderer.INSTANCE.getClass();
			ScrewdriverOverlay.INSTANCE.getClass();
			GunOverlay.INSTANCE.getClass();
			EventHandlerClient.INSTANCE.getClass();
			ModGuiPages.init();

			// Transparent refractive blocks were BlockRenderLayer.TRANSLUCENT in 1.12; in 1.20.1 the
			// layer must be registered here or they render as opaque solid blocks.
			RenderType translucent = RenderType.translucent();
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.PRISM.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.LENS.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.FILTER.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGNIFIER.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.BUILDER.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.LIGHT_BRIDGE.get(), translucent);
			ItemBlockRenderTypes.setRenderLayer(ModBlocks.DARK_BRIDGE.get(), translucent);
		});
	}

	@SubscribeEvent
	public static void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
		event.register(com.teamwizardry.refraction.init.ModMenus.BUILDER.get(),
				com.teamwizardry.refraction.client.gui.builder.BuilderInventoryScreen::new);
	}

	@SubscribeEvent
	public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(ModEntities.GRENADE.get(), ctx -> new RenderGrenade(ctx, com.teamwizardry.refraction.init.ModItems.GRENADE.get()));
		event.registerEntityRenderer(ModEntities.LASER_POINTER.get(), RenderLaserPoint::new);
		event.registerEntityRenderer(ModEntities.PLASMA.get(), RenderPlasma::new);

		event.registerBlockEntityRenderer(ModBlockEntities.SPECTROMETER.get(), ctx -> new RenderSpectrometer());
		event.registerBlockEntityRenderer(ModBlockEntities.REF_CHAMBER.get(), ctx -> new RenderReflectionChamber());
		event.registerBlockEntityRenderer(ModBlockEntities.SPLITTER.get(), ctx -> new RenderSplitter());
		event.registerBlockEntityRenderer(ModBlockEntities.MIRROR.get(), ctx -> new RenderMirror());
		event.registerBlockEntityRenderer(ModBlockEntities.DISCO_BALL.get(), ctx -> new RenderDiscoBall());
		event.registerBlockEntityRenderer(ModBlockEntities.ASSEMBLY_TABLE.get(), ctx -> new RenderAssemblyTable());
		event.registerBlockEntityRenderer(ModBlockEntities.BUILDER.get(), ctx -> new RenderBuilder());
	}
}
