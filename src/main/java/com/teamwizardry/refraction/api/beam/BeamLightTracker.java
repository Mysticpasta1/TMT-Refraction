package com.teamwizardry.refraction.api.beam;

import com.teamwizardry.refraction.common.block.BlockBeamLight;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Lights up the path of active beams by placing {@link BlockBeamLight} blocks in the air along the
 * beam at intervals. The tracker only keeps a "freshness" TTL per position; the light block itself
 * is self-expiring (persisted scheduled ticks + random-tick sweep — see {@link BlockBeamLight}), so
 * a server crash mid-beam can never orphan lights: on reload the saved scheduled tick fires,
 * {@link #isFresh} is false (this map is empty after a restart), and the block removes itself.
 *
 * <p>Vanilla lighting is colourless, so the emitted light level scales with the beam's strength
 * (alpha); the beam's own render still shows the colour.</p>
 */
public class BeamLightTracker {

	/**
	 * Vanilla lighting does not propagate colour, so every block along the beam gets its own marker to
	 * keep the light hugging the beam. Colorful Lighting <em>does</em> propagate and blend colour between
	 * sources, so under it the path is lit with far fewer markers — see {@link #spacing()}. Fewer markers
	 * means proportionally fewer coloured-light flood-fills as a beam sweeps, which is the whole cost.
	 */
	private static final int VANILLA_SPACING = 1;
	/**
	 * Under Colorful Lighting a level-N source lights ~N blocks out, and beam levels never drop below 4
	 * ({@link BlockBeamLight}), so markers 3 apart still overlap and leave no gaps — at a third of the
	 * block churn.
	 */
	private static final int COLORED_SPACING = 3;
	private static final int TTL = 5;

	/**
	 * Beam lights carry no collision, shape or redstone behaviour, so placing and removing them needs
	 * neither neighbour updates nor shape updates — only a client sync. Dropping those flags removes six
	 * neighbour notifications (and their {@code updateShape} calls) per block touched, which for a
	 * sweeping beam under Colorful Lighting is the difference between a stutter and none. Lighting still
	 * updates: the light engine reacts to the emission change through the chunk, independent of these
	 * flags.
	 */
	public static final int LIGHT_FLAGS = net.minecraft.world.level.block.Block.UPDATE_CLIENTS
			| net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;

	private static int spacing() {
		return BlockBeamLight.hasColorfulLighting() ? COLORED_SPACING : VANILLA_SPACING;
	}

	private static final Map<Level, Map<BlockPos, Integer>> LIGHTS = new WeakHashMap<>();
	/**
	 * Game-time stamp of the first beam to touch each position in the current tick. That beam
	 * writes level AND colour absolutely — so a beam whose colour or strength changes updates its
	 * light immediately — while later beams in the same tick may only override if stronger, keeping
	 * crossing beams from flip-flopping the block every tick.
	 */
	private static final Map<Level, Map<BlockPos, Long>> CLAIMS = new WeakHashMap<>();

	static {
		MinecraftForge.EVENT_BUS.register(new BeamLightTracker());
	}

	/** Beams that light nothing: their markers would move every tick, at the cost of a light update each. */
	private static final Set<String> UNLIT_BEAMS = Set.of("disco_ball_beam");

	/** Called from {@link Beam#spawn()} server-side after the trace completes. */
	public static void addBeam(Level world, Beam beam) {
		if (world.isClientSide || beam.trace == null) return;
		if (UNLIT_BEAMS.contains(beam.customName)) return;
		int alpha = beam.getAlpha();
		if (alpha < 32) return;
		int lightLevel = Math.max(4, Math.min(15, alpha * 15 / 255));

		Map<BlockPos, Integer> lights = LIGHTS.computeIfAbsent(world, w -> new HashMap<>());
		Map<BlockPos, Long> claims = CLAIMS.computeIfAbsent(world, w -> new HashMap<>());
		long now = world.getGameTime();

		BlockBeamLight.Tint tint = BlockBeamLight.Tint.nearest(beam.getColor());

		Vec3 dir = beam.slope.normalize();
		double length = beam.initLoc.distanceTo(beam.finalLoc);
		int spacing = spacing();

		// Step in doubles and floor into a reusable mutable position: no Vec3/BlockPos allocated per
		// step. An immutable copy is only taken when a marker is actually written to the maps.
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		int prevX = Integer.MIN_VALUE, prevY = Integer.MIN_VALUE, prevZ = Integer.MIN_VALUE;

		for (double d = spacing / 2.0; d < length; d += spacing) {
			int x = Mth.floor(beam.initLoc.x + dir.x * d);
			int y = Mth.floor(beam.initLoc.y + dir.y * d);
			int z = Mth.floor(beam.initLoc.z + dir.z * d);
			// A shallow-angled beam can floor two successive samples onto the same block; skip the repeat.
			if (x == prevX && y == prevY && z == prevZ) continue;
			prevX = x;
			prevY = y;
			prevZ = z;
			cursor.set(x, y, z);

			BlockState state = world.getBlockState(cursor);
			if (state.isAir()) {
				world.setBlock(cursor, ModBlocks.BEAM_LIGHT.get().defaultBlockState()
						.setValue(BlockBeamLight.LEVEL, lightLevel)
						.setValue(BlockBeamLight.COLOR, tint), LIGHT_FLAGS);
			} else if (state.is(ModBlocks.BEAM_LIGHT.get())) {
				Long claim = claims.get(cursor);
				boolean claimedThisTick = claim != null && claim == now;
				int curLevel = state.getValue(BlockBeamLight.LEVEL);
				BlockBeamLight.Tint curTint = state.getValue(BlockBeamLight.COLOR);
				// First beam this tick syncs the light exactly (colour and strength, up or down); a later
				// crossing beam only takes over when stronger, so crossings don't flip-flop the block.
				if ((!claimedThisTick && (curLevel != lightLevel || curTint != tint)) || (claimedThisTick && lightLevel > curLevel))
					world.setBlock(cursor, state.setValue(BlockBeamLight.LEVEL, lightLevel)
							.setValue(BlockBeamLight.COLOR, tint), LIGHT_FLAGS);
			} else {
				continue;
			}

			BlockPos pos = cursor.immutable();
			lights.put(pos, TTL);
			claims.put(pos, now);
		}
	}

	/**
	 * Whether a beam re-lit this position within the last {@code TTL} ticks. Queried by
	 * {@link BlockBeamLight}'s ticks to decide between staying alive and removing itself.
	 */
	public static boolean isFresh(Level world, BlockPos pos) {
		Map<BlockPos, Integer> lights = LIGHTS.get(world);
		return lights != null && lights.containsKey(pos);
	}

	@SubscribeEvent
	public void serverTick(TickEvent.LevelTickEvent event) {
		if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
		Map<BlockPos, Integer> lights = LIGHTS.get(event.level);
		if (lights == null || lights.isEmpty()) return;

		// Only the freshness map is maintained here — expired entries are dropped and the block's
		// own scheduled tick sees isFresh() == false and removes it from the world.
		lights.entrySet().removeIf(entry -> entry.getValue() <= 0);
		lights.replaceAll((pos, ttl) -> ttl - 1);

		// Claim stamps from earlier ticks are stale by definition; drop them to bound the map.
		Map<BlockPos, Long> claims = CLAIMS.get(event.level);
		if (claims != null) {
			long now = event.level.getGameTime();
			claims.values().removeIf(stamp -> stamp < now);
		}
	}
}
