package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.beam.BeamLightTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;

/**
 * Invisible, collision-less light source placed along active beam paths by
 * {@link BeamLightTracker}. Unlike vanilla {@code minecraft:light} it is <b>self-expiring</b>:
 * every placement/refresh schedules a block tick (persisted with the chunk), and the tick removes
 * the block unless the tracker still considers the position "fresh" (i.e. a beam re-lit it this
 * cycle). Because scheduled ticks are saved and loaded with the chunk, a crash mid-beam leaves the
 * saved block together with its pending tick, and the tick removes it right after the world loads —
 * the tracker's in-memory state being gone just means nothing is fresh. Random ticks act as a
 * last-resort sweep in case a scheduled tick is ever lost.
 */
public class BlockBeamLight extends Block {

	public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;
	/**
	 * Quantized beam colour. Vanilla lighting ignores it, but the Colorful Lighting mod reads it
	 * through {@code assets/refraction/light/emitters.json} per-state entries, so red beams cast
	 * red light when that mod is installed.
	 */
	public static final net.minecraft.world.level.block.state.properties.EnumProperty<Tint> COLOR =
			net.minecraft.world.level.block.state.properties.EnumProperty.create("color", Tint.class);

	/** Cadence of the self-check tick; also the upper bound on how long an orphan can linger. */
	public static final int CHECK_INTERVAL = 5;

	/**
	 * When Colorful Lighting is installed it provides ALL of the beam's light (per-state coloured
	 * emitters with explicit brightness in {@code light/emitters.json}), so the block must emit no
	 * vanilla light — otherwise white block-light washes out the colour. Without the mod, vanilla
	 * light from LEVEL is the fallback. Lazy: resolved on first light query, after mod discovery.
	 */
	private static Boolean colorfulLightingLoaded;

	/**
	 * Whether the Colorful Lighting mod is present. Public because {@link BeamLightTracker} spaces its
	 * emitters more sparsely when it is — Colorful Lighting propagates and blends coloured light between
	 * sources, so the path needs far fewer light blocks than vanilla's per-block placement.
	 */
	public static boolean hasColorfulLighting() {
		if (colorfulLightingLoaded == null)
			colorfulLightingLoaded = net.minecraftforge.fml.ModList.get() != null
					&& net.minecraftforge.fml.ModList.get().isLoaded("colorful_lighting");
		return colorfulLightingLoaded;
	}

	public BlockBeamLight() {
		super(BlockBehaviour.Properties.of()
				.noCollission()
				.noOcclusion()
				.replaceable()
				.noLootTable()
				.randomTicks()
				.lightLevel(state -> hasColorfulLighting() ? 0 : state.getValue(LEVEL)));
		registerDefaultState(stateDefinition.any().setValue(LEVEL, 15).setValue(COLOR, Tint.WHITE));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LEVEL, COLOR);
	}

	/** Canonical light tints; hex values must stay in sync with {@code light/emitters.json}. */
	public enum Tint implements net.minecraft.util.StringRepresentable {
		WHITE("white", 0xFFFFFF),
		RED("red", 0xFF3020),
		ORANGE("orange", 0xFF9020),
		YELLOW("yellow", 0xFFE840),
		GREEN("green", 0x30FF40),
		CYAN("cyan", 0x30FFE8),
		BLUE("blue", 0x4060FF),
		PURPLE("purple", 0x9040FF),
		MAGENTA("magenta", 0xFF40FF),
		PINK("pink", 0xFF80B0);

		private final String name;
		public final int rgb;

		Tint(String name, int rgb) {
			this.name = name;
			this.rgb = rgb;
		}

		@Nonnull
		@Override
		public String getSerializedName() {
			return name;
		}

		/**
		 * Must match the serialized name: the Colorful Lighting mod resolves per-state config keys
		 * ("color=red") via {@code getValue(property).toString()}, so the default enum toString
		 * ("RED") would silently never match and every beam light would fall back to white.
		 */
		@Nonnull
		@Override
		public String toString() {
			return name;
		}

		/** Nearest tint to an arbitrary beam colour, compared at equal brightness. */
		public static Tint nearest(java.awt.Color color) {
			int max = Math.max(1, Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue())));
			// Normalise so dim beams compare by hue, not brightness (brightness is LEVEL's job).
			double r = color.getRed() * 255.0 / max;
			double g = color.getGreen() * 255.0 / max;
			double b = color.getBlue() * 255.0 / max;

			Tint best = WHITE;
			double bestDist = Double.MAX_VALUE;
			for (Tint tint : values()) {
				double dr = r - ((tint.rgb >> 16) & 0xFF);
				double dg = g - ((tint.rgb >> 8) & 0xFF);
				double db = b - (tint.rgb & 0xFF);
				double dist = dr * dr + dg * dg + db * db;
				if (dist < bestDist) {
					bestDist = dist;
					best = tint;
				}
			}
			return best;
		}
	}

	@Nonnull
	@Override
	public RenderShape getRenderShape(@Nonnull BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Nonnull
	@Override
	public VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return Shapes.empty();
	}

	@Override
	public void onPlace(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState oldState, boolean isMoving) {
		if (!level.isClientSide)
			level.scheduleTick(pos, this, CHECK_INTERVAL);
	}

	@Override
	public void tick(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull RandomSource random) {
		if (BeamLightTracker.isFresh(level, pos))
			level.scheduleTick(pos, this, CHECK_INTERVAL);
		else
			expire(level, pos);
	}

	@Override
	public void randomTick(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos, @Nonnull RandomSource random) {
		// Safety net: if the scheduled tick was ever lost, expire on the next random tick.
		if (!BeamLightTracker.isFresh(level, pos))
			expire(level, pos);
	}

	/**
	 * Removes the light with {@link BeamLightTracker#LIGHT_FLAGS} rather than the default
	 * {@code removeBlock}, which would run neighbour and shape updates on all six sides. This block has
	 * no collision, shape or redstone behaviour, so those updates do nothing but cost — and under
	 * Colorful Lighting a moving beam removes hundreds of these per second.
	 */
	private static void expire(ServerLevel level, BlockPos pos) {
		level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), BeamLightTracker.LIGHT_FLAGS);
	}
}
