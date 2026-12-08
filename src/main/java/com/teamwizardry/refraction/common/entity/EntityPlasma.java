package com.teamwizardry.refraction.common.entity;

import com.teamwizardry.refraction.init.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code DataParameter}->{@link EntityDataAccessor}/{@link SynchedEntityData};
 * {@code onUpdate}->{@link #tick}; {@code motionX/Y/Z}+{@code move}->{@link #setDeltaMovement}/
 * {@link #move}; {@code applyEntityCollision}->{@link #push}; {@code world.removeEntity}->
 * {@link #discard}; NBT read/write renamed.</p>
 */
public class EntityPlasma extends Entity {

	public static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(EntityPlasma.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Boolean> DATA_COLLIDED = SynchedEntityData.defineId(EntityPlasma.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Float> DATA_X = SynchedEntityData.defineId(EntityPlasma.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Float> DATA_Y = SynchedEntityData.defineId(EntityPlasma.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Float> DATA_Z = SynchedEntityData.defineId(EntityPlasma.class, EntityDataSerializers.FLOAT);
	private int casterID = -1;

	public EntityPlasma(EntityType<EntityPlasma> type, Level worldIn) {
		super(type, worldIn);
	}

	public EntityPlasma(Level worldIn) {
		this(ModEntities.PLASMA.get(), worldIn);
		applyColor(Color.WHITE);
		applyCollision(false);
		applyLook(Vec3.ZERO);
	}

	public EntityPlasma(Level worldIn, Vec3 look, Color color, int casterID) {
		this(ModEntities.PLASMA.get(), worldIn);
		this.casterID = casterID;
		applyColor(color);
		applyCollision(false);
		applyLook(look);

		Entity player = worldIn.getEntity(casterID);
		if (player != null) {
			setXRot(player.getXRot());
			setYRot(player.getYRot());
		}
	}

	private void applyColor(Color color) {
		this.getEntityData().set(DATA_COLOR, color.getRGB());
	}

	private void applyCollision(boolean collided) {
		getEntityData().set(DATA_COLLIDED, collided);
	}

	private void applyLook(Vec3 look) {
		getEntityData().set(DATA_X, (float) look.x);
		getEntityData().set(DATA_Y, (float) look.y);
		getEntityData().set(DATA_Z, (float) look.z);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		// The 0.1-wide hitbox would otherwise cull the render past ~6 blocks; the bolt flies far, so
		// force it to always render (matching EntityLaserPointer).
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && tickCount > 100) discard();

		setDeltaMovement(getEntityData().get(DATA_X) * 1.5, getEntityData().get(DATA_Y) * 1.5, getEntityData().get(DATA_Z) * 1.5);
		move(MoverType.SELF, getDeltaMovement());

		boolean collided = horizontalCollision || verticalCollision;
		if (getEntityData().get(DATA_COLLIDED) != collided) applyCollision(collided);
	}

	@Override
	public void push(@Nonnull Entity entityIn) {
		if (entityIn.getId() == casterID) return;

		super.push(entityIn);

		if (entityIn instanceof LivingEntity living) {
			Color color = new Color(getEntityData().get(DATA_COLOR), true);
			entityIn.igniteForSeconds(color.getAlpha() / 50f);
		}
		discard();
	}

	@Override
	public boolean isPushable() {
		return true;
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		builder.define(DATA_COLOR, 0);
		builder.define(DATA_COLLIDED, false);
		builder.define(DATA_X, 0f);
		builder.define(DATA_Y, 0f);
		builder.define(DATA_Z, 0f);
	}

	@Override
	protected void readAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		applyColor(new Color(input.getIntOr("color", 0)));
		applyCollision(input.getBooleanOr("collided", false));
		applyLook(new Vec3(input.getDoubleOr("look_x", 0.0D), input.getDoubleOr("look_y", 0.0D), input.getDoubleOr("look_z", 0.0D)));
	}

	@Override
	protected void addAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		output.putInt("color", getEntityData().get(DATA_COLOR));
		output.putBoolean("collided", getEntityData().get(DATA_COLLIDED));
		output.putDouble("look_x", getEntityData().get(DATA_X));
		output.putDouble("look_y", getEntityData().get(DATA_Y));
		output.putDouble("look_z", getEntityData().get(DATA_Z));
	}


	@Override
	public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
		return false;
	}
}
