package com.teamwizardry.refraction.api.beam;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

import javax.annotation.Nonnull;

/**
 * Fired whenever a beam hits an entity, from {@link Beam#spawn()}.
 * <br>
 * Cancelling lets the beam pass through the entity. No result.
 * <br>
 * Fired on the {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS}.
 *
 * <p>NeoForge 1.21: cancelling is expressed with {@link ICancellableEvent}; {@code World}->{@link Level},
 * {@code net.minecraft.entity.Entity}->{@link Entity}.</p>
 */
public class BeamHitEntityEvent extends Event implements ICancellableEvent {
	@Nonnull
	private final Level world;
	@Nonnull
	private final Beam beam;
	@Nonnull
	private final Entity entityHit;

	public BeamHitEntityEvent(@Nonnull Level world, @Nonnull Beam beam, @Nonnull Entity entityHit) {
		this.world = world;
		this.beam = beam;
		this.entityHit = entityHit;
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
	public Entity getEntityHit() {
		return entityHit;
	}
}
