package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.IAmmo;
import com.teamwizardry.refraction.api.IAmmoConsumer;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

	public ItemPhotonCannon(Item.Properties properties) {
		super(properties.stacksTo(1));
	}

	@Nonnull
	@Override
	public InteractionResult use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack stack = playerIn.getItemInHand(hand);
		if (!ItemData.contains(stack, "color"))
			return InteractionResult.FAIL;

		Color color = new Color(ItemData.getInt(stack, "color", 0xFFFFFF), true);
		ItemStack ammo = IAmmoConsumer.findAmmo(playerIn, color);
		if (ammo == null) return InteractionResult.FAIL;
		IAmmo ammoItem = (IAmmo) ammo.getItem();

		if (!ammoItem.drain(ammo, 1, true)) return InteractionResult.FAIL;

		int ammoColor = ammoItem.getInternalColor(ammo);
		if (ammoColor != color.getRGB())
			ItemData.putInt(stack, "color", ammoColor);

		if (!playerIn.getAbilities().instabuild)
			ammoItem.drain(ammo, 1, false);

		boolean handMod = playerIn.getMainHandItem() == stack ^ playerIn.getMainArm() == HumanoidArm.LEFT;
		Vec3 cross = playerIn.getViewVector(1).cross(new Vec3(0, playerIn.getEyeHeight(), 0)).normalize().scale(playerIn.getBbWidth() / 2);
		if (!handMod) cross = cross.scale(-1);
		Vec3 playerVec = new Vec3(playerIn.getX() + cross.x, playerIn.getY() + playerIn.getEyeHeight() + cross.y - 0.2, playerIn.getZ() + cross.z);

		if (worldIn.isClientSide()) return InteractionResult.FAIL;

		EntityPlasma plasma = new EntityPlasma(worldIn, playerIn.getViewVector(1), color, playerIn.getId());
		plasma.setPos(playerVec.x, playerVec.y, playerVec.z);
		worldIn.addFreshEntity(plasma);
		playerIn.getCooldowns().addCooldown(stack, 5);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> tooltip, @Nonnull TooltipFlag flag) {
		java.util.List<Component> lines = new java.util.ArrayList<>(); RefractionTooltips.colorLine(stack, lines); lines.forEach(tooltip);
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
