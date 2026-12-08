package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code EnumAction}->{@link ItemUseAnimation};
 * {@code onItemRightClick}->{@link #use}; {@code onUsingTick}->{@link #onUseTick};
 * {@code getPrimaryHand}->{@link Player#getMainArm()}.</p>
 */
public class ItemLaserPen extends Item {

	public static final double RANGE = 32;

	public ItemLaserPen(Item.Properties properties) {
		super(properties.stacksTo(1));
	}

	@Nonnull
	@Override
	public ItemUseAnimation getUseAnimation(@Nonnull ItemStack stack) {
		return ItemUseAnimation.BOW;
	}

	@Override
	public int getUseDuration(@Nonnull ItemStack stack, @Nonnull LivingEntity entity) {
		return 1000;
	}

	@Nonnull
	@Override
	public InteractionResult use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack itemStackIn = playerIn.getItemInHand(hand);
		playerIn.startUsingItem(hand);
		if (!worldIn.isClientSide()) {
			EntityLaserPointer e = new EntityLaserPointer(worldIn, playerIn, hand == InteractionHand.MAIN_HAND ^ playerIn.getMainArm() == HumanoidArm.LEFT);
			e.updateRayPos();
			worldIn.addFreshEntity(e);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void onUseTick(@Nonnull Level level, @Nonnull LivingEntity player, @Nonnull ItemStack stack, int count) {
		Vec3 look = player.getViewVector(1);
		Vec3 origin;

		if (player instanceof Player p) {
			// Start at the hand holding the pen rather than at the middle of the face. The lateral
			// offset follows the arm the stack is actually held in, and the forward/down offsets put
			// the origin at the rendered tool's muzzle.
			Vec3 handAngle = p.getHandHoldingItemAngle(stack.getItem());
			origin = p.getEyePosition(1).add(handAngle).add(look.scale(0.35)).add(0, -0.22, 0);
		} else {
			Vec3 cross = look.cross(new Vec3(0, player.getEyeHeight(), 0)).normalize().scale(player.getBbWidth() / 2);
			origin = new Vec3(player.getX() + cross.x, player.getY() + player.getEyeHeight() + cross.y, player.getZ() + cross.z);
		}

		new Beam(player.level(), origin, look, (new EffectAesthetic()).setColor(new Color(0x20FF0000, true)))
				.setEntitySkip(player)
				.spawn();
	}
}
