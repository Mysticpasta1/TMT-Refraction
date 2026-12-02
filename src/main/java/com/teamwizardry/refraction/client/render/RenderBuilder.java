package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import com.teamwizardry.refraction.client.core.BlockPreviewHelper;
import com.teamwizardry.refraction.common.block.BlockBuilder;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class RenderBuilder implements BlockEntityRenderer<TileBuilder> {
	@Override
	public net.minecraft.world.phys.AABB getRenderBoundingBox(TileBuilder blockEntity) {
		return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos()).inflate(256);
	}


	@Override
	public void render(TileBuilder te, float partialTicks, PoseStack ps, MultiBufferSource buffer, int packedLight, int packedOverlay) {
		if (te.getLevel() == null || te.grid == null) return;

		TileBuilder.GroupShape shape = te.groupShape();
		boolean anchorHere = te.getBlockPos().equals(shape.anchor());

		// A formed cube bank looks like one giant builder: the members' static models are hidden
		// (FORMED prop) and the anchor draws the 1×1 model scaled to the bank. Gated on the synced
		// blockstate prop too, so it disappears immediately when the bank breaks even while the
		// client's group-shape cache is still catching up.
		BlockState blockState = te.getBlockState();
		boolean formed = blockState.hasProperty(BlockBuilder.FORMED) && blockState.getValue(BlockBuilder.FORMED);
		if (formed && shape.cube() >= 2 && anchorHere)
			renderFormedBank(te, shape, ps, buffer, packedLight);

		// Preview (region outline + ghost blocks): lone builders and formed-bank anchors only.
		// Incomplete or invalid (non-cube) multi-builder arrangements draw no lines at all.
		if (!te.preview) return;
		if (shape.members() > 1 && shape.cube() == 0) return;
		if (shape.cube() >= 2 && (!anchorHere || !formed)) return;

		BlockPos origin = te.getBlockPos();

		// Region outline spans the bank's full build region (16³/32³/64³).
		int region = te.desiredGridSize();
		BlockPos c0 = te.cellPos(0, 0, 0);
		BlockPos c1 = te.cellPos(region - 1, region - 1, region - 1);
		double minX = Math.min(c0.getX(), c1.getX()) - origin.getX();
		double minY = Math.min(c0.getY(), c1.getY()) - origin.getY();
		double minZ = Math.min(c0.getZ(), c1.getZ()) - origin.getZ();
		double maxX = Math.max(c0.getX(), c1.getX()) + 1 - origin.getX();
		double maxY = Math.max(c0.getY(), c1.getY()) + 1 - origin.getY();
		double maxZ = Math.max(c0.getZ(), c1.getZ()) + 1 - origin.getZ();
		VertexConsumer lines = buffer.getBuffer(RenderType.lines());
		LevelRenderer.renderLineBox(ps, lines, minX, minY, minZ, maxX, maxY, maxZ, 0.2f, 0.85f, 1f, 0.6f);

		// Ghost cells rendered as textured block models with 50% alpha transparency.
		BlockRenderDispatcher brd = Minecraft.getInstance().getBlockRenderer();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();

		MultiBufferSource ghostBuffer = fadedBuffer(buffer, 0.5f);
		// Fluid the blueprint never asked for, only what will run out of what it did: drawn fainter than a
		// planned cell, so a pool reads apart from the spill it will make.
		MultiBufferSource flowBuffer = fadedBuffer(buffer, 0.3f);

		// Ghosts drawn only near the camera: a 64³ canvas is 262k cells, and the world lookups +
		// ghost models would crush the frame rate if drawn across the whole region.
		net.minecraft.world.phys.Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		double ghostRangeSq = 48 * 48;

		// Cell positions are linear in the indices; integer math avoids a BlockPos allocation per
		// cell before the distance cull.
		Direction depth = te.groupDirection();
		Direction right = depth.getClockWise();
		BlockPos base = c0;

		int span = Math.min(te.gridSize(), region);
		// Where the painted fluids will end up once they are poured. The blueprint holds sources; the world
		// gets whatever those sources run into, so the preview simulates the spill and draws it too.
		Map<BlockPos, BlockState> flow = predictedFlow(te, base, right, depth, span);
		GhostLevel ghostLevel = new GhostLevel(te, te.getLevel(), base, right, depth, span, flow);

		// The spill itself, drawn before the cells so a planned block sitting in it still reads on top.
		for (Map.Entry<BlockPos, BlockState> entry : flow.entrySet()) {
			BlockPos pos = entry.getKey();
			if (cam.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > ghostRangeSq) continue;
			renderGhostLiquid(brd, ghostLevel, flowBuffer, ps, entry.getValue(), pos,
					pos.getX() - origin.getX(), pos.getY() - origin.getY(), pos.getZ() - origin.getZ());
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
					// Item-frame / painting marker cells: hang the real entity in the preview so it
					// shows as an actual 3-D frame / painting on the wall (and a framed item, if set),
					// instead of a flat billboarded icon. The renderer draws at the pose origin rotated
					// by the entity's facing, so we centre the pose on the cell and call it directly.
					if (te.cellNbt != null && te.cellNbt[layer][x][z] != null) {
						CompoundTag data = te.cellNbt[layer][x][z];
						if (data.getBoolean("occupied")) continue; // painting footprint reservation
						if (data.contains("entity")) {
							String ent = data.getString("entity");
							boolean isPainting = ent.contains("painting");
							boolean isCrystal = ent.contains("end_crystal");
							net.minecraft.world.level.Level lvl = te.getLevel();
							boolean rendered = false;
							// The cell is the canvas's corner, but a vanilla painting hangs its canvas *around* its
							// anchor block — counter-clockwise and up, which turns with the facing. Placement makes
							// the same correction, so the ghost hangs exactly where the painting will.
							net.minecraft.core.Vec3i hang = net.minecraft.core.Vec3i.ZERO;
							try {
								Entity entity;
								if (isCrystal) {
									// A crystal stands centred on its cell floor; no facing, no wall offset.
									var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(
											lvl, 0.5, 0, 0.5);
									crystal.setShowBottom(false);
									// The constructor randomises the animation phase (time = nextInt(100000)),
									// and this ghost is built fresh every frame — left alone it jumps to a
									// random bounce height per frame. The game clock gives the same smooth
									// bob and spin a placed crystal has.
									crystal.time = (int) lvl.getGameTime();
									entity = crystal;
								} else if (isPainting) {
									Direction pdir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
									if (!pdir.getAxis().isHorizontal()) pdir = Direction.NORTH;
									String variant = data.contains("variant") ? data.getString("variant") : null;
									int[] size = TileBuilder.paintingCells(te.getLevel(), variant);
									hang = TileBuilder.paintingAnchorOffset(pdir, size[0], size[1]);
									CompoundTag et = new CompoundTag();
									et.putString("id", "minecraft:painting");
									et.putInt("TileX", 0); et.putInt("TileY", 0); et.putInt("TileZ", 0);
									et.putByte("facing", (byte) pdir.get2DDataValue());
									if (variant != null) et.putString("variant", variant);
									entity = net.minecraft.world.entity.EntityType.create(et, lvl).orElse(null);
								} else {
									boolean glow = ent.contains("glow");
									Direction fdir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
									ItemFrame frame = glow ? new GlowItemFrame(lvl, BlockPos.ZERO, fdir)
											: new ItemFrame(lvl, BlockPos.ZERO, fdir);
									if (data.contains("item")) {
										Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(data.getString("item")));
										if (it != null && it != Items.AIR) frame.setItem(new ItemStack(it), false);
									}
									entity = frame;
								}
								if (entity != null) {
									EntityRenderer r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
									if (r != null) {
										// A hanging entity does not sit at its cell's centre: it is pushed
										// back against the wall it hangs on (and, for multi-block art, offset
										// by half the piece). Both entities were built at BlockPos.ZERO, so
										// their own position is that offset within the cell. The renderer
										// then subtracts its render offset, exactly as the entity render
										// dispatcher would, so add it back here.
										net.minecraft.world.phys.Vec3 off = r.getRenderOffset(entity, partialTicks);
										ps.pushPose();
										ps.translate(bx + hang.getX() + entity.getX() + off.x(),
												by + hang.getY() + entity.getY() + off.y(),
												bz + hang.getZ() + entity.getZ() + off.z());
										r.render(entity, entity.getYRot(), partialTicks, ps, ghostBuffer, 0xF000F0);
										ps.popPose();
										rendered = true;
									}
								}
							} catch (Exception ignored) { }
							if (!rendered) {
								// Fallback: a camera-facing item icon so the cell is still visible.
								ItemStack icon = isPainting ? new ItemStack(Items.PAINTING)
										: isCrystal ? new ItemStack(Items.END_CRYSTAL)
										: new ItemStack(ent.contains("glow") ? Items.GLOW_ITEM_FRAME : Items.ITEM_FRAME);
								ps.pushPose();
								ps.translate(bx + 0.5, by + 0.5, bz + 0.5);
								ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
								ps.scale(0.5f, 0.5f, 0.5f);
								Minecraft.getInstance().getItemRenderer().renderStatic(icon,
										net.minecraft.world.item.ItemDisplayContext.GUI, 0xF000F0, OverlayTexture.NO_OVERLAY,
										ps, buffer, lvl, 0);
								ps.popPose();
							}
							continue;
						}
					}
					continue;
				}

					BlockState renderState = randomGhostState(te, layer, x, z, cell);
					var ghostModel = brd.getBlockModel(renderState);
					var ghostData = BlockPreviewHelper.modelData(ghostModel, renderState, te.getLevel(), pos);

					// Fluids go through the game's own liquid renderer, given a view of the world that also
					// knows the blueprint's cells. Hand-built cubes never looked right; the real renderer gets
					// the height, the still/flowing sprites, the tint and the corner slopes for free — for any
					// fluid — and culls the faces between neighbouring cells, so a body of liquid stops
					// z-fighting itself.
					if (!renderState.getFluidState().isEmpty())
						renderGhostLiquid(brd, ghostLevel, ghostBuffer, ps, renderState, pos, bx, by, bz);
					if (BlockPreviewHelper.isFluid(renderState)) continue; // a fluid block has nothing else to draw

					ps.pushPose();
					ps.translate(bx, by, bz);
					// The block's own renderer goes first, and whether it draws anything decides the rest.
					//
					// A block-entity renderer is not only for blocks with no model (signs, beds, chests): it is
					// also where the parts a model cannot hold live — a Create press's head, a deployer's pole,
					// the shaft inside a casing. Those renderers bow out entirely when Flywheel is on (Flywheel
					// draws them, and only for blocks really in the world), so they draw nothing here, and the
					// block model on its own is a machine with its moving parts missing. When that happens the
					// whole shape is in the block's item model — Create ships a separate, complete one for exactly
					// this — so the ghost draws that instead of the half-a-machine block model.
					Block block = renderState.getBlock();
					BlockEntity be = block instanceof EntityBlock eb ? eb.newBlockEntity(pos, renderState) : null;
					// The ghost gets a stand-in for the world, not the world itself. It needs *a* level (without
					// one, BedRenderer draws both halves facing south, and Create's renderers skip a level-less
					// entity outright), but if it were the real level, Flywheel would claim Create's machines
					// and draw nothing here. See BlockPreviewHelper.
					if (be != null) be.setLevel(BlockPreviewHelper.previewLevel(te.getLevel()));
					var ber = be != null ? Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be) : null;

					CompoundTag cellData = te.cellNbt != null ? te.cellNbt[layer][x][z] : null;
					boolean berDrew = false;
					if (ber != null) {
						// Merge any sign text from the cell's data into the ghost entity so the preview shows the
						// same text the placed sign will carry.
						if (cellData != null && cellData.contains("front_text")) {
							try {
								CompoundTag beTag = be.saveWithoutMetadata(be.getLevel().registryAccess());
								beTag.merge(cellData);
								be.loadWithComponents(beTag, be.getLevel().registryAccess());
							} catch (Exception ignored) { }
						}
						ps.pushPose();
						// Vanilla draws a standing sign's board up to y ≈ 1.083, poking into the cell above. Shrink
						// the ghost about the block's base so the preview stays inside the cell it will occupy.
						float fit = berFitScale(renderState);
						if (fit != 1.0F) {
							ps.translate(0.5, 0.0, 0.5);
							ps.scale(fit, fit, fit);
							ps.translate(-0.5, 0.0, -0.5);
						}
						berDrew = BlockPreviewHelper.renderBlockEntity(be, ber, partialTicks, ps, ghostBuffer,
								0xF000F0, OverlayTexture.NO_OVERLAY);
						ps.popPose();
					}

					// A chain conveyor's chain port: Create only draws it per chain connection, which is
					// block-entity data a blueprint doesn't have. The painted cell facing stands in.
					if (cellData != null && cellData.contains(TileBuilder.CHAIN_FACING)
							&& TileBuilder.isChainConveyor(renderState))
						BlockPreviewHelper.renderChainGuard(ps, ghostBuffer, renderState,
								Direction.values()[Math.floorMod(cellData.getByte(TileBuilder.CHAIN_FACING), 6)],
								0xF000F0, OverlayTexture.NO_OVERLAY);

					// The renderer draws the parts a model cannot hold (a press's head, a conveyor's wheel); the
					// block model draws the base. A machine needs both, so both are drawn.
					boolean hasModel = BlockPreviewHelper.hasQuads(ghostModel, renderState, ghostData);
					// Only when neither had anything to show is the item model worth a try.
					boolean useItemModel = !berDrew && !hasModel;
					ItemStack itemStack = useItemModel ? new ItemStack(block) : ItemStack.EMPTY;
					if (hasModel) {
						VertexConsumer consumer = ghostBuffer.getBuffer(RenderType.translucent());
						// Through the model's own render types and model data: a dynamic model (connected textures,
						// Create's) builds its quads from those, and the vanilla overload hands it neither.
						BlockPreviewHelper.render(ps, consumer, renderState, ghostModel, ghostData,
								1.0F, 1.0F, 1.0F, 0xF000F0, OverlayTexture.NO_OVERLAY);
					} else if (useItemModel && !itemStack.isEmpty()) {
						// Last resort, for a block with no model and a renderer that gave us nothing. An item model
						// carries none of the blockstate's rotation, so it has to be turned to face the way the cell
						// says — otherwise every cog would lie on the same axis.
						ps.pushPose();
						ps.translate(0.5, 0.5, 0.5);
						BlockPreviewHelper.applyStateRotation(ps, renderState);
						var itemRenderer = Minecraft.getInstance().getItemRenderer();
						itemRenderer.render(itemStack, net.minecraft.world.item.ItemDisplayContext.NONE, false, ps,
								ghostBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY,
								itemRenderer.getModel(itemStack, te.getLevel(), null, 0));
						ps.popPose();
					}
					// A waterlogged block needs nothing more: its own fluid state is water, so the liquid
					// renderer above already drew the water around it.
					ps.popPose();
				}
			}
		}

		RenderSystem.disableBlend();
	}

	/** One builder model, scaled from the bank's min corner to cover the whole n³ bank. */
	private void renderFormedBank(TileBuilder te, TileBuilder.GroupShape shape, PoseStack ps,
								  MultiBufferSource buffer, int packedLight) {
		BlockRenderDispatcher brd = Minecraft.getInstance().getBlockRenderer();
		// The FORMED=false / CONNECTED=false variant carries the full builder geometry (with the
		// facing rotation baked in) — not the hollow shell the connected block model would show.
		BlockState modelState = te.getBlockState()
				.setValue(BlockBuilder.FORMED, false)
				.setValue(BlockBuilder.CONNECTED, false);
		BlockPos origin = te.getBlockPos();
		int n = shape.cube();
		ps.pushPose();
		ps.translate(shape.min().getX() - origin.getX(),
				shape.min().getY() - origin.getY(),
				shape.min().getZ() - origin.getZ());
		ps.scale(n, n, n);
		VertexConsumer consumer = buffer.getBuffer(RenderType.translucent());
		brd.getModelRenderer().renderModel(ps.last(), consumer, modelState, brd.getBlockModel(modelState),
				1.0F, 1.0F, 1.0F, packedLight, OverlayTexture.NO_OVERLAY);
		ps.popPose();
	}

	/**
	 * Uniform scale that keeps a block-entity ghost inside the cell it will occupy. Only signs need
	 * it: vanilla draws a standing sign's board up to y ≈ 1.083. Banners really are two blocks tall
	 * in the world, so they are left alone here (the editor grid shrinks them to fit one cell).
	 */
	private static float berFitScale(BlockState state) {
		return state.getBlock() instanceof net.minecraft.world.level.block.SignBlock ? 0.86f : 1.0f;
	}

	/**
	 * The world as the blueprint will leave it: the builder's cells laid over the real level.
	 *
	 * <p>Handed to the liquid renderer so that it sees the blueprint's other fluid cells as neighbours.
	 * Against the real world alone, every ghost fluid cell believes it stands alone in the air, draws all
	 * of its faces, and the faces buried between neighbouring cells z-fight each other — which is what made
	 * the ghost water flicker. Lighting and tint still come from the real level.</p>
	 */
	private record GhostLevel(TileBuilder te, net.minecraft.world.level.Level level, BlockPos base,
							  Direction right, Direction depth, int span,
							  Map<BlockPos, BlockState> flow) implements net.minecraft.world.level.BlockAndTintGetter {

		@Nullable
		private BlockState cell(BlockPos pos) {
			BlockState spill = flow.get(pos);
			if (spill != null) return spill;
			int layer = pos.getY() - base.getY();
			int dx = pos.getX() - base.getX(), dz = pos.getZ() - base.getZ();
			// The grid's axes are the builder's, not the world's.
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
		public net.minecraft.world.level.material.FluidState getFluidState(@Nonnull BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Nullable
		@Override
		public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(@Nonnull BlockPos pos) {
			return level.getBlockEntity(pos);
		}

		@Override
		public float getShade(@Nonnull Direction direction, boolean shade) {
			return level.getShade(direction, shade);
		}

		@Nonnull
		@Override
		public net.minecraft.world.level.lighting.LevelLightEngine getLightEngine() {
			return level.getLightEngine();
		}

		@Override
		public int getBlockTint(@Nonnull BlockPos pos, @Nonnull net.minecraft.world.level.ColorResolver resolver) {
			return level.getBlockTint(pos, resolver);
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinBuildHeight() {
			return level.getMinBuildHeight();
		}
	}

	/** The scene buffer with every colour's alpha scaled — what makes a ghost a ghost. */
	private static MultiBufferSource fadedBuffer(MultiBufferSource buffer, float alpha) {
		return rt -> {
			VertexConsumer parent = buffer.getBuffer(ghostRenderType(rt));
			return new VertexConsumer() {
				public VertexConsumer addVertex(float x, float y, float z) { parent.addVertex(x, y, z); return this; }
				public VertexConsumer setColor(int r, int g, int b, int a) { parent.setColor(r, g, b, (int) (a * alpha)); return this; }
				public VertexConsumer setColor(float r, float g, float b, float a) { parent.setColor(r, g, b, a * alpha); return this; }
				public VertexConsumer setUv(float u, float v) { parent.setUv(u, v); return this; }
				public VertexConsumer setUv1(int u, int v) { parent.setUv1(u, v); return this; }
				public VertexConsumer setUv2(int u, int v) { parent.setUv2(u, v); return this; }
				public VertexConsumer setNormal(float x, float y, float z) { parent.setNormal(x, y, z); return this; }
			};
		};
	}

	/**
	 * The render type a ghost actually draws a chunk layer with. The fade works by halving vertex
	 * alpha, but the chunk layers can't show it: solid ignores alpha outright, and the cutouts
	 * <em>discard</em> any fragment under half alpha (cutout_mipped's shader tests
	 * {@code color.a < 0.5}, and 50% of 255 rounds to 127/255, just under). That silently erased the
	 * wheel off Create's chain conveyor — its renderer buffers the wheel into cutoutMipped, the
	 * shader dropped every fragment, and because the vertices were still emitted the "renderer drew
	 * something" check held true and no fallback stepped in. Translucent shares the BLOCK vertex
	 * format and the block atlas, so the same vertices draw there — faded, as intended.
	 */
	private static RenderType ghostRenderType(RenderType rt) {
		if (rt != RenderType.translucent() && RenderType.chunkBufferLayers().contains(rt))
			return RenderType.translucent();
		return rt;
	}

	/** One tile's simulated spill, kept for a second so the flood fill doesn't run every frame. */
	private record Spill(long tick, Map<BlockPos, BlockState> cells) { }

	private static final java.util.Map<TileBuilder, Spill> SPILLS = new java.util.WeakHashMap<>();
	/** A spill this big is a mistake in the blueprint, not a pond. Stops a stray source eating the frame. */
	private static final int MAX_SPILL = 2048;

	/**
	 * Where the blueprint's fluids will run once poured, as the fluid states they will settle into.
	 *
	 * <p>A blueprint stores sources, but a source is only the start of it: what a player sees afterwards is
	 * mostly flowing fluid, spreading and falling through everything the blueprint leaves empty. Simulating
	 * it here is what lets the preview answer "where will the water go" before a drop is placed.</p>
	 *
	 * <p>The rules are vanilla's, coarsely: fluid falls if it can, otherwise it spreads sideways, losing a
	 * level a step (two, for lava, as it does outside the Nether). Kept for a second at a time — a flood
	 * fill per frame over a 64³ region would cost far more than it is worth.</p>
	 */
	private static Map<BlockPos, BlockState> predictedFlow(TileBuilder te, BlockPos base, Direction right,
														  Direction depth, int span) {
		long now = te.getLevel().getGameTime();
		Spill cached = SPILLS.get(te);
		if (cached != null && now - cached.tick() < 20) return cached.cells();

		Map<BlockPos, BlockState> spill = new HashMap<>();
		Map<BlockPos, Integer> best = new HashMap<>();
		java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();

		// Seed from every source the blueprint plans. Planned cells are drawn as themselves, so they are
		// only starting points here, never part of the spill.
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

			// Straight down first, at full strength — a falling fluid keeps its level, and a fluid that can
			// fall does not also spread sideways.
			BlockPos below = from.below();
			if (open(te, base, right, depth, span, below)) {
				offer(spill, best, queue, below, 8, fluid, true);
				continue;
			}

			int dropOff = fluid.isSame(Fluids.LAVA) ? 2 : 1;
			int next = amount - dropOff;
			if (next <= 0) continue;
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos side = from.relative(dir);
				if (open(te, base, right, depth, span, side)) offer(spill, best, queue, side, next, fluid, false);
			}
		}

		SPILLS.put(te, new Spill(now, spill));
		return spill;
	}

	/** Records a spill cell if this is the most fluid to have reached it, and queues it to spread on. */
	private static boolean offer(Map<BlockPos, BlockState> spill, Map<BlockPos, Integer> best,
								 java.util.Deque<BlockPos> queue, BlockPos pos, int amount, FlowingFluid fluid,
								 boolean falling) {
		Integer had = best.get(pos);
		if (had != null && had >= amount) return false;
		best.put(pos, amount);
		spill.put(pos, fluid.getFlowing(amount, falling).createLegacyBlock());
		queue.add(pos);
		return true;
	}

	/** The fluid a blueprint cell plans at this position, if any. */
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

	/**
	 * Whether fluid can run into this position: the blueprint plans nothing solid there and the world will
	 * not stop it either. A cell the blueprint fills is not open — the block will be standing there by the
	 * time the fluid arrives.
	 */
	private static boolean open(TileBuilder te, BlockPos base, Direction right, Direction depth, int span, BlockPos pos) {
		if (!te.getLevel().isLoaded(pos)) return false;
		BlockState planned = plannedCell(te, base, right, depth, span, pos);
		if (planned != null && !planned.isAir() && planned.getFluidState().isEmpty()) return false;
		if (planned != null && planned.getFluidState().isSource()) return false; // already a pool of its own
		return te.getLevel().getBlockState(pos).canBeReplaced();
	}

	/**
	 * Draws a cell's fluid with the game's own liquid renderer.
	 *
	 * <p>That renderer is built for the chunk mesher: it takes no pose and writes chunk-local coordinates,
	 * so the pose is shifted by the block's position within its chunk and the vertices are put back through
	 * it on the way out. In exchange the fluid is drawn exactly as the game draws it.</p>
	 */
	private static void renderGhostLiquid(BlockRenderDispatcher brd, net.minecraft.world.level.BlockAndTintGetter level,
										  MultiBufferSource buffer, PoseStack ps, BlockState state, BlockPos pos,
										  float bx, float by, float bz) {
		ps.pushPose();
		ps.translate(bx - (pos.getX() & 15), by - (pos.getY() & 15), bz - (pos.getZ() & 15));
		VertexConsumer consumer = BlockPreviewHelper.posed(buffer.getBuffer(RenderType.translucent()), ps.last().pose());
		try {
			brd.renderLiquid(pos, level, consumer, state, state.getFluidState());
		} catch (Exception ignored) { }
		ps.popPose();
	}

	private static BlockState randomGhostState(TileBuilder te, int layer, int x, int z, BlockState original) {
		TileBuilder.RandomPool pool = te.getPool(te.cellPool[layer][x][z]);
		if (pool == null || pool.blocks.isEmpty()) return original;

		// The time term makes unbuilt pool cells cycle through their pool's possibilities once a
		// second, so the hologram advertises the randomness instead of freezing one arrangement.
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
	public boolean shouldRenderOffScreen(TileBuilder te) {
		return true;
	}

	@Override
	public int getViewDistance() {
		// Far enough that a 3³ bank's 64-block-deep region doesn't pop out while still visible.
		return 512;
	}
}
