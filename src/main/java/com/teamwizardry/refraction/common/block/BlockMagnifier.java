package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.tile.TileMagnifier;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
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

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock}; render layer
 * (TRANSLUCENT) is registered client-side in {@code ClientSetup}; ticking via {@link #getTicker}.</p>
 */
public class BlockMagnifier extends Block implements EntityBlock, ILightSink {

	public BlockMagnifier(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion().randomTicks());
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		return false;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileMagnifier(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.MAGNIFIER.get() ? (lvl, pos, st, be) -> TileMagnifier.tick(lvl, pos, st, (TileMagnifier) be) : null;
	}
}
