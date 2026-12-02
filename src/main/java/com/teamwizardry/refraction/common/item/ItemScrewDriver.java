package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.IPrecision;
import com.teamwizardry.refraction.api.ItemData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

import static com.teamwizardry.refraction.api.IPrecision.Helper.MODE_TAG;
import static com.teamwizardry.refraction.api.IPrecision.Helper.getRotationIndex;
import static com.teamwizardry.refraction.api.IPrecision.Helper.multipliers;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code ItemMod}->{@link Item}; {@code onItemUse}->{@link #useOn};
 * {@code onItemRightClick}->{@link #use}; the screwdriver tool-class harvesting hook is dropped (tool
 * classes were removed in favour of tags). Mode index is stored in item NBT.</p>
 */
public class ItemScrewDriver extends Item {

	public ItemScrewDriver() {
		super(new Item.Properties().stacksTo(1));
	}

	@Nonnull
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level worldIn = context.getLevel();
		BlockState state = worldIn.getBlockState(context.getClickedPos());
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		boolean sneaking = player != null && player.isShiftKeyDown();

		if (state.getBlock() instanceof IPrecision precision) {
			precision.adjust(worldIn, context.getClickedPos(), stack, sneaking, context.getClickedFace());
			return InteractionResult.SUCCESS;
		}
		return changeRotationIndex(stack, sneaking);
	}

	@Nonnull
	@Override
	public InteractionResultHolder<ItemStack> use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		ItemStack stack = playerIn.getItemInHand(hand);
		changeRotationIndex(stack, playerIn.isShiftKeyDown());
		return InteractionResultHolder.success(stack);
	}

	private InteractionResult changeRotationIndex(ItemStack stack, boolean sneaking) {
		int ori = getRotationIndex(stack);
		int i = Mth.clamp(sneaking ? ori - 1 : ori + 1, 0, multipliers.length - 1);

		if (ori == i) return InteractionResult.FAIL;

		ItemData.putInt(stack, MODE_TAG, i);
		return InteractionResult.SUCCESS;
	}
}
