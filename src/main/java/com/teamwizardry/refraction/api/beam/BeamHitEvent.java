package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nonnull;

/**
 * Fired whenever a beam hits a block, from {@link Beam#spawn()}.
 * <br>
 * Not {@link Cancelable}. Has a result ({@link HasResult}); the result determines whether the block
 * is prevented from handling the beam ({@link Result#DENY}), normal handling occurs
 * ({@link Result#DEFAULT}), or the beam passes straight through ({@link Result#ALLOW}).
 * <br>
 * Fired on the {@link MinecraftForge#EVENT_BUS}.
 *
 * <p>1.20.1: event classes now live in {@code net.minecraftforge.eventbus.api}; {@code World}->{@link Level},
 * {@code IBlockState}->{@link BlockState}.</p>
 */
@Event.HasResult
public class BeamHitEvent extends Event {
	@Nonnull
	private final Level world;
	@Nonnull
	private final Beam beam;
	@Nonnull
	private final BlockPos pos;
	@Nonnull
	private final BlockState state;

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
}
