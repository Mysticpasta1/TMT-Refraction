package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import com.teamwizardry.refraction.common.tile.TileProjector;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;
import java.util.List;
import javax.annotation.Nullable;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: LibrarianLib's {@code BlockModDirectional}->{@link Block}+{@link EntityBlock} with
 * the vanilla {@link EnumProperty<Direction>} {@link BlockStateProperties#FACING}. (Currently disabled in
 * {@code ModBlocks}.)</p>
 */
public class BlockProjector extends Block implements EntityBlock, ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

	public BlockProjector(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
	}

	/**
	 * The projector's function: any beam fed into it is re-emitted out of its facing as a purely
	 * aesthetic (harmless, machine-inert) display beam of the same colour — a light-show block.
	 */
	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		net.minecraft.core.Direction facing = world.getBlockState(pos).getValue(FACING);
		// Emit from the block centre along FACING (like TileLaser): the raytrace skips its origin
		// block, so starting on the face plane made it skip the projector's front neighbour instead
		// for half the facings. From the centre the beam cleanly exits the front face.
		beam.createSimilarBeam(net.minecraft.world.phys.Vec3.atCenterOf(pos), PosUtils.getVecFromFacing(facing),
				new EffectAesthetic().setColor(beam.getColor())).spawn();
		return true;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileProjector(pos, state);
	}
}
