package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}; {@code Matrix4} is the ported shim;
 * {@code notifyBlockUpdate}->{@code sendBlockUpdated}; {@code facing.getDirectionVec()}->{@code getNormal()};
 * {@code BlockDiscoBall.FACING} is mapped to the vanilla {@link BlockStateProperties#FACING}.</p>
 *
 * <p>While powered, every beam shining into the ball throws off short beams from random points on its
 * surface, which then swirl with the ball's spin until they expire. Each of those beams is spawned from
 * the beam that caused it, so it carries <em>that</em> beam's colour and effect: shine red and blue in and
 * red and blue come out, never the blend {@link MultipleBeamTile} averages into {@link #outputBeam}
 * (which only tints the ball's own glow in the renderer).</p>
 */
public class TileDiscoBall extends MultipleBeamTile {

	/**
	 * How far the ball turns each tick. {@code RenderDiscoBall} spins the model by this too, so the beams
	 * stay stuck to the ball's surface instead of drifting across it.
	 */
	public static final float SPIN_DEGREES_PER_TICK = 2;

	/** Beams alive at once, across all incoming colours. */
	private static final int MAX_BEAMS = 24;
	/**
	 * Beams alive at once per incoming colour. Without a per-colour share, whichever colour happened to be
	 * handled first each tick would take every slot freed by an expiring beam and the other colour would
	 * never get one — a blue and a green beam together have to give blue and green beams back.
	 */
	private static final int MAX_BEAMS_PER_COLOR = 8;
	/** How long a thrown beam lives, in ticks, before it is retired and replaced by a fresh one. */
	private static final int BEAM_LIFETIME = 20;
	/** Beams leave the ball's surface, not the middle of the block. */
	private static final double BALL_RADIUS = 0.3;
	/**
	 * Short on purpose — these are sparks thrown off the ball, not a redirected beam. The 128-block
	 * default would also have twenty of them re-tracing across the world every tick.
	 */
	private static final double BEAM_RANGE = 12;

	/** Live thrown beams, mapped to how many ticks each has been alive. */
	@Nonnull
	private final HashMap<Beam, Integer> beamlifes = new HashMap<>();

	@Nullable
	private Matrix4 spin;

	public TileDiscoBall(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DISCO_BALL.get(), pos, state);
	}

	@Override
	public void handleBeam(Beam beam) {
		// Our own beams can bounce back into us; taking them as input would feed them back into the fan.
		if (beam.customName.equals("disco_ball_beam")) return;
		super.handleBeam(beam);

		if (!isPowered() || beam.effect == null) return;
		if (beamlifes.size() >= MAX_BEAMS || liveBeamsOfColor(beam) >= MAX_BEAMS_PER_COLOR) return;

		// A random point on the ball's surface, firing straight out of it: random spots, cone-shaped spread.
		Vec3 slope = randomEmitter();
		Vec3 origin = center().add(slope.scale(BALL_RADIUS));

		int potency = (int) (beam.getColor().getAlpha() / ThreadLocalRandom.current().nextDouble(2, 4));
		beamlifes.put(beam.createSimilarBeam(origin, slope)
				.setEffect(beam.effect.copy().setPotency(potency))
				.setRange(BEAM_RANGE)
				// A thrown beam starts its own bounce budget, and bounces like any other beam. It inherits
				// the incoming beam's count otherwise, so light that arrived through relays (optic fiber,
				// an AXYZ far mouth) would arrive already over budget and the ball would throw nothing.
				.setBouncedTimes(0)
				.setAllowedBounceTimes(ConfigValues.BEAM_BOUNCE_LIMIT)
				.setName("disco_ball_beam"), 0);
	}

	private int liveBeamsOfColor(Beam beam) {
		int rgb = beam.getColor().getRGB() & 0xFFFFFF;
		int count = 0;
		for (Beam live : beamlifes.keySet())
			if ((live.getColor().getRGB() & 0xFFFFFF) == rgb) count++;
		return count;
	}

	@Nonnull
	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(getBlockPos()).inflate(256);
	}

	@Override
	public void serverTick() {
		super.serverTick();
		if (!isPowered()) {
			beamlifes.clear();
			return;
		}

		if (spin == null) {
			// The ball turns about its vertical axis, the same one RenderDiscoBall spins the model about.
			spin = new Matrix4();
			spin.rotate(Math.toRadians(SPIN_DEGREES_PER_TICK), new Vec3(0, 1, 0));
		}

		Vec3 center = center();
		for (Beam beam : new ArrayList<>(beamlifes.keySet())) {
			int life = beamlifes.get(beam);
			if (life >= BEAM_LIFETIME) {
				beamlifes.remove(beam);
				continue;
			}
			beamlifes.put(beam, life + 1);

			// Turn the emission point with the ball and re-fire straight out of it. Turning only the slope
			// (as the 1.12 code did) leaves the beam pinned to one spot while its direction swings around
			// it, which is what makes the fan look like it is flailing rather than spinning.
			Vec3 slope = spin.apply(beam.slope).normalize();
			beam.setSlope(slope);
			beam.setInitLoc(center.add(slope.scale(BALL_RADIUS)));
			beam.spawn();
		}
	}

	private Vec3 center() {
		return Vec3.atLowerCornerOf(worldPosition).add(0.5, 0.5, 0.5);
	}

	/**
	 * A unit vector out of a random point on the ball. Points facing back into whatever the ball hangs
	 * from are rerolled: a beam fired into the mount would just die on the block behind it.
	 */
	private Vec3 randomEmitter() {
		Vec3 axis = mountAxis();
		ThreadLocalRandom random = ThreadLocalRandom.current();
		while (true) {
			double y = random.nextDouble(-1, 1);
			double theta = random.nextDouble(0, Math.PI * 2);
			double ring = Math.sqrt(1 - y * y);
			Vec3 point = new Vec3(ring * Math.cos(theta), y, ring * Math.sin(theta));
			if (point.dot(axis) >= -0.25) return point;
		}
	}

	/** The direction the ball fires away along — out of the face it hangs from. */
	private Vec3 mountAxis() {
		return Vec3.atLowerCornerOf(getBlockState().getValue(BlockStateProperties.FACING).getOpposite().getNormal());
	}

	private boolean isPowered() {
		return level.getBestNeighborSignal(worldPosition) > 0 || level.hasNeighborSignal(worldPosition);
	}
}
