package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.client.gui.GuiHandler;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code BlockModContainer}->{@link Block}+{@link EntityBlock}; the LibrarianLib GUI
 * ({@code playerIn.openGui}) is opened client-side through {@code ClientProxy} (the builder GUI is a
 * pure client screen, reimplemented in the client milestone).</p>
 */
public class BlockBuilder extends Block implements EntityBlock, ILightSink {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/**
	 * True while this builder is part of a fully formed 2³/3³ cube bank. Formed members render no
	 * static model at all — the bank's anchor renderer draws one builder model scaled to the whole
	 * bank instead. Maintained from {@link TileBuilder#serverTick()}.
	 */
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty FORMED =
			net.minecraft.world.level.block.state.properties.BooleanProperty.create("formed");
	/**
	 * True while this builder touches at least one other builder. Connected members render a
	 * hollow "shell" (panel faces on their exposed sides, edge trims at corners) so a row/stack of
	 * builders reads as one joined machine; a lone builder (or a bank member whose model is hidden
	 * by {@link #FORMED}) uses the full builder model instead. Maintained from
	 * {@link TileBuilder#serverTick()}.
	 */
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty CONNECTED =
			net.minecraft.world.level.block.state.properties.BooleanProperty.create("connected");
	/**
	 * Per-face "connected" flags (true when a builder occupies that neighbour). The blockstate's
	 * shell parts render a panel/edge on every face whose flag is false, so a connected bank reads
	 * as one joined machine. Maintained from {@link TileBuilder#serverTick()}.
	 */
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty NORTH = BlockStateProperties.NORTH;
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty SOUTH = BlockStateProperties.SOUTH;
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty EAST = BlockStateProperties.EAST;
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty WEST = BlockStateProperties.WEST;
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty UP = BlockStateProperties.UP;
	public static final net.minecraft.world.level.block.state.properties.BooleanProperty DOWN = BlockStateProperties.DOWN;

	public BlockBuilder(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion());
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
				.setValue(FORMED, false).setValue(CONNECTED, false)
				.setValue(NORTH, false).setValue(SOUTH, false).setValue(EAST, false)
				.setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public BlockState updateShape(@Nonnull BlockState state, @Nonnull net.minecraft.world.level.LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction dir, @Nonnull BlockPos neighborPos, @Nonnull BlockState neighborState, @Nonnull net.minecraft.util.RandomSource random) {
		// A neighbour changed: the cached group shape (bank membership/cube tier) may be stale.
		if (level.getBlockEntity(pos) instanceof TileBuilder te) te.invalidateGroupShape();
		return state;
	}

	@Nullable
	private TileBuilder getTE(Level world, BlockPos pos) {
		BlockEntity be = world.getBlockEntity(pos);
		return be instanceof TileBuilder ? (TileBuilder) be : null;
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		if (beam.isAesthetic()) return true;
		TileBuilder te = getTE(world, pos);
		if (te != null) te.handleBeam(beam);
		return true;
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@SuppressWarnings("deprecation")
	@Nonnull
	@Override
	public net.minecraft.world.InteractionResult useItemOn(@Nonnull ItemStack stack, @Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Player playerIn, @Nonnull InteractionHand hand, @Nonnull BlockHitResult hit) {
		// Sneak + use opens the blueprint editor (pure client screen); plain use opens the
		// material inventory. A full cube bank acts as one machine, so both route to the group
		// anchor: one shared blueprint and one shared (expanded) inventory.
		if (playerIn.isShiftKeyDown()) {
			if (worldIn.isClientSide()) {
				TileBuilder te = getTE(worldIn, pos);
				BlockPos target = te != null && te.groupCube() >= 2 ? te.groupAnchor() : pos;
				// Called straight (see ClientScreens): a DistExecutor lambda would pin GuiBuilder
				// into this class's constant pool and break dedicated-server loading.
				if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT)
					com.teamwizardry.refraction.client.ClientScreens.openBuilder(target);
			}
			return net.minecraft.world.InteractionResult.SUCCESS;
		}
		if (!worldIn.isClientSide() && playerIn instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
			TileBuilder te = getTE(worldIn, pos);
			if (te != null) {
				TileBuilder target = te.groupCube() >= 2 && worldIn.getBlockEntity(te.groupAnchor()) instanceof TileBuilder anchor
						? anchor : te;
				int size = target.activeInventorySize();
				serverPlayer.openMenu(new net.minecraft.world.MenuProvider() {
					@Nonnull
					@Override
					public Component getDisplayName() {
						return Component.translatable("gui.refraction.builder");
					}

					@Override
					public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, @Nonnull net.minecraft.world.entity.player.Inventory playerInv, @Nonnull Player p) {
						return new com.teamwizardry.refraction.common.container.BuilderMenu(id, playerInv, target.inventory, size);
					}
				}, buf -> buf.writeVarInt(size));
			}
		}
		return net.minecraft.world.InteractionResult.SUCCESS;
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// Horizontal directional placement: the front faces the player, the build region extends
		// out of the back face.
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, FORMED, CONNECTED, NORTH, SOUTH, EAST, WEST, UP, DOWN);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void affectNeighborsAfterRemoval(@Nonnull BlockState state, @Nonnull net.minecraft.server.level.ServerLevel worldIn, @Nonnull BlockPos pos, boolean isMoving) {
		if (true) {
			TileBuilder te = getTE(worldIn, pos);
			if (te != null) net.minecraft.world.Containers.dropContents(worldIn, pos, te.inventory);
		}
		super.affectNeighborsAfterRemoval(state, worldIn, pos, isMoving);
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileBuilder(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.BUILDER.get() ? (lvl, pos, st, be) -> com.teamwizardry.refraction.api.MultipleBeamTile.tick(lvl, pos, st, (com.teamwizardry.refraction.api.MultipleBeamTile) be) : null;
	}
}
