package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.client.core.GunOverlay;
import com.teamwizardry.refraction.client.core.ScrewdriverOverlay;
import com.teamwizardry.refraction.client.gui.builder.BuilderInventoryScreen;
import com.teamwizardry.refraction.client.render.*;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.ModEntities;
import com.teamwizardry.refraction.init.ModGuiPages;
import com.teamwizardry.refraction.init.ModItems;
import com.teamwizardry.refraction.init.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.registries.DeferredClientRegister;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import com.mojang.serialization.MapCodec;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class ClientSetup {

	// 26.4 moved entity/block-entity renderers and menu screens into data-driven client-only
	// registries. They must be attached to the mod event bus during mod construction, which is what
	// loading this @EventBusSubscriber class (and therefore this static block) does.
	public static final DeferredClientRegister.EntityRenderers ENTITY_RENDERERS =
			new DeferredClientRegister.EntityRenderers(Constants.MOD_ID);
	public static final DeferredClientRegister.BlockEntityRenderers BLOCK_ENTITY_RENDERERS =
			new DeferredClientRegister.BlockEntityRenderers(Constants.MOD_ID);
	public static final DeferredClientRegister.MenuScreen MENU_SCREENS =
			new DeferredClientRegister.MenuScreen(Constants.MOD_ID);
	public static final DeferredRegister<MapCodec<? extends ItemTintSource>> ITEM_TINT_SOURCES =
			DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, Constants.MOD_ID);

	static {
		ModList.get().getModContainerById(Constants.MOD_ID).ifPresent(container -> {
			ENTITY_RENDERERS.register(container.getEventBus());
			BLOCK_ENTITY_RENDERERS.register(container.getEventBus());
			MENU_SCREENS.register(container.getEventBus());
			ITEM_TINT_SOURCES.register(container.getEventBus());
		});

		ITEM_TINT_SOURCES.register("custom_color", () -> CustomColorTint.MAP_CODEC);
		ITEM_TINT_SOURCES.register("filter_color", () -> FilterColorTint.MAP_CODEC);

		ENTITY_RENDERERS.registerRenderer(ModEntities.GRENADE, ctx -> new RenderGrenade(ctx, ModItems.GRENADE.get()));
		ENTITY_RENDERERS.registerRenderer(ModEntities.LASER_POINTER, RenderLaserPoint::new);
		ENTITY_RENDERERS.registerRenderer(ModEntities.PLASMA, RenderPlasma::new);

		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.SPECTROMETER, ctx -> new RenderSpectrometer());
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.REF_CHAMBER, ctx -> new RenderReflectionChamber());
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.SPLITTER, ctx -> new RenderSplitter());
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.MIRROR, ctx -> new RenderMirror());
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.DISCO_BALL, ctx -> new RenderDiscoBall());
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.ASSEMBLY_TABLE, RenderAssemblyTable::new);
		BLOCK_ENTITY_RENDERERS.registerRenderer(ModBlockEntities.BUILDER, RenderBuilder::new);

		MENU_SCREENS.registerScreen(ModMenus.BUILDER, BuilderInventoryScreen::new);
	}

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

			// Block render layers are now derived from the model's material data in 26.4; the old
			// ItemBlockRenderTypes registry no longer exists.
		});
	}
}
