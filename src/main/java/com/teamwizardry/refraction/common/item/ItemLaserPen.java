package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code EnumAction}->{@link UseAnim};
 * {@code onItemRightClick}->{@link #use}; {@code onUsingTick}->{@link #onUseTick};
 * {@code getPrimaryHand}->{@link Player#getMainArm()}.</p>
 */
public class ItemLaserPen extends Item {

	public static final double RANGE = 32;

	public ItemLaserPen() {
		super(new Item.Properties().stacksTo(1));
	}

	@Nonnull
	@Override
	public UseAnim getUseAnimation(@Nonnull ItemStack stack) {
		return UseAnim.BOW;
	}

	@Override
	public int getUseDuration(@Nonnull ItemStack stack, @Nonnull LivingEntity entity) {
		return 1000;
	}

	@Nonnull
	@Override
	public InteractionResultHolder<ItemStack> use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack itemStackIn = playerIn.getItemInHand(hand);
		playerIn.startUsingItem(hand);
		if (!worldIn.isClientSide) {
			EntityLaserPointer e = new EntityLaserPointer(worldIn, playerIn, hand == InteractionHand.MAIN_HAND ^ playerIn.getMainArm() == HumanoidArm.LEFT);
			e.updateRayPos();
			worldIn.addFreshEntity(e);
		}
		return InteractionResultHolder.success(itemStackIn);
	}

	@Override
	public void onUseTick(@Nonnull Level level, @Nonnull LivingEntity player, @Nonnull ItemStack stack, int count) {
		boolean handMod = player.getMainHandItem() == stack ^ (player instanceof Player p && p.getMainArm() == HumanoidArm.LEFT);

		Vec3 cross = player.getViewVector(1).cross(new Vec3(0, player.getEyeHeight(), 0)).normalize().scale(player.getBbWidth() / 2);
		if (!handMod) cross = cross.scale(-1);
		Vec3 playerVec = new Vec3(player.getX() + cross.x, player.getY() + player.getEyeHeight() + cross.y, player.getZ() + cross.z);

		new Beam(player.level(), playerVec, player.getViewVector(1), (new EffectAesthetic()).setColor(new Color(0x20FF0000, true)))
				.setEntitySkip(player)
				.spawn();
	}
}
