package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.BeamHitEvent;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.Tri;
import com.teamwizardry.refraction.common.block.BlockLens;
import com.teamwizardry.refraction.common.block.BlockPrism;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import com.teamwizardry.refraction.common.network.PacketAXYZMarks;
import com.teamwizardry.refraction.common.network.PacketLaserDisplayTick;
import com.teamwizardry.refraction.common.network.PacketHandler;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import javax.annotation.Nonnull;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class EventHandler {
	public static final EventHandler INSTANCE = new EventHandler();

	private EventHandler() {
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void worldUnload(LevelEvent.Unload event) {
		PacketAXYZMarks.controlPoints.clear();
	}

	@SubscribeEvent
	public void worldLoad(LevelEvent.Load event) {
		PacketAXYZMarks.controlPoints.clear();
	}

	@SubscribeEvent
	public void handleGlass(BeamHitEvent event) {
		if (event.getState().getBlock() instanceof ILightSink) return;
		if (event.getResult() != Event.Result.DEFAULT) return;

		Beam beam = event.getBeam();
		Color dye;
		BlockState state = event.getState();
		if (state.getBlock() instanceof StainedGlassBlock) {
			dye = Utils.getColorFromDyeEnum(((StainedGlassBlock) state.getBlock()).getColor());
		} else if (state.getBlock() == Blocks.GLASS_PANE
				|| state.getBlock() == Blocks.GLASS) {
			dye = beam.getColor();
		} else return;

		Color color = new Color(dye.getRed(), dye.getGreen(), dye.getBlue(), (int) (beam.getAlpha() / 1.4));
		fireColor(event.getWorld(), event.getPos(), event.getState(), beam.finalLoc, beam.finalLoc.subtract(beam.initLoc).normalize(), ConfigValues.GLASS_IOR, color, beam);
		event.setResult(Event.Result.DENY);
	}

	private void fireColor(Level world, BlockPos pos, BlockState state, Vec3 hitPos, Vec3 ref, double IORMod, Color color, Beam beam) {
		BlockPrism.RayTraceResultData<Vec3> r = collisionRayTraceLaser(state, world, pos, hitPos.subtract(ref), hitPos.add(ref));
		if (r != null && r.data != null) {
			Vec3 normal = r.data;
			ref = BlockLens.refracted(ConfigValues.AIR_IOR + IORMod, ConfigValues.GLASS_IOR + IORMod, ref, normal).normalize();
			hitPos = r.hitVec;

			for (int i = 0; i < 5; i++) {

				r = collisionRayTraceLaser(state, world, pos, hitPos.add(ref), hitPos);

				if (r != null && r.data != null) {
					normal = r.data.scale(-1);
					Vec3 oldRef = ref;
					ref = BlockLens.refracted(ConfigValues.GLASS_IOR + IORMod, ConfigValues.AIR_IOR + IORMod, ref, normal).normalize();
					if (Double.isNaN(ref.x) || Double.isNaN(ref.y) || Double.isNaN(ref.z)) {
						ref = oldRef;
						break;
					}
					BlockLens.showBeam(world, hitPos, r.hitVec, color);
					hitPos = r.hitVec;
				}
			}

			beam.createSimilarBeam(hitPos, ref, new EffectAesthetic().setColor(color)).spawn();
		}
	}

	private BlockPrism.RayTraceResultData<Vec3> collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {

		Direction facing = Direction.UP;

		Matrix4 matrixA = new Matrix4();
		Matrix4 matrixB = new Matrix4();
		switch (facing) {
			case UP:
			case DOWN:
			case EAST:
				break;
			case NORTH:
				matrixA.rotate(Math.toRadians(270), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(270), new Vec3(0, 1, 0));
				break;
			case SOUTH:
				matrixA.rotate(Math.toRadians(90), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(90), new Vec3(0, 1, 0));
				break;
			case WEST:
				matrixA.rotate(Math.toRadians(180), new Vec3(0, -1, 0));
				matrixB.rotate(Math.toRadians(180), new Vec3(0, 1, 0));
				break;
		}

		Vec3
				a = new Vec3(0.001, 0.001, 0),
				b = new Vec3(1, 0.001, 0.5),
				c = new Vec3(0.001, 0.001, 1),
				A = a.add(0, 0.998, 0),
				B = b.add(0, 0.998, 0),
				C = c.add(0, 0.998, 0);

		Tri[] tris = new Tri[]{
				new Tri(a, b, c),
				new Tri(A, C, B),

				new Tri(a, c, C),
				new Tri(a, C, A),

				new Tri(a, A, B),
				new Tri(a, B, b),

				new Tri(b, B, C),
				new Tri(b, C, c),
		};

		Vec3 posVec = Vec3.atLowerCornerOf(pos);
		Vec3 start = matrixA.apply(startRaw.subtract(posVec).subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5);
		Vec3 end = matrixA.apply(endRaw.subtract(posVec).subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5);

		Tri hitTri = null;
		Vec3 hit = null;
		double shortestSq = Double.POSITIVE_INFINITY;

		for (Tri tri : tris) {
			Vec3 v = tri.trace(start, end);
			if (v != null) {
				double distSq = start.subtract(v).lengthSqr();
				if (distSq < shortestSq) {
					hit = v;
					shortestSq = distSq;
					hitTri = tri;
				}
			}
		}

		if (hit == null)
			return null;

		return new BlockPrism.RayTraceResultData<Vec3>(matrixB.apply(hit.subtract(0.5, 0.5, 0.5)).add(0.5, 0.5, 0.5).add(Vec3.atLowerCornerOf(pos)), Direction.UP, pos).data(matrixB.apply(hitTri.normal()));
	}

	public List<Player> getPlayersWithinRange(Level world, BlockPos pos, double range) {
		List<Player> players = new ArrayList<>();
		for (Player entityplayer : world.players()) {
			if (!entityplayer.isSpectator()) {
				double d0 = entityplayer.distanceToSqr(pos.getX(), pos.getY(), pos.getZ());
				if (range < 0.0D || d0 < range * range) players.add(entityplayer);
			}
		}
		return players;
	}

	@SubscribeEvent
	public void breakBlock(BlockEvent.BreakEvent event) {
		if (event.getState().getBlock() == ModBlocks.LIGHT_BRIDGE.get())
			event.setCanceled(true);
	}

	@SubscribeEvent
	public void tick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
		if (event.phase == net.minecraftforge.event.TickEvent.Phase.START) {
			var server = ServerLifecycleHooks.getCurrentServer();
			if (server != null) {
				var packet = new PacketLaserDisplayTick();
				server.getPlayerList().getPlayers().forEach(player ->
						PacketHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet));
			}
		}
	}
}
