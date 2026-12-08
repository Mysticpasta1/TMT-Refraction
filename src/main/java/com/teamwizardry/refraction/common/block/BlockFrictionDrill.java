package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.tile.TileFrictionDrill;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock}.</p>
 */
public class BlockFrictionDrill extends Block implements EntityBlock, ILightSink {

	public BlockFrictionDrill(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL));
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		BlockEntity be = world.getBlockEntity(pos);
		if (be instanceof TileFrictionDrill drill) drill.handleBeam(beam);
		return true;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileFrictionDrill(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.FRICTION_DRILL.get() ? (lvl, pos, st, be) -> TileFrictionDrill.tick(lvl, pos, st, (TileFrictionDrill) be) : null;
	}
}
