package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.obj.ObjLoader;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModModelLoaders {

    // Mirror head/arms are drawn dynamically by RenderMirror, so they must be baked even though no
    // blockstate/item references them.
    public static final ResourceLocation MIRROR_HEAD = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "block/mirror_head");
    public static final ResourceLocation MIRROR_ARMS = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "block/mirror_arms");
    public static final ResourceLocation SPLITTER_HEAD = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "block/splitter_head");
    // The disco ball is drawn spinning by RenderDiscoBall (the block itself renders INVISIBLE), so its
    // model must be baked as a standalone even though the blockstate no longer draws it statically.
    public static final ResourceLocation DISCO_BALL = ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "block/disco_ball");

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(ResourceLocation.fromNamespaceAndPath("refraction", "obj"), ObjLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(MIRROR_HEAD));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(MIRROR_ARMS));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(SPLITTER_HEAD));
        event.register(net.minecraft.client.resources.model.ModelResourceLocation.standalone(DISCO_BALL));
    }
}
