package com.teamwizardry.refraction.api.beam;

import com.google.common.collect.HashMultimap;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.common.effect.EffectMundane;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code World}->{@link Level}, {@code RayTraceResult}->{@link HitResult}
 * ({@link BlockHitResult}/{@link EntityHitResult}), {@code AxisAlignedBB}->{@link AABB},
 * {@code getEntitiesWithinAABB}->{@link Level#getEntitiesOfClass}. The subscribed tick event moved
 * from {@code fml...gameevent.TickEvent.WorldTickEvent} to
 * {@link net.minecraftforge.event.TickEvent.LevelTickEvent}, and {@code Side}->{@link LogicalSide}.</p>
 */
public class EffectTracker {

	public static ArrayList<Effect> effectRegistry = new ArrayList<>();
	public static HashMap<BlockPos, Integer> gravityProtection = new HashMap<>();
	public static HashMap<Entity, Integer> gravityReset = new HashMap<>();
	private static final WeakHashMap<Level, EffectTracker> effectInstances = new WeakHashMap<>();
	private final HashMultimap<Effect, BlockPos> effects = HashMultimap.create();
	private final BlockTracker blockTracker;
	private final WeakReference<Level> world;

	public EffectTracker(Level world) {
		this.world = new WeakReference<>(world);
		this.blockTracker = new BlockTracker(world);
		MinecraftForge.EVENT_BUS.register(this);
	}

	public static void addEffect(Level world, Vec3 pos, Effect effect) {
		if (!effectInstances.containsKey(world))
			addInstance(world);
		effectInstances.get(world).effects.put(effect, BlockPos.containing(pos));
	}

	public static void addEffect(Level world, Beam beam) {
		if (!effectInstances.containsKey(world))
			addInstance(world);
		effectInstances.get(world).blockTracker.addBeam(beam);
	}

	public static boolean addInstance(Level world) {
		return effectInstances.putIfAbsent(world, new EffectTracker(world)) == null;
	}

	public static @Nonnull Effect getEffect(Color color) {
		double closestDist = Utils.getColorDistance(color, Color.WHITE);
		Effect closestColor = new EffectMundane();

		for (Effect effect : effectRegistry) {
			double dist = Utils.getColorDistance(color, effect.color);
			if (dist <= closestDist) {
				closestDist = dist;
				closestColor = effect;
			}
		}

		return closestColor.copy().setColor(color);
	}

	public static void registerEffect(Effect effect) {
		effectRegistry.add(effect);
	}

	@SubscribeEvent
	public void tick(TickEvent.LevelTickEvent event) {
		if (event.phase == TickEvent.Phase.START && event.side == LogicalSide.SERVER) {

			blockTracker.generateEffects();

			Level w = world.get();
			effects.keySet().removeIf(effect -> {
				if (effect != null && w != null && w.isLoaded(BlockPos.containing(effect.beam.initLoc)) && effects.get(effect) != null && effect.beam.trace != null) {
					// RUN EFFECT METHODS //
					effect.run(w);
					if (effect.beam.caster != null) {
						if (effect.beam.trace.getType() == HitResult.Type.BLOCK) {
							effect.specialAddFinalBlock(w, ((BlockHitResult) effect.beam.trace).getBlockPos(), (LivingEntity) effect.beam.caster);
						} else if (effect.beam.trace.getType() == HitResult.Type.ENTITY) {
							Entity hit = ((EntityHitResult) effect.beam.trace).getEntity();
							if (hit != null)
								effect.specialAddEntity(w, hit, (LivingEntity) effect.beam.caster);
						}

						effects.get(effect).forEach(blockPos -> {
							effect.specialAddBlock(w, blockPos, (LivingEntity) effect.beam.caster);

							if (effect.getType() == Effect.EffectType.BEAM) {
								AABB axis = new AABB(blockPos);
								List<Entity> entities = effect.filterEntities(w.getEntitiesOfClass(Entity.class, axis));
								entities.forEach(entity -> {
									if (entity != null)
										effect.specialAddEntity(w, entity, (LivingEntity) effect.beam.caster);
								});
							}
						});
					} else {
						if (effect.beam.trace.getType() == HitResult.Type.BLOCK) {
							effect.addFinalBlock(w, ((BlockHitResult) effect.beam.trace).getBlockPos());
						} else if (effect.beam.trace.getType() == HitResult.Type.ENTITY) {
							Entity hit = ((EntityHitResult) effect.beam.trace).getEntity();
							if (hit != null)
								effect.addEntity(w, hit);
						}

						effects.get(effect).forEach(blockPos -> {
							effect.addBlock(w, blockPos);

							if (effect.getType() == Effect.EffectType.BEAM) {
								AABB axis = new AABB(blockPos);
								List<Entity> entities = effect.filterEntities(w.getEntitiesOfClass(Entity.class, axis));
								entities.forEach(entity -> {
									if (entity != null) effect.addEntity(w, entity);
								});
							}
						});
					}
					// RUN EFFECT METHODS //
				}
				return true;
			});

			gravityProtection.keySet().removeIf(pos -> {
				if (gravityProtection.get(pos) > 0) {
					gravityProtection.put(pos, gravityProtection.get(pos) - 1);
					return false;
				} else return true;
			});

			gravityReset.keySet().removeIf(entity -> {
				if (gravityReset.get(entity) > 0) {
					gravityReset.put(entity, gravityReset.get(entity) - 1);
					return false;
				} else {
					entity.setNoGravity(false);
					return true;
				}
			});
		}
	}
}
