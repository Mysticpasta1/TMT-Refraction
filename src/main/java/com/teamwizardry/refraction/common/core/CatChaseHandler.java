package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.EnumSet;
import java.util.List;

/**
 * Created by TheCodeWarrior
 *
 * <p>1.20.1 port: {@code EntityOcelot} split into {@link Ocelot} and {@link Cat}, and
 * {@code EntityJoinWorldEvent} became {@link EntityJoinLevelEvent}. The 1.12 version hung a
 * {@code EntityAINearestAttackableTarget} on the ocelot's target task list, which is impossible
 * here: that goal is bounded by {@code LivingEntity} and the ported {@link EntityLaserPointer} is a
 * plain {@link net.minecraft.world.entity.Entity}. Instead the cat gets a normal movement goal that
 * paths at the dot, which reads the same in game — the cat runs at the spot and pounces around it.</p>
 */
public class CatChaseHandler {

	public static final CatChaseHandler INSTANCE = new CatChaseHandler();

	private CatChaseHandler() {
		NeoForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void spawn(EntityJoinLevelEvent event) {
		if (event.getLevel().isClientSide()) return; // goals only run on the server's copy
		if (event.getEntity() instanceof Cat cat) addGoal(cat);
		else if (event.getEntity() instanceof Ocelot ocelot) addGoal(ocelot);
	}

	/**
	 * Priority 3 keeps the chase below "sit when ordered" (a sitting cat stays sat) while still
	 * beating tempting, strolling and the block-sitting goal.
	 */
	private static void addGoal(PathfinderMob mob) {
		for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals())
			if (wrapped.getGoal() instanceof ChaseLaserPointerGoal) return;
		mob.goalSelector.addGoal(3, new ChaseLaserPointerGoal(mob, 1.2D));
	}

	/** Paths a cat at the nearest laser-pointer dot for as long as one is in range. */
	public static class ChaseLaserPointerGoal extends Goal {

		/** How far a cat notices the dot, and how far it will follow it before losing interest. */
		private static final double RANGE = 16.0D;
		/** Ticks between path recalculations; the dot moves every tick, repathing every tick thrashes. */
		private static final int REPATH_INTERVAL = 5;

		private final PathfinderMob mob;
		private final double speed;
		private EntityLaserPointer dot;
		private int repathCooldown;

		public ChaseLaserPointerGoal(PathfinderMob mob, double speed) {
			this.mob = mob;
			this.speed = speed;
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			dot = nearestDot();
			return dot != null;
		}

		@Override
		public boolean canContinueToUse() {
			return dot != null && dot.isAlive() && mob.distanceToSqr(dot) <= RANGE * RANGE;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			repathCooldown = 0;
		}

		@Override
		public void stop() {
			dot = null;
			mob.getNavigation().stop();
		}

		@Override
		public void tick() {
			if (dot == null) return;
			mob.getLookControl().setLookAt(dot.getX(), dot.getY(), dot.getZ());
			if (--repathCooldown <= 0) {
				repathCooldown = REPATH_INTERVAL;
				mob.getNavigation().moveTo(dot.getX(), dot.getY(), dot.getZ(), speed);
			}
		}

		/**
		 * The closest dot in range. No line-of-sight test: the dot sits exactly on a block face, so a
		 * sight raytrace stops on that block and would always report the dot as hidden.
		 */
		private EntityLaserPointer nearestDot() {
			List<EntityLaserPointer> dots = mob.level().getEntitiesOfClass(
					EntityLaserPointer.class, mob.getBoundingBox().inflate(RANGE));
			EntityLaserPointer best = null;
			double bestSq = Double.MAX_VALUE;
			for (EntityLaserPointer candidate : dots) {
				double distSq = mob.distanceToSqr(candidate);
				if (distSq < bestSq) {
					best = candidate;
					bestSq = distSq;
				}
			}
			return best;
		}
	}
}
