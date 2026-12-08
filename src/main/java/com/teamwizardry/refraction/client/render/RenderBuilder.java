package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.teamwizardry.refraction.client.core.BlockPreviewHelper;
import com.teamwizardry.refraction.client.core.RenderLaserUtil;
import com.teamwizardry.refraction.common.block.BlockBuilder;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public class RenderBuilder implements BlockEntityRenderer<TileBuilder, RenderBuilder.State> {
	private static final int GHOST_LIGHT = 0xF000F0;
	private static final float GHOST_ALPHA = 0.5F;
	private static final float FLOW_ALPHA = 0.3F;
	private static final int MAX_SPILL = 2048;
	private static final Map<TileBuilder, Spill> SPILLS = new WeakHashMap<>();

	private final ItemModelResolver itemModelResolver;

	public RenderBuilder(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		@Nullable
		public TileBuilder te;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TileBuilder blockEntity, State state, float partialTicks, Vec3 cameraPosition,
								   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
		state.te = blockEntity;
	}

	@Override
	public void submit(State state, PoseStack ps, SubmitNodeCollector collector, CameraRenderState camera) {
		TileBuilder te = state.te;
		if (te == null || te.getLevel() == null || te.grid == null) return;

		TileBuilder.GroupShape shape = te.groupShape();
		boolean anchorHere = te.getBlockPos().equals(shape.anchor());

		BlockState blockState = te.getBlockState();
		boolean formed = blockState.hasProperty(BlockBuilder.FORMED) && blockState.getValue(BlockBuilder.FORMED);
		if (formed && shape.cube() >= 2 && anchorHere)
			renderFormedBank(te, shape, ps, collector, state.lightCoords);

		if (!te.preview) return;
		if (shape.members() > 1 && shape.cube() == 0) return;
		if (shape.cube() >= 2 && (!anchorHere || !formed)) return;

		BlockPos origin = te.getBlockPos();

		int region = te.desiredGridSize();
		BlockPos c0 = te.cellPos(0, 0, 0);
		BlockPos c1 = te.cellPos(region - 1, region - 1, region - 1);
		double minX = Math.min(c0.getX(), c1.getX()) - origin.getX();
		double minY = Math.min(c0.getY(), c1.getY()) - origin.getY();
		double minZ = Math.min(c0.getZ(), c1.getZ()) - origin.getZ();
		double maxX = Math.max(c0.getX(), c1.getX()) + 1 - origin.getX();
		double maxY = Math.max(c0.getY(), c1.getY()) + 1 - origin.getY();
		double maxZ = Math.max(c0.getZ(), c1.getZ()) + 1 - origin.getZ();
		collector.submitShapeOutline(ps, Shapes.create(new AABB(minX, minY, minZ, maxX, maxY, maxZ)),
				RenderTypes.lines(), ARGB.colorFromFloat(0.6f, 0.2f, 0.85f, 1f), 1.0F, false);

		Vec3 cam = camera.pos;
		double ghostRangeSq = 48 * 48;

		Direction depth = te.groupDirection();
		Direction right = depth.getClockWise();
		BlockPos base = c0;

		int span = Math.min(te.gridSize(), region);
		Map<BlockPos, BlockState> flow = predictedFlow(te, base, right, depth, span);
		GhostLevel ghostLevel = new GhostLevel(te, te.getLevel(), base, right, depth, span, flow);

		for (Map.Entry<BlockPos, BlockState> entry : flow.entrySet()) {
			BlockPos pos = entry.getKey();
			if (cam.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > ghostRangeSq) continue;
			renderGhostLiquid(ps, collector, ghostLevel, entry.getValue(), pos,
					pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ(), FLOW_ALPHA);
		}
		for (int layer = 0; layer < span; layer++) {
			for (int x = 0; x < span; x++) {
				for (int z = 0; z < span; z++) {
					BlockState cell = te.grid[layer][x][z];
					if (cell == null) continue;
					int wx = base.getX() + right.getStepX() * x + depth.getStepX() * z;
					int wy = base.getY() + layer;
					int wz = base.getZ() + right.getStepZ() * x + depth.getStepZ() * z;
					if (cam.distanceToSqr(wx + 0.5, wy + 0.5, wz + 0.5) > ghostRangeSq) continue;
					BlockPos pos = new BlockPos(wx, wy, wz);
					if (!te.getLevel().getBlockState(pos).canBeReplaced()) continue;

					float bx = pos.getX() - origin.getX();
					float by = pos.getY() - origin.getY();
					float bz = pos.getZ() - origin.getZ();

					if (cell.isAir()) {
						submitGhostEntity(te, ps, collector, camera, layer, x, z, bx, by, bz);
						continue;
					}

					BlockState renderState = randomGhostState(te, layer, x, z, cell);
					BlockStateModel ghostModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(renderState);

					if (!renderState.getFluidState().isEmpty())
						renderGhostLiquid(ps, collector, ghostLevel, renderState, pos, bx, by, bz, GHOST_ALPHA);
					if (BlockPreviewHelper.isFluid(renderState)) continue;

					ps.pushPose();
					ps.translate(bx, by, bz);

					Block block = renderState.getBlock();
					BlockEntity be = block instanceof EntityBlock eb ? eb.newBlockEntity(pos, renderState) : null;
					if (be != null) be.setLevel(BlockPreviewHelper.previewLevel(te.getLevel()));
					var ber = be != null ? Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be) : null;

					CompoundTag cellData = te.cellNbt != null ? te.cellNbt[layer][x][z] : null;
					if (ber != null) {
						if (cellData != null && cellData.contains("front_text")) {
							try {
								CompoundTag beTag = be.saveWithoutMetadata(be.getLevel().registryAccess());
								beTag.merge(cellData);
								be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
										net.minecraft.util.ProblemReporter.DISCARDING, be.getLevel().registryAccess(), beTag));
							} catch (Exception ignored) { }
						}
						ps.pushPose();
						float fit = berFitScale(renderState);
						if (fit != 1.0F) {
							ps.translate(0.5, 0.0, 0.5);
							ps.scale(fit, fit, fit);
							ps.translate(-0.5, 0.0, -0.5);
						}
						BlockPreviewHelper.renderBlockEntity(be, ber, 0.0F, ps, collector, camera,
								GHOST_LIGHT, OverlayTexture.NO_OVERLAY);
						ps.popPose();
					}

					if (cellData != null && cellData.contains(TileBuilder.CHAIN_FACING)
							&& TileBuilder.isChainConveyor(renderState))
						BlockPreviewHelper.renderChainGuard(ps, collector, renderState,
								Direction.values()[Math.floorMod(cellData.getByteOr(TileBuilder.CHAIN_FACING, (byte) 0), 6)],
								GHOST_LIGHT, OverlayTexture.NO_OVERLAY);

					boolean hasModel = BlockPreviewHelper.hasQuads(ghostModel, renderState);
					boolean useItemModel = ber == null && !hasModel;
					if (hasModel) {
						BlockPreviewHelper.render(ps, collector, renderState, ghostModel,
								RenderTypes.translucentMovingBlock(), GHOST_LIGHT, OverlayTexture.NO_OVERLAY, GHOST_ALPHA);
					} else if (useItemModel && !block.asItem().equals(Items.AIR)) {
						ps.pushPose();
						ps.translate(0.5, 0.5, 0.5);
						BlockPreviewHelper.applyStateRotation(ps, renderState);
						ItemStackRenderState itemState = new ItemStackRenderState();
						this.itemModelResolver.updateForTopItem(itemState, new ItemStack(block), ItemDisplayContext.NONE,
								te.getLevel(), null, 0);
						itemState.submit(ps, collector, GHOST_LIGHT, OverlayTexture.NO_OVERLAY, 0);
						ps.popPose();
					}
					ps.popPose();
				}
			}
		}
	}

	private void submitGhostEntity(TileBuilder te, PoseStack ps, SubmitNodeCollector collector, CameraRenderState camera,
								   int layer, int x, int z, float bx, float by, float bz) {
		if (te.cellNbt == null) return;
		CompoundTag data = te.cellNbt[layer][x][z];
		if (data == null || data.getBooleanOr("occupied", false) || !data.contains("entity")) return;

		String ent = data.getStringOr("entity", "");
		boolean isPainting = ent.contains("painting");
		boolean isCrystal = ent.contains("end_crystal");
		Level lvl = te.getLevel();
		net.minecraft.core.Vec3i hang = net.minecraft.core.Vec3i.ZERO;
		Entity entity = null;
		try {
			if (isCrystal) {
				var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(lvl, 0.5, 0, 0.5);
				crystal.setShowBottom(false);
				crystal.time = (int) lvl.getGameTime();
				entity = crystal;
			} else if (isPainting) {
				Direction pdir = Direction.values()[Math.floorMod(data.getByteOr("facing", (byte) 0), 6)];
				if (!pdir.getAxis().isHorizontal()) pdir = Direction.NORTH;
				String variant = data.contains("variant") ? data.getStringOr("variant", "") : null;
				int[] size = TileBuilder.paintingCells(lvl, variant);
				hang = TileBuilder.paintingAnchorOffset(pdir, size[0], size[1]);
				CompoundTag et = new CompoundTag();
				et.putString("id", "minecraft:painting");
				et.putInt("TileX", 0);
				et.putInt("TileY", 0);
				et.putInt("TileZ", 0);
				et.putByte("facing", (byte) pdir.get2DDataValue());
				if (variant != null) et.putString("variant", variant);
				entity = net.minecraft.world.entity.EntityType.loadEntityRecursive(et, lvl,
						new net.minecraft.world.entity.EntitySpawnRequest(net.minecraft.world.entity.EntitySpawnReason.COMMAND, false), e -> e);
			} else {
				boolean glow = ent.contains("glow");
				Direction fdir = Direction.values()[Math.floorMod(data.getByteOr("facing", (byte) 0), 6)];
				net.minecraft.world.entity.decoration.ItemFrame frame = glow
						? new net.minecraft.world.entity.decoration.GlowItemFrame(lvl, BlockPos.ZERO, fdir)
						: new net.minecraft.world.entity.decoration.ItemFrame(lvl, BlockPos.ZERO, fdir);
				if (data.contains("item")) {
					Item it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(data.getStringOr("item", "")));
					if (it != null && it != Items.AIR) frame.setItem(new ItemStack(it), false);
				}
				entity = frame;
			}
		} catch (Exception ignored) {
		}

		if (entity != null) {
			submitEntity(entity, ps, collector, camera, 0.0F,
					bx + hang.getX() + (float) entity.getX(),
					by + hang.getY() + (float) entity.getY(),
					bz + hang.getZ() + (float) entity.getZ());
			return;
		}

		ItemStack icon = isPainting ? new ItemStack(Items.PAINTING)
				: isCrystal ? new ItemStack(Items.END_CRYSTAL)
				: new ItemStack(ent.contains("glow") ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME);
		ps.pushPose();
		ps.translate(bx + 0.5, by + 0.5, bz + 0.5);
		ps.rotate(camera.orientation);
		ps.scale(0.5f, 0.5f, 0.5f);
		ItemStackRenderState itemState = new ItemStackRenderState();
		this.itemModelResolver.updateForTopItem(itemState, icon, ItemDisplayContext.GUI, lvl, null, 0);
		itemState.submit(ps, collector, GHOST_LIGHT, OverlayTexture.NO_OVERLAY, 0);
		ps.popPose();
	}

	@SuppressWarnings("unchecked")
	private static <T extends Entity, S extends EntityRenderState> void submitEntity(Entity entity, PoseStack ps,
																					 SubmitNodeCollector collector,
																					 CameraRenderState camera,
																					 float partialTicks,
																					 float x, float y, float z) {
		EntityRenderer<T, S> renderer = (EntityRenderer<T, S>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
		if (renderer == null) return;
		S state = renderer.createRenderState((T) entity, partialTicks);
		Vec3 off = renderer.getRenderOffset(state);
		ps.pushPose();
		ps.translate(x + off.x, y + off.y, z + off.z);
		renderer.submit(state, ps, collector, camera);
		ps.popPose();
	}

	/** One builder model, scaled from the bank's min corner to cover the whole n³ bank. */
	private void renderFormedBank(TileBuilder te, TileBuilder.GroupShape shape, PoseStack ps,
								  SubmitNodeCollector collector, int packedLight) {
		BlockState modelState = te.getBlockState()
				.setValue(BlockBuilder.FORMED, false)
				.setValue(BlockBuilder.CONNECTED, false);
		BlockPos origin = te.getBlockPos();
		int n = shape.cube();
		BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(modelState);
		ps.pushPose();
		ps.translate(shape.min().getX() - origin.getX(),
				shape.min().getY() - origin.getY(),
				shape.min().getZ() - origin.getZ());
		ps.scale(n, n, n);
		BlockPreviewHelper.render(ps, collector, modelState, model,
				RenderTypes.translucentMovingBlock(), packedLight, OverlayTexture.NO_OVERLAY, 1.0F);
		ps.popPose();
	}

	private static float berFitScale(BlockState state) {
		return state.getBlock() instanceof net.minecraft.world.level.block.SignBlock ? 0.86f : 1.0f;
	}

	/**
	 * The world as the blueprint will leave it: the builder's cells laid over the real level.
	 */
	private record GhostLevel(TileBuilder te, Level level, BlockPos base,
							  Direction right, Direction depth, int span,
							  Map<BlockPos, BlockState> flow) implements BlockAndTintGetter {

		@Nullable
		private BlockState cell(BlockPos pos) {
			BlockState spill = flow.get(pos);
			if (spill != null) return spill;
			int layer = pos.getY() - base.getY();
			int dx = pos.getX() - base.getX(), dz = pos.getZ() - base.getZ();
			int x = right.getStepX() * dx + right.getStepZ() * dz;
			int z = depth.getStepX() * dx + depth.getStepZ() * dz;
			if (layer < 0 || layer >= span || x < 0 || x >= span || z < 0 || z >= span) return null;
			BlockState state = te.grid[layer][x][z];
			return state == null || state.isAir() ? null : state;
		}

		@Nonnull
		@Override
		public BlockState getBlockState(@Nonnull BlockPos pos) {
			BlockState cell = cell(pos);
			return cell != null ? cell : level.getBlockState(pos);
		}

		@Nonnull
		@Override
		public FluidState getFluidState(@Nonnull BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Nullable
		@Override
		public BlockEntity getBlockEntity(@Nonnull BlockPos pos) {
			return level.getBlockEntity(pos);
		}

		@Nonnull
		@Override
		public LevelLightEngine getLightEngine() {
			return level.getLightEngine();
		}

		@Override
		public int getBlockTint(@Nonnull BlockPos pos, @Nonnull ColorResolver resolver) {
			return level instanceof BlockAndTintGetter tint ? tint.getBlockTint(pos, resolver) : -1;
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinY() {
			return level.getMinY();
		}

		@Override
		public net.minecraft.world.level.CardinalLighting cardinalLighting() {
			return level instanceof BlockAndTintGetter tint ? tint.cardinalLighting() : net.minecraft.world.level.CardinalLighting.DEFAULT;
		}
	}

	private static final class Spill {
		final long tick;
		final Map<BlockPos, BlockState> cells;

		Spill(long tick, Map<BlockPos, BlockState> cells) {
			this.tick = tick;
			this.cells = cells;
		}
	}

	private static Map<BlockPos, BlockState> predictedFlow(TileBuilder te, BlockPos base, Direction right,
														   Direction depth, int span) {
		long now = te.getLevel().getGameTime();
		Spill cached = SPILLS.get(te);
		if (cached != null && now - cached.tick < 20) return cached.cells;

		Map<BlockPos, BlockState> spill = new HashMap<>();
		Map<BlockPos, Integer> best = new HashMap<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();

		for (int layer = 0; layer < span; layer++)
			for (int x = 0; x < span; x++)
				for (int z = 0; z < span; z++) {
					BlockState cell = te.grid[layer][x][z];
					if (cell == null || !cell.getFluidState().isSource()) continue;
					BlockPos pos = base.offset(right.getStepX() * x + depth.getStepX() * z, layer,
							right.getStepZ() * x + depth.getStepZ() * z);
					best.put(pos, 8);
					queue.add(pos);
				}

		while (!queue.isEmpty() && spill.size() < MAX_SPILL) {
			BlockPos from = queue.poll();
			BlockState here = spill.get(from);
			FluidState fluidHere = here != null ? here.getFluidState() : plannedFluid(te, base, right, depth, span, from);
			if (fluidHere == null || fluidHere.isEmpty()) continue;
			if (!(fluidHere.getType() instanceof FlowingFluid fluid)) continue;

			int amount = best.getOrDefault(from, 0);
			if (amount <= 0) continue;

			BlockPos below = from.below();
			if (open(te, base, right, depth, span, below)) {
				offer(spill, best, queue, below, 8, fluid);
				continue;
			}

			int dropOff = fluid == Fluids.LAVA ? 2 : 1;
			int next = amount - dropOff;
			if (next <= 0) continue;
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos side = from.relative(dir);
				if (open(te, base, right, depth, span, side)) offer(spill, best, queue, side, next, fluid);
			}
		}

		SPILLS.put(te, new Spill(now, spill));
		return spill;
	}

	private static boolean offer(Map<BlockPos, BlockState> spill, Map<BlockPos, Integer> best,
								 ArrayDeque<BlockPos> queue, BlockPos pos, int amount, FlowingFluid fluid) {
		Integer had = best.get(pos);
		if (had != null && had >= amount) return false;
		best.put(pos, amount);
		spill.put(pos, fluid.getFlowing(amount).createLegacyBlock());
		queue.add(pos);
		return true;
	}

	@Nullable
	private static FluidState plannedFluid(TileBuilder te, BlockPos base, Direction right, Direction depth,
										   int span, BlockPos pos) {
		BlockState cell = plannedCell(te, base, right, depth, span, pos);
		return cell == null ? null : cell.getFluidState();
	}

	@Nullable
	private static BlockState plannedCell(TileBuilder te, BlockPos base, Direction right, Direction depth,
										  int span, BlockPos pos) {
		int layer = pos.getY() - base.getY();
		int dx = pos.getX() - base.getX(), dz = pos.getZ() - base.getZ();
		int x = right.getStepX() * dx + right.getStepZ() * dz;
		int z = depth.getStepX() * dx + depth.getStepZ() * dz;
		if (layer < 0 || layer >= span || x < 0 || x >= span || z < 0 || z >= span) return null;
		return te.grid[layer][x][z];
	}

	private static boolean open(TileBuilder te, BlockPos base, Direction right, Direction depth, int span, BlockPos pos) {
		if (!te.getLevel().isLoaded(pos)) return false;
		BlockState planned = plannedCell(te, base, right, depth, span, pos);
		if (planned != null && !planned.isAir() && planned.getFluidState().isEmpty()) return false;
		if (planned != null && planned.getFluidState().isSource()) return false;
		return te.getLevel().getBlockState(pos).canBeReplaced();
	}

	/**
	 * Draws a cell's fluid with the game's own liquid renderer, through the submit-node system.
	 */
	private static void renderGhostLiquid(PoseStack ps, SubmitNodeCollector collector, BlockAndTintGetter level,
										  BlockState state, BlockPos pos, float bx, float by, float bz, float alpha) {
		List<FluidQuad> solid = new ArrayList<>();
		List<FluidQuad> cutout = new ArrayList<>();
		List<FluidQuad> translucent = new ArrayList<>();
		FluidRenderer renderer = new FluidRenderer(Minecraft.getInstance().getModelManager().getFluidStateModelSet());
		try {
			renderer.tesselate(level, pos, (layer, x, y, z, quad, tintColor, brightness, lightCoords) -> {
				FluidQuad data = new FluidQuad(x, y, z, quad, tintColor, brightness, lightCoords);
				switch (layer) {
					case SOLID -> solid.add(data);
					case CUTOUT -> cutout.add(data);
					case TRANSLUCENT -> translucent.add(data);
				}
			}, state, state.getFluidState());
		} catch (Exception ignored) {
			return;
		}

		ps.pushPose();
		ps.translate(bx - (pos.getX() & 15), by - (pos.getY() & 15), bz - (pos.getZ() & 15));
		submitFluidQuads(ps, collector, solid, RenderTypes.solidMovingBlock(), alpha);
		submitFluidQuads(ps, collector, cutout, RenderTypes.cutoutMovingBlock(), alpha);
		submitFluidQuads(ps, collector, translucent, RenderTypes.translucentMovingBlock(), alpha);
		ps.popPose();
	}

	private static void submitFluidQuads(PoseStack ps, SubmitNodeCollector collector, List<FluidQuad> quads,
										 net.minecraft.client.renderer.rendertype.RenderType renderType, float alpha) {
		if (quads.isEmpty()) return;
		collector.submitCustomGeometry(ps, renderType, (pose, buffer) -> {
			VertexConsumer faded = alpha >= 0.999F ? buffer : new RenderModelHelper.FadingVertexConsumer(buffer, alpha);
			QuadInstance instance = new QuadInstance();
			for (FluidQuad data : quads) {
				PoseStack.Pose quadPose = new PoseStack.Pose();
				quadPose.mulPose(pose.pose());
				quadPose.translate(data.x, data.y, data.z);
				instance.setColor(data.tintColor);
				instance.setBrightness((short) data.brightness);
				instance.setLightCoords(data.lightCoords);
				buffer.putBakedQuad(quadPose, data.quad, instance);
			}
		});
	}

	private record FluidQuad(float x, float y, float z,
							 net.minecraft.client.resources.model.geometry.BakedQuad quad,
							 int tintColor, int brightness, int lightCoords) {
	}

	private static BlockState randomGhostState(TileBuilder te, int layer, int x, int z, BlockState original) {
		TileBuilder.RandomPool pool = te.getPool(te.cellPool[layer][x][z]);
		if (pool == null || pool.blocks.isEmpty()) return original;

		long cycle = te.getLevel() != null ? te.getLevel().getGameTime() / 20 : 0;
		long seed = (long) layer * 65536 + (long) x * 256 + z + cycle * 7919;
		Random rand = new Random(seed);

		Block block = pool.blocks.get(rand.nextInt(pool.blocks.size()));
		BlockState state = block.defaultBlockState();

		Direction dir;
		if (pool.dir) {
			dir = randomDirFromMask(pool.dirMask, rand);
		} else {
			dir = extractDirection(original);
		}
		if (state.hasProperty(BlockStateProperties.FACING)) {
			state = state.setValue(BlockStateProperties.FACING, dir);
		} else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			if (dir.getAxis().isHorizontal())
				state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
		}
		if (state.hasProperty(BlockStateProperties.AXIS)) {
			state = state.setValue(BlockStateProperties.AXIS, dir.getAxis());
		}
		if (state.hasProperty(BlockStateProperties.ROTATION_16) && dir.getAxis().isHorizontal()) {
			int rot = switch (dir) {
				case SOUTH -> 0;
				case WEST -> 4;
				case NORTH -> 8;
				case EAST -> 12;
				default -> 0;
			};
			state = state.setValue(BlockStateProperties.ROTATION_16, rot);
		}
		return state;
	}

	private static Direction extractDirection(BlockState state) {
		if (state.hasProperty(BlockStateProperties.FACING))
			return state.getValue(BlockStateProperties.FACING);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		return Direction.NORTH;
	}

	private static Direction randomDirFromMask(byte mask, Random rand) {
		List<Direction> pool = new ArrayList<>();
		for (int i = 0; i < 6; i++)
			if ((mask & (1 << i)) != 0) pool.add(Direction.values()[i]);
		if (pool.isEmpty()) return Direction.NORTH;
		return pool.get(rand.nextInt(pool.size()));
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 512;
	}

	@Override
	public AABB getRenderBoundingBox(TileBuilder blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(256);
	}
}
