package com.teamwizardry.refraction.common.block;

import com.google.common.collect.HashMultimap;
import com.teamwizardry.refraction.api.DimWithPos;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.tile.TileWormhole;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.Set;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock}; LibrarianLib
 * {@code DimWithPos}->{@link DimWithPos}; {@code breakBlock}->{@link #onRemove}; dimension compares
 * use {@link Level#dimension()} and {@code BlockPos.asLong()}.</p>
 */
public class BlockWormHole extends Block implements EntityBlock, ILightSink {

	public static HashMultimap<Color, DimWithPos> wormholes = HashMultimap.create();

	public BlockWormHole() {
		// No FACING: the wormhole accepts beams and entities from every side.
		super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1F).sound(SoundType.METAL));
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		BlockEntity tile = world.getBlockEntity(pos);
		if (tile instanceof TileWormhole wormhole) wormhole.handleBeam(beam);
		return true;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileWormhole(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.WORMHOLE.get() ? (lvl, pos, st, be) -> com.teamwizardry.refraction.api.MultipleBeamTile.tick(lvl, pos, st, (com.teamwizardry.refraction.api.MultipleBeamTile) be) : null;
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onRemove(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState newState, boolean isMoving) {
		if (!state.is(newState.getBlock())) {
			wormholes.keySet().removeIf(color -> {
				Set<DimWithPos> dimWithPosSet = wormholes.get(color);
				for (DimWithPos dimWithPos : dimWithPosSet) {
					if (dimWithPos.dim() == worldIn.dimension() && dimWithPos.pos().asLong() == pos.asLong()) {
						return true;
					}
				}
				return false;
			});
		}
		super.onRemove(state, worldIn, pos, newState, isMoving);
	}

}
