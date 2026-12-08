package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.CapsUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.IBeamImmune;
import com.teamwizardry.refraction.api.beam.IBeamOwner;
import com.teamwizardry.refraction.api.soundmanager.ISoundEmitter;
import com.teamwizardry.refraction.common.tile.TileLaser;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock};
 * {@code onBlockActivated}->{@link #use}; {@code breakBlock}->{@link #onRemove};
 * comparator override renamed to {@link #hasAnalogOutputSignal}/{@link #getAnalogOutputSignal}; the
 * screwdriver tool-class hook and render-layer overrides are dropped (render layer moves to
 * {@code ClientSetup}).</p>
 */
public class BlockLaser extends Block implements EntityBlock, IBeamImmune, ISoundEmitter {

	/** The placer owns the beams this laser fires; claim protection needs to know whose they are. */
	@Override
	public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		IBeamOwner.stamp(level, pos, placer);
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public BlockLaser(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion().randomTicks().lightLevel(st -> 13));
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Nullable
	private TileLaser getTE(Level world, BlockPos pos) {
		BlockEntity be = world.getBlockEntity(pos);
		return be instanceof TileLaser ? (TileLaser) be : null;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Player placer = context.getPlayer();
		if (placer != null) {
			float pitch = placer.getXRot();
			if (pitch > 45) return defaultBlockState().setValue(FACING, Direction.UP);
			if (pitch < -45) return defaultBlockState().setValue(FACING, Direction.DOWN);
		}
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@SuppressWarnings("deprecation")
	@Override
	public boolean hasAnalogOutputSignal(@Nonnull BlockState state) {
		return true;
	}

	@SuppressWarnings("deprecation")
	@Override
	public int getAnalogOutputSignal(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull Direction direction) {
		TileLaser te = getTE(level, pos);
		if (te != null && !te.inventory.getStackInSlot(0).isEmpty())
			return (int) (te.inventory.getStackInSlot(0).getCount() / 64.0 * 15);
		return 0;
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public net.minecraft.world.InteractionResult useItemOn(@Nonnull ItemStack heldStack, @Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Player playerIn, @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
		ItemStack heldItem = playerIn.getItemInHand(hand);

		if (!heldItem.isEmpty()) {
			if (heldItem.getItem() != Items.GLOWSTONE_DUST) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;

			TileLaser laser = getTE(worldIn, pos);
			if (laser == null) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
			if (!worldIn.isClientSide()) {
				ItemStack stack = heldItem.copy();
				stack.setCount(1);
				ItemStack left = laser.inventory.insertItem(0, stack, false);
				// Inserting is a transfer, not a use — always take the item from the stack.
				if (left.isEmpty()) heldItem.shrink(1);
				laser.setChanged();
				playerIn.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
						"tooltip.refraction.glowstone", laser.inventory.getStackInSlot(0).getCount(), 64));
			}
		} else if (!worldIn.isClientSide()) {
			// Empty hand: report the fuel level.
			TileLaser laser = getTE(worldIn, pos);
			if (laser != null)
				playerIn.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
						"tooltip.refraction.glowstone", laser.inventory.getStackInSlot(0).getCount(), 64));
		}
		return net.minecraft.world.InteractionResult.SUCCESS;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileLaser(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.LASER.get() ? (lvl, pos, st, be) -> TileLaser.tick(lvl, pos, st, (TileLaser) be) : null;
	}

	@Override
	public boolean shouldEmit(@Nonnull Level world, @Nonnull BlockPos pos) {
		TileLaser laser = getTE(world, pos);
		return !(world.hasNeighborSignal(pos) || world.getBestNeighborSignal(pos) > 0) && laser != null && !laser.inventory.getStackInSlot(0).isEmpty();
	}

	@SuppressWarnings("deprecation")
	@Override
	public void affectNeighborsAfterRemoval(@Nonnull BlockState state, @Nonnull net.minecraft.server.level.ServerLevel worldIn, @Nonnull BlockPos pos, boolean isMoving) {
		if (true) {
			TileLaser laser = getTE(worldIn, pos);
			if (laser != null)
				for (ItemStack stack : CapsUtils.getListOfItems(laser.inventory))
					Containers.dropItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), stack);
		}
		super.affectNeighborsAfterRemoval(state, worldIn, pos, isMoving);
	}

	@Override
	public boolean isImmune(@Nonnull Level world, @Nonnull BlockPos pos) {
		return true;
	}
}
