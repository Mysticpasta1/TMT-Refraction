package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.IBeamImmune;
import com.teamwizardry.refraction.api.beam.IBeamOwner;
import com.teamwizardry.refraction.common.tile.TileCreativeLaser;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Saad on 10/6/2016.
 *
 * <p>1.20.1 port: custom {@code PropertyEnum}/meta blockstate -> vanilla {@link BlockStateProperties#FACING};
 * {@code getStateForPlacement(...pitch...)} uses {@link BlockPlaceContext}/{@link Player#getXRot()};
 * render layer (CUTOUT) is registered client-side in {@code ClientSetup}.</p>
 */
public class BlockCreativeLaser extends Block implements EntityBlock, IBeamImmune {

	/** The placer owns the beams this laser fires; claim protection needs to know whose they are. */
	@Override
	public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		IBeamOwner.stamp(level, pos, placer);
	}

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public BlockCreativeLaser(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion().randomTicks().lightLevel(st -> 15));
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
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

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileCreativeLaser(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.CREATIVE_LASER.get() ? (lvl, pos, st, be) -> TileCreativeLaser.tick(lvl, pos, st, (TileCreativeLaser) be) : null;
	}

	@Override
	public boolean isImmune(@Nonnull Level world, @Nonnull BlockPos pos) {
		return true;
	}
}
