package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import com.teamwizardry.refraction.common.block.BlockBuilder;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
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
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RenderBuilder implements BlockEntityRenderer<TileBuilder> {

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

		MultiBufferSource ghostBuffer = rt -> {
			VertexConsumer parent = buffer.getBuffer(rt);
			return new VertexConsumer() {
				public VertexConsumer vertex(double x, double y, double z) { parent.vertex(x, y, z); return this; }
				public VertexConsumer color(int r, int g, int b, int a) { parent.color(r, g, b, (int)(a * 0.5f)); return this; }
				public VertexConsumer color(float r, float g, float b, float a) { parent.color(r, g, b, a * 0.5f); return this; }
				public VertexConsumer uv(float u, float v) { parent.uv(u, v); return this; }
				public VertexConsumer overlayCoords(int u, int v) { parent.overlayCoords(u, v); return this; }
				public VertexConsumer uv2(int u, int v) { parent.uv2(u, v); return this; }
				public VertexConsumer normal(float x, float y, float z) { parent.normal(x, y, z); return this; }
				public void endVertex() { parent.endVertex(); }
				public void defaultColor(int r, int g, int b, int a) { parent.defaultColor(r, g, b, a); }
				public void unsetDefaultColor() { parent.unsetDefaultColor(); }
			};
		};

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
							net.minecraft.world.level.Level lvl = te.getLevel();
							boolean rendered = false;
							try {
								Entity entity;
								if (isPainting) {
									Direction pdir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
									if (!pdir.getAxis().isHorizontal()) pdir = Direction.NORTH;
									CompoundTag et = new CompoundTag();
									et.putString("id", "minecraft:painting");
									et.putInt("TileX", 0); et.putInt("TileY", 0); et.putInt("TileZ", 0);
									et.putByte("facing", (byte) pdir.get2DDataValue());
									if (data.contains("variant")) et.putString("variant", data.getString("variant"));
									entity = net.minecraft.world.entity.EntityType.create(et, lvl).orElse(null);
								} else {
									boolean glow = ent.contains("glow");
									Direction fdir = Direction.values()[Math.floorMod(data.getByte("facing"), 6)];
									ItemFrame frame = glow ? new GlowItemFrame(lvl, BlockPos.ZERO, fdir)
											: new ItemFrame(lvl, BlockPos.ZERO, fdir);
									if (data.contains("item")) {
										Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(data.getString("item")));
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
										ps.translate(bx + entity.getX() + off.x(),
												by + entity.getY() + off.y(),
												bz + entity.getZ() + off.z());
										r.render(entity, entity.getYRot(), partialTicks, ps, ghostBuffer, 0xF000F0);
										ps.popPose();
										rendered = true;
									}
								}
							} catch (Exception ignored) { }
							if (!rendered) {
								// Fallback: a camera-facing item icon so the cell is still visible.
								ItemStack icon = isPainting ? new ItemStack(Items.PAINTING)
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

					// Fluids (water / lava) have no block model or BER: draw a translucent cube so
					// the preview shows where liquid will be placed.
					if (isFluidBlock(renderState)) {
						ps.pushPose();
						ps.translate(bx, by, bz);
						fillCube(ps, ghostBuffer.getBuffer(RenderType.translucent()), 0, 0, 0,
								fluidColor(renderState), fluidSprite(renderState));
						ps.popPose();
						continue;
					}

					ps.pushPose();
					ps.translate(bx, by, bz);
				if (isModelEmpty(ghostModel, renderState)) {
					// Signs, beds, banners, chests… have no static model — a block-entity
					// renderer draws them in the world. Show them as real blocks in the preview
					// (the GUI grid keeps their item icon), falling back to the floating
					// item only if no renderer is available.
					Block block = renderState.getBlock();
					BlockEntity be = block instanceof EntityBlock eb ? eb.newBlockEntity(pos, renderState) : null;
					// Without a level, BedRenderer takes its item-render path and draws BOTH halves
					// facing south — so every bed ghost showed two beds, none of them turned.
					if (be != null) be.setLevel(te.getLevel());
					var ber = be != null ? Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(be) : null;
				if (ber != null) {
					// Merge any sign text from the cell's data into the ghost entity so the preview
					// shows the same text the placed sign will carry.
					CompoundTag cellData = te.cellNbt != null ? te.cellNbt[layer][x][z] : null;
					if (cellData != null && cellData.contains("front_text")) {
						try {
							CompoundTag beTag = be.saveWithoutMetadata();
							beTag.merge(cellData);
							be.load(beTag);
						} catch (Exception ignored) { }
					}
					ps.pushPose();
					// Vanilla draws a standing sign's board up to y ≈ 1.083, poking into the cell
					// above. Shrink the ghost about the block's base so the preview stays inside the
					// cell the sign will actually occupy.
					float fit = berFitScale(renderState);
					if (fit != 1.0F) {
						ps.translate(0.5, 0.0, 0.5);
						ps.scale(fit, fit, fit);
						ps.translate(-0.5, 0.0, -0.5);
					}
					try {
						ber.render(be, partialTicks, ps, ghostBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY);
					} catch (Exception ignored) { }
					ps.popPose();
					} else {
						// Fallback: a camera-facing item icon so the cell is still visible. Pushed so
						// the billboard pose doesn't leak into the waterlogging sheet drawn below.
						ps.pushPose();
						ps.translate(0.5, 0.5, 0.5);
						ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
						ps.scale(0.6f, 0.6f, 0.6f);
						Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(renderState.getBlock()),
								net.minecraft.world.item.ItemDisplayContext.GUI, 0xF000F0, OverlayTexture.NO_OVERLAY,
								ps, buffer, te.getLevel(), 0);
						ps.popPose();
					}
					} else {
						VertexConsumer consumer = ghostBuffer.getBuffer(RenderType.translucent());
						brd.getModelRenderer().renderModel(ps.last(), consumer, renderState, ghostModel, 1.0F, 1.0F, 1.0F, 0xF000F0, OverlayTexture.NO_OVERLAY);
					}
					// Waterlogged blocks: a translucent sheet of water over the block.
					if (renderState.hasProperty(BlockStateProperties.WATERLOGGED)
							&& renderState.getValue(BlockStateProperties.WATERLOGGED)) {
						fillCube(ps, ghostBuffer.getBuffer(RenderType.translucent()), 0, 0, 0, 0x802E6FB0,
								fluidSprite(Blocks.WATER.defaultBlockState()));
					}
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

	/** Blocks drawn as translucent fluids (water / lava) rather than a 3-D model. */
	private static boolean isFluidBlock(BlockState state) {
		Block b = state.getBlock();
		return b == Blocks.WATER || b == Blocks.LAVA || b instanceof LiquidBlock;
	}

	/** ARGB colour for a fluid block (opaque component reused as alpha by callers). */
	private static int fluidColor(BlockState state) {
		return state.getBlock() == Blocks.LAVA ? 0xFFB0431F : 0xFF2E6FB0;
	}

	/**
	 * The still-fluid sprite a fluid block draws with. {@code RenderType.translucent()} samples the
	 * block atlas, so a cube built with u = v = 0 lands on whatever texel sits in the atlas corner —
	 * usually fully transparent, which is why fluid ghosts were invisible.
	 */
	private static net.minecraft.client.renderer.texture.TextureAtlasSprite fluidSprite(BlockState state) {
		return Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
	}

	/** Draws a unit translucent cube (a..a+1) at the current pose — used for fluids / waterlogging. */
	private static void fillCube(PoseStack ps, VertexConsumer vc, float x, float y, float z, int color,
								 net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
		Matrix4f m = ps.last().pose();
		float r = ((color >> 16) & 0xFF) / 255f, g = ((color >> 8) & 0xFF) / 255f, b = (color & 0xFF) / 255f, a = ((color >> 24) & 0xFF) / 255f;
		float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
		float x2 = x + 1, y2 = y + 1, z2 = z + 1;
		face(vc, m, x, y, z, x2, y, z, x2, y2, z, x, y2, z, 0, 0, -1, r, g, b, a, u0, v0, u1, v1);   // -Z
		face(vc, m, x2, y, z2, x, y, z2, x, y2, z2, x2, y2, z2, 0, 0, 1, r, g, b, a, u0, v0, u1, v1);  // +Z
		face(vc, m, x, y, z2, x, y, z, x, y2, z, x, y2, z2, 0, -1, 0, r, g, b, a, u0, v0, u1, v1);     // -Y
		face(vc, m, x, y2, z, x, y2, z2, x2, y2, z2, x2, y2, z, 0, 1, 0, r, g, b, a, u0, v0, u1, v1);   // +Y
		face(vc, m, x, y, z, x, y, z2, x, y2, z2, x, y2, z, -1, 0, 0, r, g, b, a, u0, v0, u1, v1);      // -X
		face(vc, m, x2, y, z2, x2, y, z, x2, y2, z, x2, y2, z2, 1, 0, 0, r, g, b, a, u0, v0, u1, v1);    // +X
	}

	private static void face(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
			float x2, float y2, float z2, float x3, float y3, float z3, float nx, float ny, float nz,
			float r, float g, float b, float a, float u0, float v0, float u1, float v1) {
		v(vc, m, x0, y0, z0, nx, ny, nz, r, g, b, a, u0, v1);
		v(vc, m, x1, y1, z1, nx, ny, nz, r, g, b, a, u1, v1);
		v(vc, m, x2, y2, z2, nx, ny, nz, r, g, b, a, u1, v0);
		v(vc, m, x2, y2, z2, nx, ny, nz, r, g, b, a, u1, v0);
		v(vc, m, x3, y3, z3, nx, ny, nz, r, g, b, a, u0, v0);
		v(vc, m, x0, y0, z0, nx, ny, nz, r, g, b, a, u0, v1);
	}

	private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, float nx, float ny, float nz,
			float r, float g, float b, float a, float u, float v) {
		vc.vertex(m, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(nx, ny, nz).endVertex();
	}

	/** True when a block's baked model has no quads (signs, beds, banners… use a BER, not a model). */
	private static boolean isModelEmpty(net.minecraft.client.resources.model.BakedModel model, BlockState state) {
		net.minecraft.util.RandomSource rand = net.minecraft.util.RandomSource.create(42L);
		if (!model.getQuads(state, null, rand).isEmpty()) return false;
		for (Direction d : Direction.values())
			if (!model.getQuads(state, d, rand).isEmpty()) return false;
		return true;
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
