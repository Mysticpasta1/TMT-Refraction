package com.teamwizardry.refraction.api.beam;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nonnull;

/**
 * Fired whenever a beam hits an entity, from {@link Beam#spawn()}.
 * <br>
 * {@link Cancelable}: cancelling lets the beam pass through the entity. No result.
 * <br>
 * Fired on the {@link MinecraftForge#EVENT_BUS}.
 *
 * <p>1.20.1: event classes now live in {@code net.minecraftforge.eventbus.api}; {@code World}->{@link Level},
 * {@code net.minecraft.entity.Entity}->{@link Entity}.</p>
 */
@Cancelable
public class BeamHitEntityEvent extends Event {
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
