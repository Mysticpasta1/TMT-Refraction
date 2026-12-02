package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.DimWithPos;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.common.block.BlockWormHole;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}; LibrarianLib's {@code DimWithPos} is
 * replaced by {@link DimWithPos} (dimension is now a {@code ResourceKey<Level>}). Dimension travel
 * uses {@link Entity#changeDimension(ServerLevel)} instead of the int-id {@code changeDimension};
 * {@code getEntityData()}->{@link Entity#getPersistentData()}; {@code getEntitiesWithinAABB}->
 * {@code getEntitiesOfClass}; {@code AxisAlignedBB.expand}->{@link AABB#expandTowards}. The particle
 * packet is deferred to the networking milestone; {@code BlockWormHole.wormholes} resolves once the
 * Wormhole block is ported.</p>
 */
public class TileWormhole extends MultipleBeamTile {

	public TileWormhole(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WORMHOLE.get(), pos, state);
	}

	/**
	 * Picks a safe exit next to the partner wormhole: the first adjacent spot with room for the
	 * entity (feet placed on the block's floor, so nobody materialises half-buried). Prefers the
	 * horizontal sides — arriving BESIDE the partner keeps the arrival spot outside its
	 * touch-detection zone, so entities don't ping-pong back — then above, then below.
	 */
	private static Vec3 findExit(@Nullable ServerLevel target, BlockPos mouth, Entity entity) {
		if (target != null) {
			Direction[] order = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN};
			for (Direction dir : order) {
				BlockPos feet = mouth.relative(dir);
				boolean feetFree = !target.getBlockState(feet).blocksMotion();
				boolean headFree = entity.getBbHeight() <= 1 || !target.getBlockState(feet.above()).blocksMotion();
				if (feetFree && headFree)
					return new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
			}
		}
		BlockPos above = mouth.above();
		return new Vec3(above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
	}

	@Override
	public void serverTick() {
		super.serverTick();
		if (level.isClientSide) return;

		if (outputBeam == null) {
			Color finalColor = null;
			DimWithPos finalDimWithPos = null;
			for (Color color : BlockWormHole.wormholes.keySet()) {
				for (DimWithPos dimWithPos : BlockWormHole.wormholes.get(color)) {
					if (dimWithPos.dim().equals(level.dimension())
							&& dimWithPos.pos().equals(worldPosition)) {
						finalColor = color;
						finalDimWithPos = dimWithPos;
						break;
					}
				}
			}
			if (finalColor == null) return;
			BlockWormHole.wormholes.remove(finalColor, finalDimWithPos);
			return;
		}

		boolean add = true;
		for (Color color : BlockWormHole.wormholes.keySet()) {
			for (DimWithPos dimWithPos : BlockWormHole.wormholes.get(color)) {
				if (dimWithPos.dim().equals(level.dimension())
						&& dimWithPos.pos().equals(worldPosition)) {
					if (Utils.doColorsMatch(color, outputBeam.getColor())) {
						add = false;
					}
				}
			}
		}
		if (add) BlockWormHole.wormholes.put(outputBeam.getColor(), new DimWithPos(level, worldPosition));

		boolean anyMatch = false;
		DimWithPos closest = null;
		for (Color color : BlockWormHole.wormholes.keySet()) {
			if (Utils.doColorsMatch(color, outputBeam.getColor())) {
				anyMatch = true;

				for (DimWithPos dimWithPos : BlockWormHole.wormholes.get(color)) {
					if (dimWithPos.pos().equals(worldPosition) && dimWithPos.dim().equals(level.dimension()))
						continue;
					if (closest == null) closest = dimWithPos;
					else if (dimWithPos.pos().distSqr(worldPosition) < closest.pos().distSqr(worldPosition))
						closest = dimWithPos;
				}
				break;
			}
		}
		if (!anyMatch) return;
		if (closest == null) return;

		// The wormhole accepts entities TOUCHING any of its faces — the tight box matters: with a
		// generous 1-block zone, the exit beside the partner was still inside the partner's zone
		// and entities looped back and forth.
		List<Entity> entityList = level.getEntitiesOfClass(Entity.class, new AABB(worldPosition).inflate(0.05));
		if (!entityList.isEmpty()) {
			for (Entity entity : entityList) {
				CompoundTag data = entity.getPersistentData();
				if (data.contains("wormhole_cooldown")) {
					int cooldown = data.getInt("wormhole_cooldown");
					if (cooldown > 0)
						data.putInt("wormhole_cooldown", cooldown - 1);
					else data.remove("wormhole_cooldown");
				} else {
					Entity travelled = entity;
					if (!entity.level().dimension().equals(closest.dim())) {
						ServerLevel target = level.getServer() == null ? null : level.getServer().getLevel(closest.dim());
						if (target != null) travelled = entity.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(
								target, entity.position(), entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(),
								net.minecraft.world.level.portal.DimensionTransition.PLAY_PORTAL_SOUND));
					}
					if (travelled != null) {
						ServerLevel exitLevel = travelled.level() instanceof ServerLevel esl ? esl : null;
						Vec3 dest = findExit(exitLevel, closest.pos(), travelled);
						travelled.teleportTo(dest.x, dest.y, dest.z);
						travelled.getPersistentData().putInt("wormhole_cooldown", 10);

						// Starry burst at both mouths (ServerLevel.sendParticles broadcasts to clients,
						// replacing the 1.12 PacketWormholeParticles). END_ROD, not PORTAL — no purple.
						if (level instanceof ServerLevel sl) {
							Vec3 mouth = Vec3.atCenterOf(worldPosition);
							sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, mouth.x, mouth.y, mouth.z, 40, 0.4, 0.4, 0.4, 0.1);
							ServerLevel target = sl.getServer().getLevel(closest.dim());
							if (target != null)
								target.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, dest.x, dest.y + 0.5, dest.z, 40, 0.4, 0.4, 0.4, 0.1);
						}
					}
				}
			}
		}
	}
}
