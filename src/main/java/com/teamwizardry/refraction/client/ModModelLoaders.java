package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public class ModModelLoaders {

    // Mirror head/arms are drawn dynamically by RenderMirror, so they must be baked even though no
    // blockstate/item references them.
    public static final Identifier MIRROR_HEAD = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/mirror_head");
    public static final Identifier MIRROR_ARMS = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/mirror_arms");
    public static final Identifier SPLITTER_HEAD = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/splitter_head");
    // The disco ball is drawn spinning by RenderDiscoBall (the block itself renders INVISIBLE), so its
    // model must be baked as a standalone even though the blockstate no longer draws it statically.
    public static final Identifier DISCO_BALL = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "block/disco_ball");

    public static final StandaloneModelKey<BlockStateModelPart> MIRROR_HEAD_MODEL = key(MIRROR_HEAD);
    public static final StandaloneModelKey<BlockStateModelPart> MIRROR_ARMS_MODEL = key(MIRROR_ARMS);
    public static final StandaloneModelKey<BlockStateModelPart> SPLITTER_HEAD_MODEL = key(SPLITTER_HEAD);
    public static final StandaloneModelKey<BlockStateModelPart> DISCO_BALL_MODEL = key(DISCO_BALL);

    /**
     * Create's chain-conveyor guard is a partial model registered by Flywheel through the standalone
     * model system. It is only useful when Create is installed, and registering a missing model is
     * harmless, so the key exists unconditionally.
     */
    public static final Identifier CREATE_CHAIN_GUARD =
            Identifier.fromNamespaceAndPath("create", "block/chain_conveyor/guard");
    public static final StandaloneModelKey<BlockStateModelPart> CREATE_CHAIN_GUARD_MODEL = key(CREATE_CHAIN_GUARD);

    private static StandaloneModelKey<BlockStateModelPart> key(Identifier id) {
        return new StandaloneModelKey<>(() -> id.toString());
    }

    @SubscribeEvent
    public static void onRegisterStandalone(ModelEvent.RegisterStandalone event) {
        event.register(MIRROR_HEAD_MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(MIRROR_HEAD));
        event.register(MIRROR_ARMS_MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(MIRROR_ARMS));
        event.register(SPLITTER_HEAD_MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(SPLITTER_HEAD));
        event.register(DISCO_BALL_MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(DISCO_BALL));
        if (ModList.get().isLoaded("create")) {
            event.register(CREATE_CHAIN_GUARD_MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(CREATE_CHAIN_GUARD));
        }
    }

    /** Resolves a baked standalone model, or {@code null} before the first model reload. */
    @Nullable
    public static BlockStateModelPart get(StandaloneModelKey<BlockStateModelPart> key) {
        ModelManager manager = Minecraft.getInstance().getModelManager();
        return manager == null ? null : manager.getStandaloneModel(key);
    }
}
