package com.teamwizardry.refraction.client.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.client.model.data.ModelData;

import javax.annotation.Nullable;

/**
 * Shared bits for drawing a block "as it will look" outside the world: the builder's in-world ghost
 * preview and its GUI editor grid.
 *
 * <p>Both used to draw block models through the vanilla {@code renderModel} overload, which passes no
 * {@link ModelData} and no {@link RenderType}. Vanilla models don't care, but a model that builds its
 * quads dynamically (connected textures, Create's models) is handed nothing to build them from and
 * renders wrong. {@link #render} asks the model what render types it uses and draws each one with the
 * model data it asked for.</p>
 *
 * <p>Fluids were drawn with a hardcoded blue/orange and the block's particle icon, so every modded
 * fluid came out looking like water. {@link #fluidSprite}/{@link #fluidTint} ask the fluid itself
 * through Forge's client extensions, which is what the fluid's own renderer uses.</p>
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

	/**
	 * Runs a block's own renderer and reports whether it drew anything.
	 *
	 * <p>"It didn't throw" is not the same as "it drew". Give it a ghost entity whose level Flywheel
	 * manages and Create's renderer returns on its first line without a word, leaving an empty cell — see
	 * {@link #previewLevel}. Anything that still comes out empty (a lectern with no book) falls back to
	 * the item model in the caller.</p>
	 */
	public static <T extends net.minecraft.world.level.block.entity.BlockEntity> boolean renderBlockEntity(
			T be, net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> renderer,
			float partialTicks, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffer,
			int light, int overlay) {
		CountingBufferSource counting = new CountingBufferSource(buffer);
		try {
			renderer.render(be, partialTicks, pose, counting, light, overlay);
		} catch (Exception e) {
			// A renderer driven outside the world can trip over something it expects to be there. That is
			// survivable — the caller falls back — but it must not be silent, or a block quietly missing
			// half of itself looks like a rendering bug with no trail. Once per block type is plenty.
			if (COMPLAINED_ABOUT.add(be.getType()))
				LOGGER.warn("Preview renderer for {} failed; that block will be drawn from its model alone",
						net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()), e);
		}
		return !counting.drewNothing();
	}

	private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
	private static final java.util.Set<net.minecraft.world.level.block.entity.BlockEntityType<?>> COMPLAINED_ABOUT =
			java.util.concurrent.ConcurrentHashMap.newKeySet();

	/**
	 * Wraps a consumer so that raw {@code vertex(x, y, z)} calls are put through {@code matrix}.
	 *
	 * <p>Vanilla's liquid renderer is written for the chunk mesher: it takes no {@link PoseStack} and
	 * writes plain chunk-local coordinates. Feed it one of these and it can draw into a block-entity
	 * renderer's pose like anything else — which is worth the wrapper, because it renders a fluid the
	 * way the game really renders it (its true height, the still sprite on top and flowing on the sides,
	 * its own tint, the corner slopes) for any fluid, vanilla or modded. Nothing hand-rolled here came
	 * close.</p>
	 */
	public static VertexConsumer posed(VertexConsumer parent, org.joml.Matrix4f matrix) {
		return new VertexConsumer() {
			public VertexConsumer vertex(double x, double y, double z) {
				org.joml.Vector4f v = matrix.transform(new org.joml.Vector4f((float) x, (float) y, (float) z, 1.0F));
				parent.vertex(v.x(), v.y(), v.z());
				return this;
			}

			public VertexConsumer color(int r, int g, int b, int a) { parent.color(r, g, b, a); return this; }
			public VertexConsumer uv(float u, float v) { parent.uv(u, v); return this; }
			public VertexConsumer overlayCoords(int u, int v) { parent.overlayCoords(u, v); return this; }
			public VertexConsumer uv2(int u, int v) { parent.uv2(u, v); return this; }
			public VertexConsumer normal(float x, float y, float z) { parent.normal(x, y, z); return this; }
			public void endVertex() { parent.endVertex(); }
			public void defaultColor(int r, int g, int b, int a) { parent.defaultColor(r, g, b, a); }
			public void unsetDefaultColor() { parent.unsetDefaultColor(); }
		};
	}

	/**
	 * Turns the model at the current pose to face the way {@code state} says, assuming the pose sits at
	 * the block's centre.
	 *
	 * <p>Only needed for the item-model fallback. A block's baked model already has its blockstate
	 * variant's rotation baked in, but the item model is baked from the plain model file with no
	 * rotation at all — so a Create cog fell back to its item model and always lay on the same axis, no
	 * matter which way the cell said it faced. This re-applies what the blockstate variant would have
	 * done, taking the model's default state as its starting orientation.</p>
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

		// Turn from wherever the item model already points to where the cell says it should. Assuming the
		// model points north would be off by whatever the block's default facing happens to be — plenty of
		// blocks (much of Create) default to something else.
		pose.mulPose(fromNorth(facing));
		pose.mulPose(toNorth(def));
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
		if (from == Direction.Axis.Y && to == Direction.Axis.X) pose.mulPose(Axis.ZP.rotationDegrees(90));
		else if (from == Direction.Axis.Y && to == Direction.Axis.Z) pose.mulPose(Axis.XP.rotationDegrees(90));
		else if (from == Direction.Axis.X && to == Direction.Axis.Y) pose.mulPose(Axis.ZP.rotationDegrees(-90));
		else if (from == Direction.Axis.X && to == Direction.Axis.Z) pose.mulPose(Axis.YP.rotationDegrees(90));
		else if (from == Direction.Axis.Z && to == Direction.Axis.Y) pose.mulPose(Axis.XP.rotationDegrees(-90));
		else if (from == Direction.Axis.Z && to == Direction.Axis.X) pose.mulPose(Axis.YP.rotationDegrees(-90));
	}

	private static float yaw(Direction facing) {
		return switch (facing) {
			case EAST -> 90;
			case SOUTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
	}

	/** The still-fluid sprite the fluid draws itself with — vanilla or modded. */
	public static TextureAtlasSprite fluidSprite(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		FluidState fluid = state.getFluidState();
		IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid);
		var texture = level != null && pos != null ? ext.getStillTexture(fluid, level, pos) : ext.getStillTexture();
		if (texture == null) texture = ext.getStillTexture();
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
	}

	/** The flowing-fluid sprite, which is what a real fluid puts on its sides (the still one is the top). */
	public static TextureAtlasSprite fluidFlowingSprite(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		FluidState fluid = state.getFluidState();
		IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid);
		var texture = level != null && pos != null ? ext.getFlowingTexture(fluid, level, pos) : ext.getFlowingTexture();
		if (texture == null) texture = ext.getFlowingTexture();
		return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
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
		IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid);
		return level != null && pos != null ? ext.getTintColor(fluid, level, pos) : ext.getTintColor();
	}

	/** The model data a model wants for this state — its connected textures, its dynamic parts. */
	public static ModelData modelData(BakedModel model, BlockState state, @Nullable Level level, @Nullable BlockPos pos) {
		if (level == null || pos == null) return ModelData.EMPTY;
		try {
			return model.getModelData(level, pos, state, ModelData.EMPTY);
		} catch (Exception ignored) {
			// A model that expects its block to actually be in the world (Create's, when the ghost's
			// cell is still empty) is no reason to drop the whole preview.
			return ModelData.EMPTY;
		}
	}

	/**
	 * A buffer source that records whether anything was actually drawn through it.
	 *
	 * <p>Needed because "the block-entity renderer didn't throw" is not the same as "the block-entity
	 * renderer drew something". Create's kinetic renderer draws nothing at all when Flywheel instancing
	 * is on — Flywheel draws those blocks itself, and it only does that for blocks really in the world.
	 * A preview calling the BER directly therefore gets an empty cell and no error, which is why cogs
	 * and shafts vanished. Render through this, and if nothing came out, fall back to the item model.</p>
	 */
	public static final class CountingBufferSource implements net.minecraft.client.renderer.MultiBufferSource {
		private final net.minecraft.client.renderer.MultiBufferSource parent;
		private int vertices;

		public CountingBufferSource(net.minecraft.client.renderer.MultiBufferSource parent) {
			this.parent = parent;
		}

		public boolean drewNothing() {
			return vertices == 0;
		}

		@Override
		public VertexConsumer getBuffer(RenderType type) {
			VertexConsumer delegate = parent.getBuffer(type);
			return new VertexConsumer() {
				public VertexConsumer vertex(double x, double y, double z) { delegate.vertex(x, y, z); return this; }
				public VertexConsumer color(int r, int g, int b, int a) { delegate.color(r, g, b, a); return this; }
				public VertexConsumer uv(float u, float v) { delegate.uv(u, v); return this; }
				public VertexConsumer overlayCoords(int u, int v) { delegate.overlayCoords(u, v); return this; }
				public VertexConsumer uv2(int u, int v) { delegate.uv2(u, v); return this; }
				public VertexConsumer normal(float x, float y, float z) { delegate.normal(x, y, z); return this; }
				public void endVertex() { vertices++; delegate.endVertex(); }
				public void defaultColor(int r, int g, int b, int a) { delegate.defaultColor(r, g, b, a); }
				public void unsetDefaultColor() { delegate.unsetDefaultColor(); }
			};
		}
	}

	private static Iterable<RenderType> renderTypesOf(BakedModel model, @Nullable BlockState state, ModelData data) {
		// An item model has no blockstate, and Forge's getRenderTypes goes straight to
		// ItemBlockRenderTypes.getRenderLayers(state), which dereferences it. Ask for the model's quads
		// without a render type instead: a model with no state has only the one bucket anyway.
		if (state == null) return java.util.Collections.singletonList(null);
		var types = model.getRenderTypes(state, RandomSource.create(42L), data);
		return types.isEmpty() ? java.util.Collections.singletonList(null) : types;
	}

	/**
	 * Whether a model has any quads to draw — asked the way Forge expects, with model data and per
	 * render type.
	 *
	 * <p>Asking the vanilla way ({@code model.getQuads(state, side, rand)}) says "no quads" for a model
	 * that only builds them per render type, which is most of Create's. The previews read that as "this
	 * block is drawn by a block-entity renderer", hand it to a BER that draws nothing on its own (Create
	 * renders its blocks through Flywheel instancing), and the block vanishes from the preview entirely —
	 * cogs being the obvious casualty.</p>
	 */
	public static boolean hasQuads(BakedModel model, @Nullable BlockState state, ModelData data) {
		for (RenderType type : renderTypesOf(model, state, data))
			if (anyQuads(model, state, data, type)) return true;
		return false;
	}

	private static boolean anyQuads(BakedModel model, @Nullable BlockState state, ModelData data, @Nullable RenderType type) {
		RandomSource random = RandomSource.create(42L);
		if (!model.getQuads(state, null, random, data, type).isEmpty()) return true;
		for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values())
			if (!model.getQuads(state, side, random, data, type).isEmpty()) return true;
		return false;
	}

	/**
	 * Draws Create's chain-conveyor guard (the port a chain leaves through) facing {@code dir}.
	 *
	 * <p>Create only draws the guard per chain connection, and connections are block-entity data a
	 * blueprint cannot hold — so a ghost conveyor showed a bare wheel with no port. The painted cell
	 * facing stands in for the connection's direction.</p>
	 *
	 * <p>The model is fetched from the vanilla model manager rather than from
	 * {@code AllPartialModels}: Flywheel registers every partial through Forge's
	 * {@code ModelEvent.RegisterAdditional}, which makes it retrievable by plain
	 * {@link net.minecraft.resources.ResourceLocation} — no Create or Flywheel class is compiled
	 * against or loaded. Callers gate on the block being the chain conveyor, so without Create this
	 * is never reached.</p>
	 *
	 * <p>The yaw values mirror {@code ChainConveyorRenderer.renderChains}, which turns the guard by
	 * {@code atan2(diff.x, diff.z)} of the connection vector: south 0°, east 90°, north 180°,
	 * west 270°, about the block's centre.</p>
	 */
	public static void renderChainGuard(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffer,
										BlockState state, Direction dir, int light, int overlay) {
		if (!dir.getAxis().isHorizontal()) return;
		BakedModel guard = Minecraft.getInstance().getModelManager()
				.getModel(new net.minecraft.resources.ResourceLocation("create", "block/chain_conveyor/guard"));
		float yaw = switch (dir) {
			case EAST -> 90;
			case NORTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
		pose.pushPose();
		pose.translate(0.5, 0.5, 0.5);
		pose.mulPose(Axis.YP.rotationDegrees(yaw));
		pose.translate(-0.5, -0.5, -0.5);
		// One draw with a null render type: a standalone extra model has only the one quad bucket.
		// Create buffers the guard into cutoutMipped; the ghost's faded buffer remaps that anyway.
		var renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
		renderer.renderModel(pose.last(), buffer.getBuffer(RenderType.cutoutMipped()), state, guard,
				1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, null);
		pose.popPose();
	}

	/**
	 * Draws a block model into {@code consumer}, once per render type the model declares. The caller
	 * picks the consumer (the previews use a translucent one for the ghost look), so this is not the
	 * chunk-render path — it just makes sure dynamic models are asked for their quads the way Forge
	 * expects, rather than through the vanilla overload that hands them no context.
	 */
	public static void render(PoseStack pose, VertexConsumer consumer, @Nullable BlockState state, BakedModel model,
							  ModelData data, float red, float green, float blue, int light, int overlay) {
		var renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
		for (RenderType type : renderTypesOf(model, state, data))
			renderer.renderModel(pose.last(), consumer, state, model, red, green, blue, light, overlay, data, type);
	}
}
