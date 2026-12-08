package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Mirror block-entity. <b>Reference port</b> demonstrating the 1.20.1 {@link BlockEntity} idioms
 * that every other Refraction tile follows:
 *
 * <ul>
 *   <li>Constructor is {@code (BlockPos, BlockState)} and passes the registered
 *       {@link net.minecraft.world.level.block.entity.BlockEntityType} to {@code super}.</li>
 *   <li>LibrarianLib {@code @Save} auto-NBT is replaced by explicit
 *       {@link #saveAdditional(CompoundTag)} / {@link #load(CompoundTag)}.</li>
 *   <li>{@code ITickable#update()} is replaced by a static {@link #tick} method that the block
 *       hands back through {@code EntityBlock#getTicker}.</li>
 *   <li>{@code markDirty()} -> {@link #setChanged()}, {@code world.getTotalWorldTime()} ->
 *       {@link Level#getGameTime()}, {@code Vec3d} -> {@link Vec3}, {@code MathHelper} ->
 *       {@link Mth}.</li>
 * </ul>
 */
public class TileMirror extends BlockEntity {

	public float rotXUnpowered, rotYUnpowered, rotXPowered = Float.NaN, rotYPowered = Float.NaN;
	public float rotDestX, rotPrevX, rotDestY, rotPrevY;
	public boolean transitionX = false, transitionY = false, powered = false;
	public long worldTime = 0;

	public TileMirror(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MIRROR.get(), pos, state);
	}


	public float getRotX() {
		return powered ? rotXPowered : rotXUnpowered;
	}

	public void setRotX(float rotX) {
		if (transitionX) return;
		if (rotX == rotDestX) return;
		rotPrevX = rotDestX;
		rotDestX = rotX;
		transitionX = true;
		worldTime = level.getGameTime();
		setChanged();
		sync();
	}

	public float getRotY() {
		return powered ? rotYPowered : rotYUnpowered;
	}

	public void setRotY(float rotY) {
		if (transitionY) return;
		if (rotY == rotDestY) return;
		rotPrevY = rotDestY;
		rotDestY = rotY;
		transitionY = true;
		worldTime = level.getGameTime();
		setChanged();
		sync();
	}

	/**
	 * Pushes this tile's state (rotation targets + transition params) to tracking clients. The client
	 * then runs the same eased {@link #tick} locally, so only the transition endpoints need syncing.
	 */
	private void sync() {
		if (level != null && !level.isClientSide())
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	@Override
	public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	public void handle(Beam beam) {
		float x, y;
		if (powered) {
			x = rotXPowered;
			y = rotYPowered;
		} else {
			x = rotXUnpowered;
			y = rotYUnpowered;
		}

		Matrix4 matrix = new Matrix4();
		matrix.rotate(Math.toRadians(y), new Vec3(0, 1, 0));
		matrix.rotate(Math.toRadians(x), new Vec3(1, 0, 0));

		Vec3 normal = matrix.apply(new Vec3(0, 1, 0));

		Vec3 incomingDir = beam.finalLoc.subtract(beam.initLoc).normalize();

		if (incomingDir.dot(normal) > 0)
			return; // hit the back of the mirror, shouldn't reflect

		Vec3 outgoingDir = incomingDir.subtract(normal.scale(incomingDir.dot(normal) * 2));

		beam.createSimilarBeam(outgoingDir).setEffect(beam.effect.copy().setPotency((int) (beam.getAlpha() / 1.05))).spawn();
	}

	/**
	 * Ticker entry point. Registered by the block through {@code EntityBlock#getTicker}; runs the
	 * eased rotation transition that the 1.12 {@code TileModTickable#tick()} used to run.
	 */
	public static void tick(Level level, BlockPos pos, BlockState state, TileMirror mirror) {
		boolean wasTransitioning = mirror.transitionX || mirror.transitionY;
		double transitionTimeMaxX = Math.max(3, Math.min(Math.abs((mirror.rotPrevX - mirror.rotDestX) / 2.0), 10)),
				transitionTimeMaxY = Math.max(3, Math.min(Math.abs((mirror.rotPrevY - mirror.rotDestY) / 2.0), 10));
		double worldTimeTransition = (level.getGameTime() - mirror.worldTime);

		float rotX, rotY;
		if (mirror.transitionX) {
			if (worldTimeTransition < transitionTimeMaxX) {
				if (Math.round(mirror.rotDestX) > Math.round(mirror.rotPrevX))
					rotX = -((mirror.rotDestX - mirror.rotPrevX) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxX)) + (mirror.rotDestX + mirror.rotPrevX) / 2;
				else
					rotX = ((mirror.rotPrevX - mirror.rotDestX) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxX)) + (mirror.rotDestX + mirror.rotPrevX) / 2;
				if (mirror.powered) mirror.rotXPowered = rotX;
				else mirror.rotXUnpowered = rotX;
			} else {
				rotX = mirror.rotDestX;
				if (mirror.powered) mirror.rotXPowered = rotX;
				else mirror.rotXUnpowered = rotX;
				mirror.transitionX = false;
			}
			mirror.setChanged();
		}
		if (mirror.transitionY) {
			if (worldTimeTransition < transitionTimeMaxY) {
				if (Math.round(mirror.rotDestY) > Math.round(mirror.rotPrevY))
					rotY = -((mirror.rotDestY - mirror.rotPrevY) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxY)) + (mirror.rotDestY + mirror.rotPrevY) / 2;
				else
					rotY = ((mirror.rotPrevY - mirror.rotDestY) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxY)) + (mirror.rotDestY + mirror.rotPrevY) / 2;
				if (mirror.powered) mirror.rotYPowered = rotY;
				else mirror.rotYUnpowered = rotY;
			} else {
				rotY = mirror.rotDestY;
				if (mirror.powered) mirror.rotYPowered = rotY;
				else mirror.rotYUnpowered = rotY;
				mirror.transitionY = false;
			}
			mirror.setChanged();
		}

		// Stream the eased rotation to clients each tick of the transition so the rendered head tracks
		// the real angle (the client does not otherwise know the server-side rotation state).
		if (wasTransitioning) mirror.sync();
	}

	public boolean isPowered() {
		return powered;
	}

	public void setPowered(boolean powered) {
		if (!transitionX && !transitionY) {
			this.powered = powered;
			if (powered) {
				if (!Float.isNaN(rotXPowered) && rotDestX != rotXPowered) setRotX(rotXPowered);
				if (!Float.isNaN(rotYPowered) && rotDestY != rotYPowered) setRotY(rotYPowered);
			} else {
				if (!Float.isNaN(rotXUnpowered) && rotDestX != rotXUnpowered) setRotX(rotXUnpowered);
				if (!Float.isNaN(rotYUnpowered) && rotDestY != rotYUnpowered) setRotY(rotYUnpowered);
			}
			sync();
		}
	}

	@Override
	protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		super.saveAdditional(output);
		output.putFloat("rotXUnpowered", rotXUnpowered);
		output.putFloat("rotYUnpowered", rotYUnpowered);
		output.putFloat("rotXPowered", rotXPowered);
		output.putFloat("rotYPowered", rotYPowered);
		output.putFloat("rotDestX", rotDestX);
		output.putFloat("rotPrevX", rotPrevX);
		output.putFloat("rotDestY", rotDestY);
		output.putFloat("rotPrevY", rotPrevY);
		output.putBoolean("transitionX", transitionX);
		output.putBoolean("transitionY", transitionY);
		output.putBoolean("powered", powered);
		output.putLong("worldTime", worldTime);
	}

	@Override
	public void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		super.loadAdditional(input);
		rotXUnpowered = input.getFloatOr("rotXUnpowered", 0.0F);
		rotYUnpowered = input.getFloatOr("rotYUnpowered", 0.0F);
		rotXPowered = input.getFloatOr("rotXPowered", 0.0F);
		rotYPowered = input.getFloatOr("rotYPowered", 0.0F);
		rotDestX = input.getFloatOr("rotDestX", 0.0F);
		rotPrevX = input.getFloatOr("rotPrevX", 0.0F);
		rotDestY = input.getFloatOr("rotDestY", 0.0F);
		rotPrevY = input.getFloatOr("rotPrevY", 0.0F);
		transitionX = input.getBooleanOr("transitionX", false);
		transitionY = input.getBooleanOr("transitionY", false);
		powered = input.getBooleanOr("powered", false);
		worldTime = input.getLongOr("worldTime", 0L);
	}
}
