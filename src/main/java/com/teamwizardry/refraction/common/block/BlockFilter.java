package com.teamwizardry.refraction.common.block;

import com.google.common.collect.Lists;
import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.ItemData;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: {@code BlockMod}+metadata VARIANTS -> single {@link Block} with an
 * {@link EnumProperty} colour ({@code TYPE}); the block/item colour handlers ({@code IBlockColorProvider})
 * are registered client-side via {@code RegisterColorHandlersEvent} (see {@code ClientSetup}), using
 * {@link EnumFilterType#color}. {@code getBoundingBox}->{@link #getShape}.</p>
 */
public class BlockFilter extends Block implements ILightSink, IOpticConnectable {

	public static final EnumProperty<EnumFilterType> TYPE = EnumProperty.create("color", EnumFilterType.class);

	private static final VoxelShape SHAPE = box(4, 4, 4, 12, 12, 12);

	public BlockFilter(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(2F).sound(BlockSoundSets.GLASS).noOcclusion().noLootTable());
		registerDefaultState(defaultBlockState().setValue(TYPE, EnumFilterType.WHITE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(TYPE);
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return SHAPE;
	}

	/** A filter item stack carrying the given colour in the {@code FilterColor} custom-data key. */
	public static ItemStack stackFor(EnumFilterType type) {
		ItemStack stack = new ItemStack(ModItems.FILTER.get());
		ItemData.putInt(stack, FILTER_COLOR_TAG, type.ordinal());
		return stack;
	}

	/** Custom-data key holding the filter's {@link EnumFilterType} ordinal. */
	public static final String FILTER_COLOR_TAG = "FilterColor";

	@Nonnull
	@Override
	public List<ItemStack> getDrops(@Nonnull BlockState state, @Nonnull LootParams.Builder params) {
		return List.of(stackFor(state.getValue(TYPE)));
	}

	@Nonnull
	@Override
	public ItemStack getCloneItemStack(@Nonnull net.minecraft.world.level.LevelReader level, @Nonnull BlockPos pos, @Nonnull BlockState state, boolean includeData) {
		return stackFor(state.getValue(TYPE));
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		BlockState state = world.getBlockState(pos);
		EnumFilterType type = state.getValue(TYPE);
		Color color = new Color(type.red, type.green, type.blue, beam.getColor().getAlpha() / 255f);
		beam.createSimilarBeam(beam.finalLoc, beam.slope, EffectTracker.getEffect(color)).spawn();
		return true;
	}

	@Nonnull
	@Override
	public List<Direction> getAvailableFacings(@Nonnull BlockState state, @Nonnull BlockGetter source, @Nonnull BlockPos pos, @Nonnull Direction facing) {
		return Lists.newArrayList(Direction.values());
	}

	@Override
	public void handleFiberBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		BlockState state = world.getBlockState(pos);
		beam.createSimilarBeam(beam.finalLoc, beam.slope, EffectTracker.getEffect(new Color(state.getValue(TYPE).color))).spawn();
	}

	public enum EnumFilterType implements StringRepresentable {
		// Order defines the FilterColor id used by the assembly recipes — append only.
		// Each constant maps to the normal Minecraft dye of the same name, so one filter exists
		// for every vanilla dye colour while old damage ids keep working.
		WHITE(DyeColor.WHITE), RED(DyeColor.RED), GREEN(DyeColor.GREEN), BLUE(DyeColor.BLUE),
		CYAN(DyeColor.CYAN), YELLOW(DyeColor.YELLOW), MAGENTA(DyeColor.MAGENTA), PINK(DyeColor.PINK),
		ORANGE(DyeColor.ORANGE), LIGHT_BLUE(DyeColor.LIGHT_BLUE), LIME(DyeColor.LIME), GRAY(DyeColor.GRAY),
		LIGHT_GRAY(DyeColor.LIGHT_GRAY), PURPLE(DyeColor.PURPLE), BROWN(DyeColor.BROWN), BLACK(DyeColor.BLACK);

		private final DyeColor dyeColor;
		public final int color;
		public final float red, green, blue;

		EnumFilterType(DyeColor dyeColor) {
			this.dyeColor = dyeColor;
			// Drop the opaque alpha byte; the renderer adds 0xFF where it needs it.
			this.color = com.teamwizardry.refraction.api.Utils.getColorFromDyeEnum(dyeColor).getRGB() & 0xFFFFFF;
			red = ((color & 0xFF0000) >> 16) / 255f;
			green = ((color & 0xFF00) >> 8) / 255f;
			blue = ((color & 0xFF)) / 255f;
		}

		public DyeColor getDyeColor() {
			return dyeColor;
		}

		@Override
		@Nonnull
		public String getSerializedName() {
			return name().toLowerCase();
		}

		/** Keep the serialized name stable for existing worlds and recipe data. */
		@Override
		@Nonnull
		public String toString() {
			return getSerializedName();
		}
	}
}
