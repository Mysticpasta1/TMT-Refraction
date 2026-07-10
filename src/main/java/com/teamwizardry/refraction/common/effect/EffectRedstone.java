package com.teamwizardry.refraction.common.effect;

import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.common.block.BlockInvisibleRedstone;
import com.teamwizardry.refraction.common.tile.TileInvisibleRedstone;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code IBlockState}->{@link BlockState}, {@code EnumFacing}->{@link Direction},
 * {@code getDefaultState().withProperty}->{@code defaultBlockState().setValue}, {@code getValue} kept,
 * {@code setBlockState}->{@link Level#setBlockAndUpdate}, {@code getTileEntity}->{@code getBlockEntity},
 * {@code PotionEffect}->{@link MobEffectInstance}.</p>
 */
public class EffectRedstone extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.ORANGE;
	}

	@Override
	public void runFinalBlock(Level world, BlockPos pos, int potency) {
		Direction facing = beam.trace instanceof BlockHitResult hit ? hit.getDirection() : null;
		if (facing == null) return;

		int power = potency * 15 / 255;
		BlockState invisible = ModBlocks.INVISIBLE_REDSTONE.get().defaultBlockState();

		BlockState adjacentState = world.getBlockState(pos.relative(facing));
		if (adjacentState.isAir()) {
			world.setBlockAndUpdate(pos.relative(facing), invisible.setValue(BlockInvisibleRedstone.POWER, power));
		} else if (adjacentState.getBlock() == ModBlocks.INVISIBLE_REDSTONE.get()) {
			if (adjacentState.getValue(BlockInvisibleRedstone.POWER) != power)
				world.setBlockAndUpdate(pos.relative(facing), adjacentState.setValue(BlockInvisibleRedstone.POWER, power));
			if (world.getBlockEntity(pos.relative(facing)) instanceof TileInvisibleRedstone te) te.expiry = 5;
		} else {
			for (Direction otherFacing : Direction.values()) {
				if (otherFacing != facing) {
					BlockState adjacentState2 = world.getBlockState(pos.relative(otherFacing));
					if (adjacentState2.isAir()) {
						world.setBlockAndUpdate(pos.relative(otherFacing), invisible.setValue(BlockInvisibleRedstone.POWER, power));
					} else if (adjacentState2.getBlock() == ModBlocks.INVISIBLE_REDSTONE.get()) {
						if (adjacentState2.getValue(BlockInvisibleRedstone.POWER) != power)
							world.setBlockAndUpdate(pos.relative(otherFacing), adjacentState2.setValue(BlockInvisibleRedstone.POWER, power));
						if (world.getBlockEntity(pos.relative(otherFacing)) instanceof TileInvisibleRedstone te) te.expiry = 5;
					}
				}
			}
		}
	}

	@Override
	public void runEntity(Level world, Entity entity, int potency) {
		if (entity instanceof LivingEntity living)
			living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 5 * potency / 255, true, false));
	}
}
