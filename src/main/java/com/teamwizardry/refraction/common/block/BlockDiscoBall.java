package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.tile.TileDiscoBall;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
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
 * Created by Demoniaque
 *
 * <p>1.20.1 port: custom {@code PropertyEnum}/meta -> vanilla {@link BlockStateProperties#FACING};
 * TESR bind ({@code initModel}) moves to {@code ClientSetup}; ticking via the shared
 * {@link MultipleBeamTile#tick}.</p>
 */
public class BlockDiscoBall extends Block implements EntityBlock, ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public BlockDiscoBall(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(1F).sound(BlockSoundSets.METAL).noOcclusion().lightLevel(st -> 11));
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
	}

	// RenderDiscoBall draws the (spinning) ball; suppress the static baked model so it doesn't double up.
	@Nonnull
	@Override
	public RenderShape getRenderShape(@Nonnull BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		BlockEntity te = world.getBlockEntity(pos);
		if (te instanceof TileDiscoBall disco)
			disco.handleBeam(beam);
		return true;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileDiscoBall(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.DISCO_BALL.get() ? (lvl, pos, st, be) -> MultipleBeamTile.tick(lvl, pos, st, (MultipleBeamTile) be) : null;
	}
}
