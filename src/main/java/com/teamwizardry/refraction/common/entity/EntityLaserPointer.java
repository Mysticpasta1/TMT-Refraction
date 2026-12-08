package com.teamwizardry.refraction.common.entity;

import com.teamwizardry.refraction.common.item.ItemLaserPen;
import com.teamwizardry.refraction.init.ModEntities;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

import javax.annotation.Nonnull;
import java.lang.ref.WeakReference;
import java.util.UUID;

/**
 * Created by TheCodeWarrior
 *
 * <p>1.20.1 port: LibrarianLib {@code LivingBaseEntityMod}->plain {@link Entity};
 * {@code DataParameter}->{@link EntityDataAccessor}; {@code rayTraceBlocks}->{@link Level#clip};
 * NeoForge {@link IEntityWithComplexSpawn} carries the spawn data; this is a transient positional
 * marker for the laser-pen beam render.</p>
 */
public class EntityLaserPointer extends Entity implements IEntityWithComplexSpawn {

	public static final EntityDataAccessor<Byte> AXIS_HIT = SynchedEntityData.defineId(EntityLaserPointer.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Boolean> HAND_HIT = SynchedEntityData.defineId(EntityLaserPointer.class, EntityDataSerializers.BOOLEAN);

	private WeakReference<Player> player;

	public EntityLaserPointer(EntityType<EntityLaserPointer> type, Level worldIn) {
		super(type, worldIn);
	}

	public EntityLaserPointer(Level worldIn, Player player, boolean hit) {
		this(ModEntities.LASER_POINTER.get(), worldIn);
		this.player = new WeakReference<>(player);
		getEntityData().set(HAND_HIT, hit);
	}

	public EntityLaserPointer(Level worldIn) {
		this(ModEntities.LASER_POINTER.get(), worldIn);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return true;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public void tick() {
		updateRayPos();
	}

	public void updateRayPos() {
		Player p = player == null ? null : player.get();
		if (p == null) {
			discard();
		} else if (p.getUseItem().isEmpty() || p.getUseItem().getItem() != ModItems.LASER_PEN.get()) {
			discard();
		} else {
			HitResult res = rayTrace(p, ItemLaserPen.RANGE);
			Vec3 pos;
			if (res.getType() == HitResult.Type.BLOCK) {
				pos = res.getLocation();
				getEntityData().set(AXIS_HIT, (byte) ((BlockHitResult) res).getDirection().getAxis().ordinal());
			} else {
				pos = p.getViewVector(1).scale(ItemLaserPen.RANGE).add(p.getEyePosition(1));
				getEntityData().set(AXIS_HIT, (byte) 255);
			}
			setPos(pos.x, pos.y, pos.z);
		}
	}

	public HitResult rayTrace(Player player, double blockReachDistance) {
		Vec3 cross = player.getViewVector(1).cross(new Vec3(0, player.getEyeHeight(), 0)).normalize().scale(player.getBbWidth() / 2);
		if (!getEntityData().get(HAND_HIT)) cross = cross.scale(-1);
		Vec3 start = new Vec3(player.getX() + cross.x, player.getY() + player.getEyeHeight() + cross.y, player.getZ() + cross.z);
		Vec3 dir = player.getViewVector(1);
		Vec3 end = start.add(dir.x * blockReachDistance, dir.y * blockReachDistance, dir.z * blockReachDistance);
		return level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		builder.define(AXIS_HIT, (byte) 0);
		builder.define(HAND_HIT, false);
	}

	@Override
	protected void readAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
	}

	@Override
	public void writeSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
		Player p = player == null ? null : player.get();
		buffer.writeBoolean(p == null);
		if (p != null) buffer.writeUUID(p.getUUID());
	}

	@Override
	public void readSpawnData(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
		if (!buffer.readBoolean()) {
			UUID uuid = buffer.readUUID();
			player = new WeakReference<>(level().getPlayerByUUID(uuid));
		}
	}


	@Override
	public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
		return false;
	}
}
