package com.teamwizardry.refraction.api.beam;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.PosUtils;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code World}->{@link Level}, {@code EntityLivingBase}->{@link LivingEntity},
 * {@code EntityPlayer}->{@link Player}, {@code net.minecraft.init.MobEffects}->
 * {@code net.minecraft.world.effect.MobEffects}, {@code getActivePotionEffect}->{@link LivingEntity#getEffect},
 * {@code getArmorInventoryList()}->{@link LivingEntity#getArmorSlots()},
 * {@code getPosition()}->{@link Entity#blockPosition()}.</p>
 */
public abstract class Effect implements Cloneable {

	public Beam beam;

	public Color color;

	public Effect() {
		this.color = getEffectColor();
	}

	@Nonnull
	protected abstract Color getEffectColor();

	public Effect setPotency(int potency) {
		this.color = new Color(color.getRed(), color.getGreen(), color.getBlue(), potency);
		return this;
	}

	public int getPotency() {
		return this.color.getAlpha();
	}

	public Effect setBeam(Beam beam) {
		this.beam = beam;
		return this;
	}

	public Effect setColor(Color color) {
		this.color = color;
		return this;
	}

	public EffectType getType() {
		return EffectType.SINGLE;
	}

	public void runEntity(Level world, Entity entity, int potency) {
	}

	public void runBlock(Level world, BlockPos pos, int potency) {
	}

	public void run(Level world) {
	}

	public void specialRunBlock(Level world, BlockPos pos, LivingEntity caster, int potency) {
		runBlock(world, pos, potency);
	}

	public void specialRunFinalBlock(Level world, BlockPos pos, LivingEntity caster, int potency) {
		runFinalBlock(world, pos, potency);
	}

	public void specialRunEntity(@Nonnull Level world, Entity entity, LivingEntity caster, int potency) {
		runEntity(world, entity, potency);
	}

	public void runFinalBlock(Level world, BlockPos pos, int potency) {
	}

	void addEntity(@Nonnull Level world, @Nonnull Entity entity) {
		int potency = calculateEntityPotency(entity);
		if (doesTrigger(potency) && !stillFail()) {
			runEntity(world, entity, potency);
		}
	}

	void addBlock(@Nonnull Level world, @Nonnull BlockPos pos) {
		int potency = calculateBlockPotency(pos);
		if (doesTrigger(potency) && !stillFail()) {
			runBlock(world, pos, potency);
		}
	}

	void addFinalBlock(@Nonnull Level world, @Nonnull BlockPos pos) {
		int potency = calculateBlockPotency(pos);
		if (doesTrigger(potency) && !stillFail()) {
			runFinalBlock(world, pos, potency);
		}
	}

	void specialAddBlock(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull LivingEntity caster) {
		int potency = calculateBlockPotency(pos);
		if (doesTrigger(potency) && !stillFail()) {
			specialRunBlock(world, pos, caster, potency);
		}
	}

	void specialAddFinalBlock(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull LivingEntity caster) {
		int potency = calculateBlockPotency(pos);
		if (doesTrigger(potency) && !stillFail()) {
			specialRunFinalBlock(world, pos, caster, potency);
		}
	}

	void specialAddEntity(@Nonnull Level world, @Nonnull Entity entity, @Nonnull LivingEntity caster) {
		int potency = calculateEntityPotency(entity);
		if (doesTrigger(potency) && !stillFail()) {
			specialRunEntity(world, entity, caster, potency);
		}
	}

	List<Entity> filterEntities(List<Entity> entityList) {
		entityList.removeIf(entity -> getPotency() < 1
				|| (beam.entityToSkip != null
				&& beam.entityToSkip.equals(entity))
				|| (entity instanceof LivingEntity
				&& ((LivingEntity) entity).getEffect(MobEffects.INVISIBILITY) != null)
				|| (entity instanceof Player
				&& ((Player) entity).isSpectator()));
		return entityList;
	}

	private int calculateBlockPotency(BlockPos pos) {
		return Math.max(0, this.getPotency() - PosUtils.getDistance(beam.initLoc, beam.slope, pos) * ConfigValues.DISTANCE_LOSS);
	}

	private int calculateEntityPotency(Entity entity) {
		int potency = Math.max(0, this.getPotency() - PosUtils.getDistance(beam.initLoc, beam.slope, entity.blockPosition()) * ConfigValues.DISTANCE_LOSS);
		// getArmorSlots() moved from Entity to LivingEntity in 1.20.1.
		if (entity instanceof LivingEntity living) {
			for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
					net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
					net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
				ItemStack armor = living.getItemBySlot(slot);
				if (!armor.isEmpty() && armor.getItem() instanceof IReflectiveArmor)
					potency /= ((IReflectiveArmor) armor.getItem()).reflectionDampeningConstant(armor, this);
			}
		}
		return potency;
	}

	public boolean doesTrigger(int potency) {
		return potency > 0 && ThreadLocalRandom.current().nextInt((255 * ConfigValues.BEAM_EFFECT_TRIGGER_CHANCE) / potency) == 0;
	}

	public boolean stillFail() {
		return false;
	}

	public Effect copy() {
		Effect clone = null;
		try {
			clone = (Effect) clone();
		} catch (CloneNotSupportedException ignored) {
		}
		return clone;
	}

	public enum EffectType {
		SINGLE, BEAM
	}
}
