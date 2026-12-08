package com.teamwizardry.refraction.common.entity;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.init.ModEntities;
import com.teamwizardry.refraction.init.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code EntityThrowable}->{@link ThrowableProjectile}; {@code onUpdate}->{@link #tick};
 * {@code onImpact}->{@link #onHit}; {@code thrower}->the owner set by the super ctor;
 * {@code setDead}->{@link #discard}; {@code MathHelper}->{@link Mth}; {@code DataParameter}->
 * {@link EntityDataAccessor}.</p>
 */
public class EntityGrenade extends ThrowableProjectile {

	public static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(EntityGrenade.class, EntityDataSerializers.INT);

	/** Rays in the burst, and how far each reaches — the burst is local (the code's original {@code radius}
	 *  was 5, but {@link Beam} normalises the slope and shot the full 128-block range, so every ray used to
	 *  lay a 128-long light trail). A short range keeps the light hugging the blast. */
	private static final int BURST_BEAM_COUNT = 30;
	private static final double BURST_BEAM_RANGE = 8.0;

	public int life = 100, explosionTimer = 50;
	private LivingEntity caster;

	/**
	 * The burst, fixed once at detonation. Re-rolling direction and colour every tick (as this used to)
	 * meant every ray's light trail landed on fresh blocks each tick, so the light tracker re-set — and
	 * Lighting re-flooded — every block, every tick, for the whole 50-tick burst, then left the
	 * scattered trails to linger. Frozen rays fired from a frozen origin lay the same short trails every
	 * tick, so the tracker's steady state skips them entirely after the first tick and they fade together.
	 */
	private java.util.List<BurstBeam> burst;
	private Vec3 burstOrigin;

	private record BurstBeam(Vec3 slope, int alpha) {
	}

	public EntityGrenade(EntityType<EntityGrenade> type, Level worldIn) {
		super(type, worldIn);
	}

	public EntityGrenade(Level worldIn) {
		this(ModEntities.GRENADE.get(), worldIn);
		applyColor(Color.WHITE);
	}

	public EntityGrenade(Level worldIn, Color color, LivingEntity caster) {
		super(ModEntities.GRENADE.get(), worldIn);
		this.caster = caster;
		setOwner(caster);
		applyColor(color);
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		builder.define(DATA_COLOR, 0);
	}

	private void applyColor(Color color) {
		this.getEntityData().set(DATA_COLOR, color.getRGB());
	}

	@Override
	public void tick() {
		super.tick();

		boolean spawnBeams = false;
		if (life > 0) life--;
		else {
			if (explosionTimer > 0) {
				explosionTimer--;
				spawnBeams = true;
			} else discard();
		}

		if (spawnBeams) {
			Color color = new Color(getEntityData().get(DATA_COLOR), true);
			if (burst == null) beginBurst(color);

			for (BurstBeam ray : burst) {
				Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), ray.alpha());
				new Beam(level(), burstOrigin, ray.slope(), EffectTracker.getEffect(c))
						.setRange(BURST_BEAM_RANGE)
						.setEntitySkip(this)
						.setCaster(caster)
						.spawn();
			}
			for (int i = 0; i < 4; i++) playSound(ModSounds.CRACKLE.get(), 1f, ThreadLocalRandom.current().nextFloat());
		}
	}

	/** Freezes the grenade and rolls the burst geometry once, so every subsequent tick fires the same rays. */
	private void beginBurst(Color color) {
		setDeltaMovement(Vec3.ZERO);
		setNoGravity(true);
		burstOrigin = position();

		ThreadLocalRandom rand = ThreadLocalRandom.current();
		burst = new java.util.ArrayList<>(BURST_BEAM_COUNT);
		for (int i = 0; i < BURST_BEAM_COUNT; i++) {
			double theta = 2.0d * Math.PI * rand.nextFloat();
			double r = 5.0d * rand.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			Vec3 slope = new Vec3(x, rand.nextInt(-5, 5), z);
			// Guard the degenerate all-zero slope (r≈0 and y==0), which would normalise to NaN in Beam.
			if (slope.lengthSqr() < 1.0e-6) slope = new Vec3(0, 1, 0);
			int alpha = (int) (color.getAlpha() / rand.nextDouble(1, 3));
			burst.add(new BurstBeam(slope, alpha));
		}
	}

	@Override
	protected void onHit(@Nonnull HitResult result) {
		setDeltaMovement(Vec3.ZERO);
	}

	@Override
	protected void readAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		applyColor(new Color(input.getIntOr("color", 0)));
	}

	@Override
	protected void addAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("color", getEntityData().get(DATA_COLOR));
	}
}
