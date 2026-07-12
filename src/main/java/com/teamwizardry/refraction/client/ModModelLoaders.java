package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.obj.ObjLoader;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModModelLoaders {

    // Mirror head/arms are drawn dynamically by RenderMirror, so they must be baked even though no
    // blockstate/item references them.
    public static final ResourceLocation MIRROR_HEAD = new ResourceLocation(Constants.MOD_ID, "block/mirror_head");
    public static final ResourceLocation MIRROR_ARMS = new ResourceLocation(Constants.MOD_ID, "block/mirror_arms");
    public static final ResourceLocation SPLITTER_HEAD = new ResourceLocation(Constants.MOD_ID, "block/splitter_head");
    // The disco ball is drawn spinning by RenderDiscoBall (the block itself renders INVISIBLE), so its
    // model must be baked as a standalone even though the blockstate no longer draws it statically.
    public static final ResourceLocation DISCO_BALL = new ResourceLocation(Constants.MOD_ID, "block/disco_ball");

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("obj", ObjLoader.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(MIRROR_HEAD);
        event.register(MIRROR_ARMS);
        event.register(SPLITTER_HEAD);
        event.register(DISCO_BALL);
    }
}
