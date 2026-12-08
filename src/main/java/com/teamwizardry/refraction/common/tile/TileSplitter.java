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
 * Created by Demoniaque
 *
 * <p>1.20.1 port: mirrors {@link TileMirror} (see it for the shared eased-rotation idiom). Splits an
 * incoming beam into a reflected and a transmitted half-strength beam.</p>
 */
public class TileSplitter extends BlockEntity {

	public float rotXUnpowered, rotYUnpowered, rotXPowered = Float.NaN, rotYPowered = Float.NaN;
	public float rotDestX, rotPrevX, rotDestY, rotPrevY;
	public boolean transitionX = false, transitionY = false, powered = false;
	public long worldTime = 0;

	public TileSplitter(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SPLITTER.get(), pos, state);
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

	/** Pushes rotation/transition state to tracking clients so the rendered head tracks the angle. */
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
		Vec3 outgoingDir = incomingDir.subtract(normal.scale(incomingDir.dot(normal) * 2));

		beam.createSimilarBeam(outgoingDir).setEffect(beam.effect.copy().setPotency(beam.getColor().getAlpha() / 2)).spawn();
		beam.createSimilarBeam(incomingDir).setEffect(beam.effect.copy().setPotency(beam.getColor().getAlpha() / 2)).spawn();
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileSplitter tile) {
		boolean wasTransitioning = tile.transitionX || tile.transitionY;
		double transitionTimeMaxX = Math.max(3, Math.min(Math.abs((tile.rotPrevX - tile.rotDestX) / 2.0), 10)),
				transitionTimeMaxY = Math.max(3, Math.min(Math.abs((tile.rotPrevY - tile.rotDestY) / 2.0), 10));
		double worldTimeTransition = (level.getGameTime() - tile.worldTime);

		float rotX, rotY;
		if (tile.transitionX) {
			if (worldTimeTransition < transitionTimeMaxX) {
				if (Math.round(tile.rotDestX) > Math.round(tile.rotPrevX))
					rotX = -((tile.rotDestX - tile.rotPrevX) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxX)) + (tile.rotDestX + tile.rotPrevX) / 2;
				else
					rotX = ((tile.rotPrevX - tile.rotDestX) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxX)) + (tile.rotDestX + tile.rotPrevX) / 2;
				if (tile.powered) tile.rotXPowered = rotX;
				else tile.rotXUnpowered = rotX;
			} else {
				rotX = tile.rotDestX;
				if (tile.powered) tile.rotXPowered = rotX;
				else tile.rotXUnpowered = rotX;
				tile.transitionX = false;
			}
			tile.setChanged();
		}
		if (tile.transitionY) {
			if (worldTimeTransition < transitionTimeMaxY) {
				if (Math.round(tile.rotDestY) > Math.round(tile.rotPrevY))
					rotY = -((tile.rotDestY - tile.rotPrevY) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxY)) + (tile.rotDestY + tile.rotPrevY) / 2;
				else
					rotY = ((tile.rotPrevY - tile.rotDestY) / 2) * Mth.cos((float) (worldTimeTransition * Math.PI / transitionTimeMaxY)) + (tile.rotDestY + tile.rotPrevY) / 2;
				if (tile.powered) tile.rotYPowered = rotY;
				else tile.rotYUnpowered = rotY;
			} else {
				rotY = tile.rotDestY;
				if (tile.powered) tile.rotYPowered = rotY;
				else tile.rotYUnpowered = rotY;
				tile.transitionY = false;
			}
			tile.setChanged();
		}

		if (wasTransitioning) tile.sync();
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
