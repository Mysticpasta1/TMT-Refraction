package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.IAmmoConsumer;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code onItemRightClick}->{@link #use}; the firing
 * property override moves to {@code ClientSetup} ({@code ItemProperties.register}); cooldown via
 * {@link Player#getCooldowns()}. The item colour handler uses {@link #getColor}.</p>
 */
public class ItemPhotonCannon extends Item implements IAmmoConsumer {

	public ItemPhotonCannon() {
		super(new Item.Properties().stacksTo(1));
	}

	@Nonnull
	@Override
	public InteractionResultHolder<ItemStack> use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack stack = playerIn.getItemInHand(hand);
		if (stack.getTag() == null || !stack.getTag().contains("color"))
			return InteractionResultHolder.fail(stack);

		Color color = new Color(stack.getTag().getInt("color"), true);
		ItemStack ammo = IAmmoConsumer.findAmmo(playerIn, color);
		if (ammo == null) return InteractionResultHolder.fail(stack);
		IAmmo ammoItem = (IAmmo) ammo.getItem();

		if (!ammoItem.drain(ammo, 1, true)) return InteractionResultHolder.fail(stack);

		int ammoColor = ammoItem.getInternalColor(ammo);
		if (ammoColor != color.getRGB())
			stack.getOrCreateTag().putInt("color", ammoColor);

		if (!playerIn.getAbilities().instabuild)
			ammoItem.drain(ammo, 1, false);

		boolean handMod = playerIn.getMainHandItem() == stack ^ playerIn.getMainArm() == HumanoidArm.LEFT;
		Vec3 cross = playerIn.getViewVector(1).cross(new Vec3(0, playerIn.getEyeHeight(), 0)).normalize().scale(playerIn.getBbWidth() / 2);
		if (!handMod) cross = cross.scale(-1);
		Vec3 playerVec = new Vec3(playerIn.getX() + cross.x, playerIn.getY() + playerIn.getEyeHeight() + cross.y - 0.2, playerIn.getZ() + cross.z);

		if (worldIn.isClientSide) return InteractionResultHolder.fail(stack);

		EntityPlasma plasma = new EntityPlasma(worldIn, playerIn.getViewVector(1), color, playerIn.getId());
		plasma.setPos(playerVec.x, playerVec.y, playerVec.z);
		worldIn.addFreshEntity(plasma);
		playerIn.getCooldowns().addCooldown(this, 5);
		return InteractionResultHolder.success(stack);
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.colorLine(stack, tooltip);
	}

	public Color getColor(ItemStack stack) {
		Color c = new Color(stack.getOrCreateTag().contains("color") ? stack.getOrCreateTag().getInt("color") : 0xFFFFFF);
		float[] comps = c.getRGBComponents(null);
		c = new Color(
				(float) Math.max(comps[0] - 0.12, 0),
				(float) Math.max(comps[1] - 0.12, 0),
				(float) Math.max(comps[2] - 0.12, 0));
		return ColorUtils.pulseColor(c);
	}
}
