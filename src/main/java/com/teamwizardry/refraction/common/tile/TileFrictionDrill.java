package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ColorUtils;
import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.common.block.BlockBeamLight;
import com.teamwizardry.refraction.common.effect.EffectAesthetic;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code TileMod}+{@code ITickable}->{@link BlockEntity}+static {@link #tick};
 * {@code world.isAirBlock}->{@link Level#isEmptyBlock}, {@code world.destroyBlock}->
 * {@link Level#destroyBlock}, {@code BlockPos.getDistance(x,y,z)}->{@code sqrt(distSqr(...))},
 * {@code pos.offset}->{@code pos.relative}. (The drill block is currently disabled in
 * {@code ModBlocks}.)</p>
 */
public class TileFrictionDrill extends BlockEntity {

	/** Spherical radius (blocks, centred below the drill) it will grind through. */
	private static final int DIG_RADIUS = 4;

	public int ticksPassed = 50;
	@Nullable
	private Beam lastBeam;
	public boolean tick = true;

	public TileFrictionDrill(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FRICTION_DRILL.get(), pos, state);
	}

	public void handleBeam(Beam beam) {
		if (beam.getAlpha() < 127) return;
		// The drill only grinds under a yellow ("mundane"/heat) beam; any other colour is ignored.
		if (!ColorUtils.matchesIgnoringAlpha(beam.getColor(), Color.YELLOW, 12)) return;
		if (lastBeam == null) {
			lastBeam = beam;
			return;
		}

		if (lastBeam.doBeamsMatch(beam)) return;

		double angle = Math.acos(beam.slope.normalize().dot(lastBeam.slope.normalize()));
		if (Double.isNaN(angle)) angle = 0;
		angle = Math.toDegrees(angle);

		if (angle >= 5) ticksPassed = 0;
		else return;

		lastBeam = beam;
		tick = true;

		// Fixed dig radius. The 1.12 code derived it from the incoming beam's length, so lasers
		// placed close to the drill produced a radius of 0-1 and the drill silently did nothing.
		ArrayList<BlockPos> poses = new ArrayList<>();
		for (int i = -DIG_RADIUS; i <= DIG_RADIUS; i++) {
			for (int k = -DIG_RADIUS; k <= DIG_RADIUS; k++) {
				for (int j = -1; j >= -DIG_RADIUS; j--) {
					BlockPos loc = worldPosition.offset(i, j, k);
					if (loc.distSqr(worldPosition) >= (double) DIG_RADIUS * DIG_RADIUS) continue;
					if (!level.isInWorldBounds(loc) || level.isEmptyBlock(loc)) continue;
					BlockState state = level.getBlockState(loc);
					if (state.getDestroySpeed(level, loc) < 0) continue; // unbreakable (bedrock etc.)
					if (state.liquid()) continue;
					poses.add(loc);
				}
			}
		}
		if (poses.isEmpty()) return;

		// Grind nearest-first so the drill visibly eats its way outward/downward.
		poses.sort(Comparator.comparingDouble(p -> p.distSqr(worldPosition)));
		BlockPos loc = poses.get(0);
		level.destroyBlock(loc, true);

		// Grinding indicator: a harmless display beam from the drill to the block being ground.
		// It must be aesthetic (the working beam re-emitted downward would trigger machines and
		// harm entities below) and range-limited to the target — the block was just destroyed, so
		// a full-range beam would stab 128 blocks past it into the terrain and look stuck.
		Vec3 target = Vec3.atCenterOf(loc);
		Vec3 origin = Vec3.atCenterOf(worldPosition);
		beam.createSimilarBeam(origin, target.subtract(origin).normalize(),
						new EffectAesthetic().setColor(beam.getColor()))
				.setRange(origin.distanceTo(target))
				.spawn();
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileFrictionDrill tile) {
		if (tile.tick)
			if (tile.ticksPassed < 50) tile.ticksPassed++;
			else {
				tile.tick = false;
				tile.lastBeam = null;
			}
	}

	@Override
	protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("ticksPassed", ticksPassed);
		output.putBoolean("tick", tick);
		if (lastBeam != null) output.store("last_beam", net.minecraft.nbt.CompoundTag.CODEC, lastBeam.serializeNBT());
	}

	@Override
	public void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		super.loadAdditional(input);
		ticksPassed = input.getIntOr("ticksPassed", 0);
		tick = input.getBooleanOr("tick", false);
		lastBeam = input.read("last_beam", net.minecraft.nbt.CompoundTag.CODEC).map(Beam::new).orElse(null);
	}
}
