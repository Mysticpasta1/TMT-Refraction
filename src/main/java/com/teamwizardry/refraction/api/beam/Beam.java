package com.teamwizardry.refraction.api.beam;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.raytrace.RayTrace;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import com.teamwizardry.refraction.integration.IntegrationEvents;

import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;

/**
 * A spawnable light beam.
 *
 * <p>1.20.1 port: {@code World}->{@link Level}, {@code Vec3d}->{@link Vec3}, {@code NBTTagCompound}->
 * {@link CompoundTag}, {@code RayTraceResult}->{@link HitResult}, {@code FMLCommonHandler}->
 * {@link ServerLifecycleHooks}, and dimensions are now a {@link ResourceKey}&lt;{@link Level}&gt;
 * (stored by its {@link ResourceLocation}) rather than an int id. The Forge event bus and
 * {@link BeamHitEvent.Result} is event-local now that NeoForge removed {@code Event.Result}.</p>
 */
public class Beam {

	public Vec3 initLoc;
	public Vec3 slope;
	public Vec3 finalLoc;
	public Level world;

	@Nullable
	public Effect effect;

	/** The raytrace produced from the beam after it spawns. */
	public HitResult trace;

	public double range = ConfigValues.BEAM_RANGE;
	public int bouncedTimes = 0;
	public int allowedBounceTimes = ConfigValues.BEAM_BOUNCE_LIMIT;

	@Nullable
	public Entity entityToSkip;
	@Nullable
	public Entity caster;

	/**
	 * The player this beam is attributed to: the caster, or whoever placed the machine that fired it.
	 * Null for a beam nothing claims, which claim protection then attributes to the chunk it starts in.
	 */
	@Nullable
	public UUID owner;

	public String customName = "";

	public Beam(@Nonnull Level world, @Nonnull Vec3 initLoc, @Nonnull Vec3 slope, @Nonnull Effect effect) {
		this.world = world;
		this.initLoc = initLoc;
		this.slope = slope;
		this.finalLoc = slope.normalize().scale(128).add(initLoc);
		this.effect = effect.setBeam(this);
	}

	public Beam(Level world, double initX, double initY, double initZ, double slopeX, double slopeY, double slopeZ, Effect effect) {
		this(world, new Vec3(initX, initY, initZ), new Vec3(slopeX, slopeY, slopeZ), effect);
	}

	public Beam(CompoundTag compound) {
		deserializeNBT(compound);
	}

	public boolean doBeamsMatch(@Nonnull Beam beam) {
		return beam.getColor().equals(getColor())
				&& beam.slope.x == slope.x
				&& beam.slope.y == slope.y
				&& beam.slope.z == slope.z
				&& beam.initLoc.x == initLoc.x
				&& beam.initLoc.y == initLoc.y
				&& beam.initLoc.z == initLoc.z
				&& beam.allowedBounceTimes == allowedBounceTimes
				&& beam.bouncedTimes == bouncedTimes
				&& beam.range == range;
	}

	public Beam createSimilarBeam() {
		return createSimilarBeam(initLoc, finalLoc);
	}

	public Beam createSimilarBeam(Effect effect) {
		return createSimilarBeam(initLoc, finalLoc, effect);
	}

	public Beam createSimilarBeam(Vec3 slope) {
		return createSimilarBeam(finalLoc, slope);
	}

	public Beam createSimilarBeam(Vec3 init, Vec3 dir) {
		return createSimilarBeam(init, dir, effect);
	}

	public Beam createSimilarBeam(Vec3 init, Vec3 dir, Effect effect) {
		return new Beam(world, init, dir, effect)
				.setAllowedBounceTimes(allowedBounceTimes)
				.setBouncedTimes(bouncedTimes)
				.incrementBouncedTimes()
				.setRange(range)
				.setCaster(caster)
				.setOwner(owner);
	}

	/** Attributes this beam to a player, so claim protection knows whose claims it may enter. */
	public Beam setOwner(@Nullable UUID owner) {
		this.owner = owner;
		return this;
	}

	public Beam setName(@Nonnull String name) {
		this.customName = name;
		return this;
	}

	public Beam setCaster(@Nullable Entity caster) {
		this.caster = caster;
		return this;
	}

	public Beam setEntitySkip(Entity entity) {
		this.entityToSkip = entity;
		return this;
	}

	public Beam setBouncedTimes(int bouncedTimes) {
		this.bouncedTimes = bouncedTimes;
		return this;
	}

	public Beam setAllowedBounceTimes(int allowedBounceTimes) {
		this.allowedBounceTimes = allowedBounceTimes;
		return this;
	}

	public Beam setSlope(@Nonnull Vec3 slope) {
		this.slope = slope;
		this.finalLoc = slope.normalize().scale(128).add(initLoc);
		return this;
	}

	public Beam incrementBouncedTimes() {
		bouncedTimes++;
		return this;
	}

	public Beam setInitLoc(@Nonnull Vec3 initLoc) {
		this.initLoc = initLoc;
		this.finalLoc = slope.normalize().scale(128).add(initLoc);
		return this;
	}

	public Beam setRange(double range) {
		this.range = range;
		return this;
	}

	public Beam setEffect(Effect effect) {
		this.effect = effect;
		this.effect.setBeam(this);
		return this;
	}

	public Color getColor() {
		return this.effect.color;
	}

	public int getAlpha() {
		return this.getColor().getAlpha();
	}

	public boolean isAesthetic() {
		return this.effect instanceof EffectAesthetic;
	}

	/**
	 * Spawns the final complete beam (server side only).
	 */
	public void spawn() {
		if (world.isClientSide) return;
		if (this.getAlpha() <= 1) return;
		if (bouncedTimes > allowedBounceTimes) return;
		if (initLoc.distanceToSqr(finalLoc) < 0.1) return;

		// Claim protection shortens the beam so it dies at the border of a claim it may not enter. The
		// clamp is local: `range` itself must stay intact or a reflected beam would inherit the stub.
		double reach = IntegrationEvents.limitRange(this);
		if (reach <= 0) return;

		trace = new RayTrace(world, slope, initLoc, reach)
				.setEntityFilter(entity -> {
					if (entity == null) return true;
					// Decoupled laser-pointer skip (the entity class lives in a not-yet-ported package).
					if (entity.getClass().getSimpleName().equals("EntityLaserPointer")) return false;
					if (entityToSkip == null) return true;
					return !entity.getUUID().equals(entityToSkip.getUUID());
				})
				.trace();

		this.finalLoc = trace.getLocation();

		// EFFECT HANDLING //
		boolean pass = true;
		boolean traceCompleted = false;
		int tries = 0;

		// ILightSink handling
		while (!traceCompleted && tries < 100) {
			tries++;
			if (trace.getType() == HitResult.Type.BLOCK) {
				BlockPos pos = ((BlockHitResult) trace).getBlockPos();
				BlockState state = world.getBlockState(pos);
				BeamHitEvent event = new BeamHitEvent(world, this, pos, state);
				NeoForge.EVENT_BUS.post(event);
				if (event.getResult() == BeamHitEvent.Result.DEFAULT) {
					traceCompleted = true;
					if (state.getBlock() instanceof ILightSink) {
						traceCompleted = ((ILightSink) state.getBlock()).handleBeam(world, pos, this);
						pass = false;
					}
				} else {
					traceCompleted = event.getResult() == BeamHitEvent.Result.DENY;
					pass = event.getResult() == BeamHitEvent.Result.ALLOW;
				}
			} else if (trace instanceof EntityHitResult entityHit) {
				BeamHitEntityEvent entityEvent = new BeamHitEntityEvent(world, this, entityHit.getEntity());
				NeoForge.EVENT_BUS.post(entityEvent);
				traceCompleted = !entityEvent.isCanceled();
			} else {
				// HitResult.Type.MISS (or any future type): nothing was hit, so the beam stops here.
				traceCompleted = true;
			}
			if (!traceCompleted) traceCompleted = recast();
		}

		// Effect handling
		if (effect != null && !(effect instanceof EffectAesthetic)) {
			if (effect.getType() == Effect.EffectType.BEAM)
				EffectTracker.addEffect(world, this);

			else if (pass) {
				if (effect.getType() == Effect.EffectType.SINGLE) {
					if (trace.getType() != HitResult.Type.MISS) {
						EffectTracker.addEffect(world, trace.getLocation(), effect);

					} else if (trace.getType() == HitResult.Type.BLOCK) {
						BlockPos pos = ((BlockHitResult) trace).getBlockPos();
						EffectTracker.addEffect(world, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), effect);
					}
				}
			}
		}
		// EFFECT HANDLING

		// ENTITY REFLECTING
		if (trace.getType() == HitResult.Type.ENTITY && ((EntityHitResult) trace).getEntity() instanceof LivingEntity entity) {
			if (Utils.entityWearsFullReflective(entity)) {
				createSimilarBeam(entity.getViewVector(0)).setEntitySkip(entity).spawn();
			} else if (((entity instanceof Player && ConfigValues.ALL_BEAM_HARM_PLAYERS) || ConfigValues.ALL_BEAM_HARM_NON_PLAYERS)
					&& getAlpha() >= 32 && !isAesthetic()) {
				entity.igniteForSeconds(1);
				// maxHurtResistantTime -> invulnerableTime (the hurt-immunity counter) in 1.20.1.
				entity.invulnerableTime = Math.max(5, (10 - (getAlpha() / 255) * 10));
			}
		}
		// ENTITY REFLECTING

		// Light up the beam's path (strength-scaled white light; vanilla can't do coloured light).
		BeamLightTracker.addBeam(world, this);

		// Particle packet sender
		Utils.HANDLER.fireLaserPacket(this);

		// PARTICLES
		// TODO: the secondary trailing-beam particle (was PacketBeamParticle sent via
		//  NetworkRegistry.TargetPoint) is deferred to the networking/client milestone; route it
		//  through PacketHandler.CHANNEL.send(PacketDistributor.NEAR.with(...)) once ported.
	}

	private boolean recast() {
		double tempRange = range - initLoc.distanceTo(finalLoc);

		RayTrace rayTrace = new RayTrace(world, slope, finalLoc.add(slope.scale(0.05)), tempRange);
		if (tempRange <= 0) return true;
		trace = rayTrace.trace();
		this.finalLoc = trace.getLocation();
		return false;
	}

	@Override
	public boolean equals(Object other) {
		return super.equals(other);
	}

	@Override
	public int hashCode() {
		return super.hashCode();
	}

	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();
		compound.putDouble("init_loc_x", initLoc.x);
		compound.putDouble("init_loc_y", initLoc.y);
		compound.putDouble("init_loc_z", initLoc.z);
		compound.putDouble("slope_x", slope.x);
		compound.putDouble("slope_y", slope.y);
		compound.putDouble("slope_z", slope.z);
		compound.putInt("color", getColor().getRGB());
		compound.putString("dim", world.dimension().location().toString());
		compound.putInt("bounce_times", bouncedTimes);
		compound.putInt("allowed_bounce_times", allowedBounceTimes);
		compound.putDouble("range", range);
		compound.putString("name", customName);
		if (entityToSkip != null) compound.putUUID("uuid_to_skip", entityToSkip.getUUID());
		if (owner != null) compound.putUUID("owner", owner);
		return compound;
	}

	public void deserializeNBT(CompoundTag nbt) {
		if (nbt.contains("dim")) {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(nbt.getString("dim")));
			world = server == null ? null : server.getLevel(key);
		} else throw new NullPointerException("'dim' key not found or missing in deserialized beam object.");
		if (nbt.contains("init_loc_x") && nbt.contains("init_loc_y") && nbt.contains("init_loc_z")) {
			initLoc = new Vec3(nbt.getDouble("init_loc_x"), nbt.getDouble("init_loc_y"), nbt.getDouble("init_loc_z"));
		} else throw new NullPointerException("'init_loc' key not found or missing in deserialized beam object.");
		if (nbt.contains("slope_x") && nbt.contains("slope_y") && nbt.contains("slope_z")) {
			slope = new Vec3(nbt.getDouble("slope_x"), nbt.getDouble("slope_y"), nbt.getDouble("slope_z"));
			finalLoc = slope.normalize().scale(128).add(initLoc);
		} else throw new NullPointerException("'slope' key not found or missing in deserialized beam object.");

		if (nbt.contains("color")) {
			effect = EffectTracker.getEffect(new Color(nbt.getInt("color"), true)).setBeam(this);
		} else
			throw new NullPointerException("'color' key not found or missing in deserialized beam object.");

		if (nbt.contains("name")) customName = nbt.getString("name");
		if (nbt.contains("range")) range = nbt.getDouble("range");
		if (nbt.contains("bounce_times")) bouncedTimes = nbt.getInt("bounce_times");
		if (nbt.contains("allowed_bounce_times")) allowedBounceTimes = nbt.getInt("allowed_bounce_times");
		owner = nbt.hasUUID("owner") ? nbt.getUUID("owner") : null;
	}
}
