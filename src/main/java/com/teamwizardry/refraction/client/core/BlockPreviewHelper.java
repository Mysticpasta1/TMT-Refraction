package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.ModModelLoaders;
import com.teamwizardry.refraction.client.render.RenderModelHelper;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shared bits for drawing a block "as it will look" outside the world: the builder's in-world ghost
 * preview and its GUI editor grid.
 *
 * <p>26.4 removed immediate-mode model rendering. Callers now collect the baked parts of a
 * {@link BlockStateModel} and submit their quads through the {@link SubmitNodeCollector} system.
 * {@link RenderModelHelper} does that per-part; this class keeps the preview-specific pieces: fluid
 * sprites/tints (now sourced from the data-driven {@link FluidModel}), state rotation helpers and a
 * block-entity adapter.</p>
 */
public final class BlockPreviewHelper {

	private BlockPreviewHelper() {
	}

	/** Blocks with no model of their own, drawn as a fluid instead: water, lava, mod fluids. */
	public static boolean isFluid(BlockState state) {
		Block block = state.getBlock();
		return block instanceof LiquidBlock || !state.getFluidState().isEmpty();
	}

	/**
	 * The level a preview's ghost block entities should be given: the client's world, wrapped.
	 *
	 * <p>Never the client level itself. Create keeps a machine's moving parts out of its block model — a
	 * press's head, a deployer's pole, a cog on a shaft, a chain conveyor's wheel — and draws them from
	 * its block-entity renderer, which opens with
	 * {@code if (VisualizationManager.supportsVisualization(be.getLevel())) return;}. Flywheel answers
	 * "yes" for exactly one level, {@code Minecraft.getInstance().level}, and then draws those parts
	 * itself — but only for blocks that really exist in the world, which a ghost does not. Handing the
	 * ghost a different level makes Flywheel answer "no", and the renderer draws the parts itself.</p>
	 *
	 * <p>Taking the level away entirely does not work: Create's {@code SafeBlockEntityRenderer} begins
	 * with {@code if (!be.hasLevel()) return;}, so a level-less entity never reaches its renderer at all.
	 * It needs a level; it just must not be <em>that</em> level. See {@link PreviewLevel}.</p>
	 */
	@Nullable
	public static Level previewLevel(@Nullable Level real) {
		return PreviewLevel.of(real);
	}

	/** A camera state suitable for preview submissions outside the level renderer. */
	public static CameraRenderState defaultCamera() {
		CameraRenderState state = new CameraRenderState();
		Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
		if (camera != null) {
			state.pos = camera.position();
			state.orientation = camera.rotation();
			state.initialized = camera.isInitialized();
		}
		return state;
	}

	/**
	 * Extracts and submits a block entity's renderer. 26.4 renderers no longer draw directly, so the
	 * old "did it draw anything" probe is no longer observable here; callers should treat this as
	 * best-effort and fall back only when the entity has no renderer at all.
	 */
	public static <T extends BlockEntity, S extends BlockEntityRenderState> boolean renderBlockEntity(
			T be, BlockEntityRenderer<T, S> renderer, float partialTicks, PoseStack pose,
			SubmitNodeCollector collector, CameraRenderState camera, int light, int overlay) {
		try {
			S state = renderer.createRenderState();
			renderer.extractRenderState(be, state, partialTicks, camera.pos,
					(ModelFeatureRenderer.CrumblingOverlay) null);
			renderer.submit(state, pose, collector, camera);
			return true;
		} catch (Exception e) {
			if (COMPLAINED_ABOUT.add(be.getType()))
				LOGGER.warn("Preview renderer for {} failed; that block will be drawn from its model alone",
						net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()), e);
			return false;
		}
	}

	public static <T extends BlockEntity, S extends BlockEntityRenderState> boolean renderBlockEntity(
			T be, BlockEntityRenderer<T, S> renderer, float partialTicks, PoseStack pose,
			SubmitNodeCollector collector, int light, int overlay) {
		return renderBlockEntity(be, renderer, partialTicks, pose, collector, defaultCamera(), light, overlay);
	}

	private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
	private static final java.util.Set<net.minecraft.world.level.block.entity.BlockEntityType<?>> COMPLAINED_ABOUT =
			java.util.concurrent.ConcurrentHashMap.newKeySet();

	/**
	 * Wraps a consumer so that raw {@code vertex(x, y, z)} calls are put through {@code matrix}.
	 */
	public static VertexConsumer posed(VertexConsumer parent, org.joml.Matrix4f matrix) {
		return new VertexConsumer() {
			public VertexConsumer addVertex(float x, float y, float z) {
				org.joml.Vector4f v = matrix.transform(new org.joml.Vector4f(x, y, z, 1.0F));
				parent.addVertex(v.x(), v.y(), v.z());
				return this;
			}

			public VertexConsumer setColor(int r, int g, int b, int a) { parent.setColor(r, g, b, a); return this; }
			public VertexConsumer setColor(int color) { parent.setColor(color); return this; }
			public VertexConsumer setUv(float u, float v) { parent.setUv(u, v); return this; }
			public VertexConsumer setUv1(int u, int v) { parent.setUv1(u, v); return this; }
			public VertexConsumer setUv2(int u, int v) { parent.setUv2(u, v); return this; }
			public VertexConsumer setUv3(float u, float v) { parent.setUv3(u, v); return this; }
			public VertexConsumer setNormal(float x, float y, float z) { parent.setNormal(x, y, z); return this; }
			public VertexConsumer setLineWidth(float width) { parent.setLineWidth(width); return this; }
		};
	}

	/**
	 * Turns the model at the current pose to face the way {@code state} says, assuming the pose sits at
	 * the block's centre.
	 */
	public static void applyStateRotation(PoseStack pose, BlockState state) {
		BlockState defaultState = state.getBlock().defaultBlockState();

		if (state.hasProperty(BlockStateProperties.AXIS) && defaultState.hasProperty(BlockStateProperties.AXIS)) {
			Direction.Axis from = defaultState.getValue(BlockStateProperties.AXIS);
			Direction.Axis to = state.getValue(BlockStateProperties.AXIS);
			if (from != to) turnAxis(pose, from, to);
			return;
		}

		Direction facing = facingOf(state);
		Direction def = facingOf(defaultState);
		if (facing == null) return;
		if (def == null) def = Direction.NORTH;
		if (facing == def) return;

		pose.rotate(fromNorth(facing));
		pose.rotate(toNorth(def));
	}

	@Nullable
	private static Direction facingOf(BlockState state) {
		if (state.hasProperty(BlockStateProperties.FACING)) return state.getValue(BlockStateProperties.FACING);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		return null;
	}

	/** The turn that takes a north-facing model to {@code facing}. */
	private static org.joml.Quaternionf fromNorth(Direction facing) {
		if (facing == Direction.UP) return Axis.XP.rotationDegrees(90);
		if (facing == Direction.DOWN) return Axis.XP.rotationDegrees(-90);
		return Axis.YP.rotationDegrees(-yaw(facing));
	}

	/** ...and its inverse, which puts a {@code facing}-facing model back to north. */
	private static org.joml.Quaternionf toNorth(Direction facing) {
		if (facing == Direction.UP) return Axis.XP.rotationDegrees(-90);
		if (facing == Direction.DOWN) return Axis.XP.rotationDegrees(90);
		return Axis.YP.rotationDegrees(yaw(facing));
	}

	private static void turnAxis(PoseStack pose, Direction.Axis from, Direction.Axis to) {
		// Only the axis matters here, not which end of it points where, so one 90° turn always does it.
		if (from == Direction.Axis.Y && to == Direction.Axis.X) pose.rotateDegrees(Axis.ZP, 90);
		else if (from == Direction.Axis.Y && to == Direction.Axis.Z) pose.rotateDegrees(Axis.XP, 90);
		else if (from == Direction.Axis.X && to == Direction.Axis.Y) pose.rotateDegrees(Axis.ZP, -90);
		else if (from == Direction.Axis.X && to == Direction.Axis.Z) pose.rotateDegrees(Axis.YP, 90);
		else if (from == Direction.Axis.Z && to == Direction.Axis.Y) pose.rotateDegrees(Axis.XP, -90);
		else if (from == Direction.Axis.Z && to == Direction.Axis.X) pose.rotateDegrees(Axis.YP, -90);
	}

	private static float yaw(Direction facing) {
		return switch (facing) {
			case EAST -> 90;
			case SOUTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
	}

	private static FluidModel fluidModel(BlockState state) {
		FluidState fluid = state.getFluidState();
		return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid);
	}

	/** The still-fluid sprite the fluid draws itself with — vanilla or modded. */
	public static TextureAtlasSprite fluidSprite(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		return fluidModel(state).stillMaterial().sprite();
	}

	/** The flowing-fluid sprite, which is what a real fluid puts on its sides (the still one is the top). */
	public static TextureAtlasSprite fluidFlowingSprite(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		return fluidModel(state).flowingMaterial().sprite();
	}

	/**
	 * How tall a fluid actually sits in its block: a source is 14/16, not a full cube. Only a fluid with
	 * more fluid above it fills its block to the top.
	 */
	public static float fluidHeight(boolean fluidAbove) {
		return fluidAbove ? 1.0F : 0.875F;
	}

	/**
	 * The fluid's own tint, ARGB. Fluid sprites are greyscale masks — water is only blue because its
	 * tint says so, and Create's honey is only honey-coloured for the same reason.
	 */
	public static int fluidTint(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		FluidState fluid = state.getFluidState();
		FluidModel model = fluidModel(state);
		var tint = model.fluidTintSource();
		if (tint == null) return -1;
		if (level != null && pos != null) return tint.colorInWorld(fluid, state, level, pos);
		return tint.color(fluid);
	}

	/** The render type used to draw a preview model. */
	public static RenderType modelRenderType(BlockStateModel model, BlockState state,
											 BlockAndTintGetter level, BlockPos pos) {
		boolean translucent = model.hasMaterialFlag(level, pos, state,
				net.minecraft.client.resources.model.geometry.BakedQuad.FLAG_TRANSLUCENT);
		return translucent
				? net.minecraft.client.renderer.rendertype.RenderTypes.translucentMovingBlock()
				: net.minecraft.client.renderer.rendertype.RenderTypes.cutoutMovingBlock();
	}

	public static RenderType modelRenderType(BlockStateModel model, BlockState state) {
		return modelRenderType(model, state, BlockAndTintGetter.EMPTY, BlockPos.ZERO);
	}

	/** Whether a model has any quads to draw. */
	public static boolean hasQuads(BlockStateModel model, BlockState state) {
		return hasQuads(model, state, BlockAndTintGetter.EMPTY, BlockPos.ZERO);
	}

	public static boolean hasQuads(BlockStateModel model, BlockState state,
								   BlockAndTintGetter level, BlockPos pos) {
		List<BlockStateModelPart> parts = RenderModelHelper.collectParts(model, state, level, pos, 42L);
		for (BlockStateModelPart part : parts) {
			if (!part.getQuads(null).isEmpty()) return true;
			for (Direction side : Direction.values())
				if (!part.getQuads(side).isEmpty()) return true;
		}
		return false;
	}

	/**
	 * Draws a block model through the submit-node system. Callers pick the render type; the old
	 * per-model render-layer query is gone because 26.4 stores that information on each baked quad.
	 */
	public static void render(PoseStack pose, SubmitNodeCollector collector, @Nullable BlockState state,
							  BlockStateModel model, RenderType renderType, int light, int overlay, float alpha) {
		if (state == null) return;
		RenderModelHelper.submitModel(pose, collector, model, state, BlockAndTintGetter.EMPTY, BlockPos.ZERO,
				renderType, light, overlay, alpha);
	}

	public static void render(PoseStack pose, SubmitNodeCollector collector, @Nullable BlockState state,
							  BlockStateModel model, int light, int overlay, float alpha) {
		if (state == null) return;
		render(pose, collector, state, model, modelRenderType(model, state), light, overlay, alpha);
	}

	/**
	 * Draws Create's chain-conveyor guard (the port a chain leaves through) facing {@code dir}.
	 *
	 * <p>The model is registered as a standalone model by {@link ModModelLoaders}; Flywheel/Create
	 * register their partials the same way, so no Create class is compiled against or loaded. Callers
	 * gate on the block being the chain conveyor, so without Create this is never reached.</p>
	 */
	public static void renderChainGuard(PoseStack pose, SubmitNodeCollector collector,
										BlockState state, Direction dir, int light, int overlay) {
		if (!dir.getAxis().isHorizontal()) return;
		BlockStateModelPart guard = ModModelLoaders.get(ModModelLoaders.CREATE_CHAIN_GUARD_MODEL);
		if (guard == null) return;
		float yaw = switch (dir) {
			case EAST -> 90;
			case NORTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		pose.rotateDegrees(Axis.YP, yaw);
		pose.translate(-0.5, -0.5, -0.5);
		RenderModelHelper.submitPart(pose, collector, guard,
				RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), light, overlay, 1.0F);
		pose.popPose();
	}

	/** Convenience for the GUI's single-cell item-frame fallback. */
	public static Identifier blockAtlas() {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	/** Kept for callers that want a deterministic preview seed. */
	public static RandomSource seedRandom(long seed) {
		return RandomSource.create(seed);
	}
}
