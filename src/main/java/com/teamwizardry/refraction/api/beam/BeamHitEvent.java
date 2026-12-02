package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;

import javax.annotation.Nonnull;

/**
 * Fired whenever a beam hits a block, from {@link Beam#spawn()}.
 * <br>
 * Has a result; the result determines whether the block is prevented from handling the beam
 * ({@link Result#DENY}), normal handling occurs ({@link Result#DEFAULT}), or the beam passes straight
 * through ({@link Result#ALLOW}).
 * <br>
 * Fired on the {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS}.
 *
 * <p>NeoForge 1.21 removed {@code Event.Result}/{@code Event.HasResult}, so the result is a small
 * event-local enum.</p>
 */
public class BeamHitEvent extends Event {
	public enum Result {
		DEFAULT,
		DENY,
		ALLOW
	}

	@Nonnull
	private final Level world;
	@Nonnull
	private final Beam beam;
	@Nonnull
	private final BlockPos pos;
	@Nonnull
	private final BlockState state;

	@Nonnull
	private Result result = Result.DEFAULT;

	public BeamHitEvent(@Nonnull Level world, @Nonnull Beam beam, @Nonnull BlockPos pos, @Nonnull BlockState state) {
		this.world = world;
		this.beam = beam;
		this.pos = pos;
		this.state = state;
	}

	@Nonnull
	public Level getWorld() {
		return world;
	}

	@Nonnull
	public Beam getBeam() {
		return beam;
	}

	@Nonnull
	public BlockPos getPos() {
		return pos;
	}

	@Nonnull
	public BlockState getState() {
		return state;
	}

	@Nonnull
	public Result getResult() {
		return result;
	}

	public void setResult(@Nonnull Result result) {
		this.result = result;
	}
}
