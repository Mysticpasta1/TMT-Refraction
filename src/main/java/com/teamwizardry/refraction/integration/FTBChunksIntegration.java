package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.beam.Beam;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.ClaimedChunkManager;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Beams stop at the border of a claim they may not enter.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("ftbchunks")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>A beam may travel through wilderness and through chunks claimed by its owner's team. Anything else
 * — another player's claim, another team's claim — stops it dead at the chunk boundary rather than
 * cancelling it, so a laser aimed at a neighbour's base simply ends at their fence line.</p>
 *
 * <p>The owner is the player the beam is attributed to ({@link Beam#owner}), which for a block-fired
 * beam is whoever placed the machine. A beam nobody claims falls back to the team owning the chunk it
 * starts in, so unowned emitters (a disco ball, a machine placed before this existed) still work
 * normally inside their own claim.</p>
 */
public final class FTBChunksIntegration {

	/** Chunk crossings to walk before giving up. A 128-block beam crosses at most ~16 chunks. */
	private static final int MAX_CROSSINGS = 64;

	/** Pulls the endpoint back off the boundary, so the beam dies in the last chunk it was allowed in. */
	private static final double BOUNDARY_EPSILON = 1.0e-4;

	/** Slack for deciding that the ray crosses both axes at once, i.e. exactly through a chunk corner. */
	private static final double TIE_EPSILON = 1.0e-9;

	private FTBChunksIntegration() {
	}

	static IntegrationEvents.BeamRangeLimiter rangeLimiter() {
		return FTBChunksIntegration::limitRange;
	}

	/**
	 * How far along {@code beam.slope} the beam is allowed to reach, in the same units as
	 * {@link Beam#range} — that is, the parameter {@code t} in {@code initLoc + slope * t}. Working in
	 * {@code t} rather than in blocks keeps this correct whether or not the slope is normalised, which
	 * is exactly how {@code RayTrace} computes its own endpoint.
	 */
	private static double limitRange(Beam beam) {
		if (!FTBChunksAPI.api().isManagerLoaded()) return beam.range;

		Level level = beam.world;
		ClaimedChunkManager manager = FTBChunksAPI.api().getManager();

		UUID ownerTeam = ownerTeam(level, manager, beam);

		Vec3 origin = beam.initLoc;
		Vec3 slope = beam.slope;

		// A beam with no horizontal component never leaves the chunk it starts in.
		if (slope.x == 0 && slope.z == 0) return beam.range;

		int chunkX = Mth.floor(origin.x) >> 4;
		int chunkZ = Mth.floor(origin.z) >> 4;

		int stepX = slope.x > 0 ? 1 : -1;
		int stepZ = slope.z > 0 ? 1 : -1;

		// Parameter at which the ray crosses the next chunk boundary on each axis, and the parameter
		// span between successive crossings on that axis.
		double tMaxX = slope.x == 0 ? Double.POSITIVE_INFINITY : (((slope.x > 0 ? chunkX + 1 : chunkX) << 4) - origin.x) / slope.x;
		double tMaxZ = slope.z == 0 ? Double.POSITIVE_INFINITY : (((slope.z > 0 ? chunkZ + 1 : chunkZ) << 4) - origin.z) / slope.z;
		double tDeltaX = slope.x == 0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(slope.x);
		double tDeltaZ = slope.z == 0 ? Double.POSITIVE_INFINITY : 16.0 / Math.abs(slope.z);

		// The chunk the beam starts in is never tested: a laser standing inside a claim it does not own
		// (placed by an admin, or claimed around after the fact) should still fire, just not outwards.
		for (int i = 0; i < MAX_CROSSINGS; i++) {
			double entry = Math.min(tMaxX, tMaxZ);
			if (entry >= beam.range) return beam.range;

			// A ray through an exact chunk corner crosses both axes at the same parameter. Stepping one
			// axis at a time would walk it through a diagonal neighbour it never actually occupies, and a
			// claim there would cut the beam at the corner for no reason. Step both instead.
			boolean crossX = tMaxX <= tMaxZ + TIE_EPSILON;
			boolean crossZ = tMaxZ <= tMaxX + TIE_EPSILON;
			if (crossX) {
				chunkX += stepX;
				tMaxX += tDeltaX;
			}
			if (crossZ) {
				chunkZ += stepZ;
				tMaxZ += tDeltaZ;
			}

			if (!mayEnter(manager, level, chunkX, chunkZ, ownerTeam)) return Math.max(0, entry - BOUNDARY_EPSILON);
		}
		return beam.range;
	}

	/** Wilderness is open to everyone; a claim only to the team that owns it. */
	private static boolean mayEnter(ClaimedChunkManager manager, Level level, int chunkX, int chunkZ, @Nullable UUID ownerTeam) {
		ClaimedChunk chunk = manager.getChunk(new ChunkDimPos(level.dimension(), chunkX, chunkZ));
		if (chunk == null) return true;
		return ownerTeam != null && ownerTeam.equals(chunk.getTeamData().getTeam().getId());
	}

	/**
	 * The team whose claims this beam may enter: the owning player's team, or — for a beam nobody claims
	 * — the team owning the chunk the beam starts in. Null means the beam may only cross wilderness.
	 */
	@Nullable
	private static UUID ownerTeam(Level level, ClaimedChunkManager manager, Beam beam) {
		if (beam.owner != null) {
			return FTBTeamsAPI.api().isManagerLoaded()
					? FTBTeamsAPI.api().getManager().getTeamForPlayerID(beam.owner).map(team -> team.getId()).orElse(null)
					: null;
		}

		BlockPos origin = BlockPos.containing(beam.initLoc);
		ClaimedChunk chunk = manager.getChunk(new ChunkDimPos(level, origin));
		return chunk == null ? null : chunk.getTeamData().getTeam().getId();
	}
}
