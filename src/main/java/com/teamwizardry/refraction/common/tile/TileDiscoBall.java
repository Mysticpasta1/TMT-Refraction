package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}; NBT list handling uses {@link ListTag}/
 * {@link IntTag} + {@link Tag#TAG_INT}; {@code Matrix4} is the ported shim; {@code MathHelper}->{@link Mth};
 * {@code notifyBlockUpdate}->{@code sendBlockUpdated}; {@code facing.getDirectionVec()}->{@code getNormal()};
 * {@code BlockDiscoBall.FACING} is mapped to the vanilla {@link BlockStateProperties#FACING} to
 * decouple from the (not-yet-ported) block.</p>
 */
public class TileDiscoBall extends MultipleBeamTile {

	@Nonnull
	public Set<Color> colors = new HashSet<>();
	@Nonnull
	private final HashMap<Beam, Integer> beamlifes = new HashMap<>();

	@Nullable
	private Matrix4 matrix;

	public TileDiscoBall(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DISCO_BALL.get(), pos, state);
	}

	@Override
	public void load(@Nonnull CompoundTag compound) {
		super.load(compound);
		colors.clear();
		ListTag array = compound.getList("colors", Tag.TAG_INT);
		for (int i = 0; i < array.size(); i++)
			colors.add(new Color(array.getInt(i)));
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag compound) {
		super.saveAdditional(compound);
		if (!colors.isEmpty()) {
			ListTag array = new ListTag();
			for (Color color : colors) array.add(IntTag.valueOf(color.getRGB()));
			compound.put("colors", array);
		}
	}

	@Override
	public void handleBeam(Beam beam) {
		super.handleBeam(beam);
		if (level.getBestNeighborSignal(worldPosition) == 0 && !level.hasNeighborSignal(worldPosition)) return;
		if (beam.customName.equals("disco_ball_beam")) return;
		if (beamlifes.size() > 20) return;
		colors.add(beam.getColor());

		double radius = 5, rotX = ThreadLocalRandom.current().nextDouble(0, 360), rotZ = ThreadLocalRandom.current().nextDouble(0, 360);
		int x = (int) (radius * Mth.cos((float) Math.toRadians(rotX)));
		int z = (int) (radius * Mth.sin((float) Math.toRadians(rotZ)));

		Vec3 dest = new Vec3(x, ThreadLocalRandom.current().nextInt(-5, 5), z);

		BlockState state = level.getBlockState(worldPosition);
		Vec3 center = Vec3.atLowerCornerOf(worldPosition).add(0.5, 0.5, 0.5)
				.add(Vec3.atLowerCornerOf(state.getValue(BlockStateProperties.FACING).getNormal()).scale(0.2));

		Beam subBeam = beam.createSimilarBeam(center, dest)
				.setEffect(beam.effect.copy().setPotency((int) (beam.getColor().getAlpha() / ThreadLocalRandom.current().nextDouble(2, 4))))
				.setAllowedBounceTimes(ConfigValues.DISCO_BALL_BEAM_BOUNCE_LIMIT)
				.setName("disco_ball_beam");
		beamlifes.put(subBeam, 0);
		level.sendBlockUpdated(worldPosition, state, state, 3);
	}

	@Nonnull
	@Override
	public AABB getRenderBoundingBox() {
		return new AABB(getBlockPos()).inflate(256);
	}

	@Override
	public void serverTick() {
		super.serverTick();
		if (level.getBestNeighborSignal(worldPosition) == 0 && !level.hasNeighborSignal(worldPosition)) {
			return;
		}

		if (matrix == null) {
			matrix = new Matrix4();
			matrix.rotate(Math.toRadians(5), Vec3.atLowerCornerOf(level.getBlockState(worldPosition).getValue(BlockStateProperties.FACING).getOpposite().getNormal()));
		}

		List<Beam> modes = new ArrayList<>(beamlifes.keySet());
		for (Beam beam : modes) {
			if (beamlifes.get(beam) >= 20) {
				beamlifes.remove(beam);
				continue;
			}
			beamlifes.put(beam, beamlifes.get(beam) + 1);
			beam.setSlope(matrix.apply(beam.slope));
			beam.spawn();
		}

		Set<Color> temp = new HashSet<>(colors);
		Set<Color> primaryTemp = new HashSet<>();
		Beam beam = outputBeam;
		if (beam != null)
			primaryTemp.add(beam.getColor());

		boolean pass = true;
		for (Color color1 : primaryTemp) {
			boolean flag = false;
			for (Color color2 : temp) {
				if (color2.getRGB() == color1.getRGB()) {
					flag = true;
					break;
				}
			}
			if (!flag) {
				pass = false;
				break;
			}
		}
		if (!pass) {
			colors.clear();
			colors.addAll(primaryTemp);
			BlockState state = level.getBlockState(worldPosition);
			level.sendBlockUpdated(worldPosition, state, state, 3);
		}
	}
}
