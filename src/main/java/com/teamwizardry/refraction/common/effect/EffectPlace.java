package com.teamwizardry.refraction.common.effect;

import com.mojang.authlib.GameProfile;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.beam.Effect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import java.awt.Color;
import java.lang.ref.WeakReference;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Saad on 9/15/2016.
 *
 * <p>1.20.1 port: {@code EntityItem}->{@link ItemEntity}, {@code EntityPlayerMP}->{@link ServerPlayer},
 * {@code WorldServer}->{@link ServerLevel}, {@code FakePlayer#interactionManager.processRightClickBlock}
 * -> {@code fakePlayer.gameMode.useItemOn(...)} taking a {@link BlockHitResult}. Item-type checks use
 * {@link BlockItem}/{@link HoeItem}/{@link IPlantable} ({@code ItemBlockSpecial}/{@code ItemSkull} are
 * gone — heads are ordinary {@link BlockItem}s now).</p>
 */
public class EffectPlace extends Effect {

	@Nonnull
	protected Color getEffectColor() {
		return Color.PINK;
	}

	private static WeakReference<FakePlayer> fakePlayerHolder = null;

	@Override
	public boolean doesTrigger(int potency) {
		return potency > 0 && ThreadLocalRandom.current().nextInt((int) Math.max(1, (1.5 * ConfigValues.BEAM_EFFECT_TRIGGER_CHANCE) / potency)) == 0;
	}

	@Override
	public boolean stillFail() {
		return ConfigValues.EXTRA_FAIL_CHANCE_PINK > 1 && ThreadLocalRandom.current().nextInt(ConfigValues.EXTRA_FAIL_CHANCE_PINK) == 0;
	}

	@Override
	public EffectType getType() {
		return EffectType.BEAM;
	}

	@Override
	public void runEntity(@Nonnull Level world, Entity entity, int potency) {
		if (!(entity instanceof ItemEntity item)) return;
		if (!(beam.trace instanceof BlockHitResult hit)) return;
		ItemStack stack = item.getItem();
		if (isValidItem(stack)) {
			placeBlock(world, hit, potency, stack, null, item.position());
		}
	}

	@Override
	public void specialRunFinalBlock(Level world, BlockPos pos, LivingEntity caster, int potency) {
		if (!(caster instanceof ServerPlayer player)) return;
		if (!(beam.trace instanceof BlockHitResult hit)) return;

		ItemStack chosenStack = ItemStack.EMPTY;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!isValidItem(stack)) continue;
			chosenStack = stack;
			break;
		}
		if (chosenStack.isEmpty()) return;

		placeBlock(world, hit, potency, chosenStack, player, Vec3.ZERO);
	}

	private void placeBlock(Level world, BlockHitResult trace, int potency, ItemStack stack, @Nullable ServerPlayer caster, Vec3 source) {
		BlockPos pos = trace.getBlockPos();
		if (!world.isLoaded(pos)) {
			return;
		}
		if (!(world instanceof ServerLevel serverLevel)) return;
		FakePlayer fakePlayer;
		if (fakePlayerHolder == null || (fakePlayer = fakePlayerHolder.get()) == null) {
			fakePlayerHolder = new WeakReference<>((fakePlayer = FakePlayerFactory.get(serverLevel, new GameProfile(UUID.randomUUID(), "Refraction Place Effect"))));
		}

		fakePlayer.setXRot((float) Math.asin(beam.slope.y) / 0.017453292F);
		fakePlayer.setYRot((float) (-Mth.atan2(beam.slope.x, beam.slope.z) * (180D / Math.PI)));

		fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, stack);
		fakePlayer.setShiftKeyDown(true);
		fakePlayer.gameMode.useItemOn(fakePlayer, world, stack, InteractionHand.MAIN_HAND, trace);

		if (fakePlayer.getMainHandItem() != stack) {
			if (caster == null) {
				if (!world.isClientSide) {
					ItemEntity entityItem = new ItemEntity(world, source.x, source.y, source.z, fakePlayer.getMainHandItem());
					world.addFreshEntity(entityItem);
				}
			} else {
				ItemHandlerHelper.giveItemToPlayer(caster, fakePlayer.getMainHandItem());
			}
		}
	}

	public static boolean isValidItem(ItemStack stack) {
		if (!stack.isEmpty()) {
			Item item = stack.getItem();
			return item instanceof BlockItem || item instanceof IPlantable || item instanceof HoeItem;
		}
		return false;
	}
}
