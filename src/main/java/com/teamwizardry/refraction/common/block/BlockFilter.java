package com.teamwizardry.refraction.common.block;

import com.google.common.collect.Lists;
import com.teamwizardry.refraction.api.IOpticConnectable;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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

	public BlockFilter() {
		super(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(2F).sound(SoundType.GLASS).noOcclusion().noLootTable());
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

	/** A filter item stack carrying the given colour (colour is stored as the meta/damage value). */
	public static ItemStack stackFor(EnumFilterType type) {
		ItemStack stack = new ItemStack(ModItems.FILTER.get());
		stack.setDamageValue(type.ordinal());
		return stack;
	}

	@Nonnull
	@Override
	public List<ItemStack> getDrops(@Nonnull BlockState state, @Nonnull LootParams.Builder params) {
		return List.of(stackFor(state.getValue(TYPE)));
	}

	@Nonnull
	@Override
	public ItemStack getCloneItemStack(@Nonnull BlockState state, HitResult target, @Nonnull BlockGetter level, @Nonnull BlockPos pos, Player player) {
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
		// Order defines the meta/damage id used by the assembly recipes (applyMeta) — append only.
		WHITE(0xFFFFFF), RED(0xFF0000), GREEN(0x00FF00), BLUE(0x0000FF),
		CYAN(0x00FFFF), YELLOW(0xFFFF00), MAGENTA(0xFF00FF), PINK(0xFFAFAF),
		ORANGE(0xFFA500), LIGHT_BLUE(0x00BFFF), LIME(0x80FF00), GRAY(0x808080),
		LIGHT_GRAY(0xC0C0C0), PURPLE(0x8000FF), BROWN(0x8B4513), BLACK(0x000000);

		public final int color;
		public final float red, green, blue;

		EnumFilterType(int color) {
			this.color = color;
			red = ((color & 0xFF0000) >> 16) / 255f;
			green = ((color & 0xFF00) >> 8) / 255f;
			blue = ((color & 0xFF)) / 255f;
		}

		@Override
		@Nonnull
		public String getSerializedName() {
			return name().toLowerCase();
		}

		/** Same as the serialized name — Colorful Lighting matches state keys via toString(). */
		@Override
		@Nonnull
		public String toString() {
			return getSerializedName();
		}
	}
}
