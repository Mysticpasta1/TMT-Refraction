package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.tile.TileReflectionChamber;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock};
 * {@link IOpticConnectable} now returns {@link Direction}s; TESR bind moves to {@code ClientSetup};
 * ticking via the shared {@link MultipleBeamTile#tick}.</p>
 */
public class BlockReflectionChamber extends Block implements EntityBlock, IOpticConnectable, ILightSink {

	public BlockReflectionChamber(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion());
	}

	@Nonnull
	@Override
	public List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		return Arrays.asList(Direction.values());
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		BlockEntity te = world.getBlockEntity(pos);
		if (te instanceof TileReflectionChamber chamber)
			chamber.handleBeam(beam);
		return true;
	}

	@Override
	public void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		Vec3 slope = beam.slope.normalize().scale(0.5);
		beam.initLoc.subtract(slope);
		beam.finalLoc.subtract(slope);
		beam.spawn();
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileReflectionChamber(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.REF_CHAMBER.get() ? (lvl, pos, st, be) -> MultipleBeamTile.tick(lvl, pos, st, (MultipleBeamTile) be) : null;
	}
}
