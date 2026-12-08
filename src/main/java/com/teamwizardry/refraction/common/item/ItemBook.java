package com.teamwizardry.refraction.common.item;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemBook extends Item {

	public ItemBook(Item.Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> tooltip, @Nonnull TooltipFlag flag) {
		tooltip.accept(Component.translatable("simple_name." + Constants.MOD_ID + ":book"));
	}

	@Nonnull
	@Override
	public InteractionResult use(@Nonnull Level worldIn, Player playerIn, @Nonnull InteractionHand hand) {
		// Called straight, not through DistExecutor: the lambda form drags the Screen type into
		// this class's constant pool and Forge's dist cleaner rejects it on a dedicated server.
		if (worldIn.isClientSide() && FMLEnvironment.getDist() == Dist.CLIENT)
			com.teamwizardry.refraction.client.ClientScreens.openGuideBook();
		return InteractionResult.SUCCESS;
	}
}
