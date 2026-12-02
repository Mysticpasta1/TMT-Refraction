package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.common.entity.EntityGrenade;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code onPlayerStoppedUsing}->{@link #releaseUsing};
 * {@code onItemRightClick}->{@link #use}; {@code EnumAction}->{@link UseAnim};
 * {@code ItemBow.getArrowVelocity}->{@link BowItem#getPowerForTime}; {@code damageItem}->
 * {@link ItemStack#hurtAndBreak}; {@code velocityChanged}->{@code hurtMarked}. The item colour
 * handler uses {@link #getColor}.</p>
 */
public class ItemGrenade extends Item {

	public ItemGrenade() {
		super(new Item.Properties());
	}

	@Override
	public void releaseUsing(@Nonnull ItemStack stack, @Nonnull Level world, @Nonnull LivingEntity entityLiving, int timeLeft) {
		if (!ItemData.contains(stack, "color")) return;
		if (!(entityLiving instanceof Player entityplayer)) return;

		boolean shouldRemoveStack = entityplayer.getAbilities().instabuild
				|| EnchantmentHelper.getItemEnchantmentLevel(world.registryAccess().holderOrThrow(Enchantments.INFINITY), stack) > 0;

		int i = this.getUseDuration(stack, entityLiving) - timeLeft;
		if (stack.isEmpty() && !shouldRemoveStack) return;

		float f = BowItem.getPowerForTime(i);
		if (f < 0.5F) return;

		if (!world.isClientSide) {
			Color color = new Color(ItemData.getInt(stack, "color", 0xFFFFFF), true);
			EntityGrenade entityGrenade = new EntityGrenade(world, color, entityplayer);
			entityGrenade.setPos(entityplayer.getX(), entityplayer.getY() + entityplayer.getEyeHeight(), entityplayer.getZ());
			entityGrenade.shootFromRotation(entityplayer, entityplayer.getXRot(), entityplayer.getYRot(), 0.0F, f, 1.0F);
			stack.hurtAndBreak(1, entityplayer, entityplayer.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
			world.addFreshEntity(entityGrenade);
			entityGrenade.hurtMarked = true;
		}

		world.playSound(null, entityplayer.getX(), entityplayer.getY(), entityplayer.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1.0F, 1.0F / (entityplayer.getRandom().nextFloat() * 0.4F + 1.2F) + f * 0.5F);

		if (!shouldRemoveStack) stack.shrink(1);
	}

	@Nonnull
	@Override
	public InteractionResultHolder<ItemStack> use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack stack = playerIn.getItemInHand(hand);
		playerIn.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Nonnull
	@Override
	public UseAnim getUseAnimation(@Nonnull ItemStack stack) {
		if (!ItemData.contains(stack, "color")) return UseAnim.NONE;
		return UseAnim.BOW;
	}

	@Override
	public int getUseDuration(@Nonnull ItemStack stack, @Nonnull LivingEntity entity) {
		return 72000;
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.colorLine(stack, tooltip);
	}

	public Color getColor(ItemStack stack) {
		Color c = new Color(ItemData.getInt(stack, "color", 0xFFFFFF));
		float[] comps = c.getRGBComponents(null);
		c = new Color(
				(float) Math.max(comps[0] - 0.12, 0),
				(float) Math.max(comps[1] - 0.12, 0),
				(float) Math.max(comps[2] - 0.12, 0));
		return ColorUtils.pulseColor(c);
	}
}
