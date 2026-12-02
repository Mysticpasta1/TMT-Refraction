package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.common.tile.TileAssemblyTable;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock};
 * {@code onBlockActivated}->{@link #use}; {@code breakBlock}->{@link #onRemove}; the
 * {@code TileEntitySpecialRenderer} bind ({@code initModel}) moves to {@code ClientSetup}.</p>
 */
public class BlockAssemblyTable extends Block implements EntityBlock, ILightSink {

	public BlockAssemblyTable() {
		super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1F).sound(SoundType.METAL).noOcclusion());
	}

	@Nullable
	private TileAssemblyTable getTE(Level world, BlockPos pos) {
		BlockEntity be = world.getBlockEntity(pos);
		return be instanceof TileAssemblyTable ? (TileAssemblyTable) be : null;
	}

	@Override
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		TileAssemblyTable te = getTE(world, pos);
		if (te != null) te.handleBeam(beam);
		return true;
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public net.minecraft.world.ItemInteractionResult useItemOn(@Nonnull ItemStack heldStack, @Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Player playerIn, @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
		ItemStack heldItem = playerIn.getItemInHand(hand);

		if (!worldIn.isClientSide) {
			TileAssemblyTable table = getTE(worldIn, pos);
			if (table == null) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

			if (table.behavior != null) {
				boolean allowedToEdit = table.behavior.canEditItems(table.inventory, table.output, table.craftingTime);
				if (allowedToEdit)
					table.behavior = null;
				else return net.minecraft.world.ItemInteractionResult.SUCCESS;
			}

			if (!table.output.getStackInSlot(0).isEmpty()) {
				ItemHandlerHelper.giveItemToPlayer(playerIn, table.output.extractItem(0, 64, false));
			} else if (!heldItem.isEmpty() && !playerIn.isShiftKeyDown()) {
				ItemStack stack = heldItem.copy();
				stack.setCount(1);
				ItemStack insert = ItemHandlerHelper.insertItem(table.inventory, stack, false);
				// Inserting is a transfer, not a use — always take the item from the stack.
				if (insert.isEmpty())
					heldItem.shrink(1);
			} else if (playerIn.isShiftKeyDown() && CapsUtils.getOccupiedSlotCount(table.inventory) > 0) {
				ItemHandlerHelper.giveItemToPlayer(playerIn, table.inventory.extractItem(CapsUtils.getLastOccupiedSlot(table.inventory), 1, false));
			}
			table.setChanged();
			table.sync();
		}
		return net.minecraft.world.ItemInteractionResult.sidedSuccess(worldIn.isClientSide);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onRemove(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState newState, boolean isMoving) {
		if (!state.is(newState.getBlock())) {
			TileAssemblyTable table = getTE(worldIn, pos);
			if (table != null) {
				for (ItemStack stack : CapsUtils.getListOfItems(table.inventory))
					Containers.dropItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), stack);
				for (ItemStack stack : CapsUtils.getListOfItems(table.output))
					Containers.dropItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), stack);
			}
		}
		super.onRemove(state, worldIn, pos, newState, isMoving);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileAssemblyTable(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.ASSEMBLY_TABLE.get() ? (lvl, pos, st, be) -> MultipleBeamTile.tick(lvl, pos, st, (MultipleBeamTile) be) : null;
	}
}
