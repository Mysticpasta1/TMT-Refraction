package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.IPrecision;
import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import com.teamwizardry.refraction.api.math.Matrix4;
import com.teamwizardry.refraction.api.raytrace.ILaserTrace;
import com.teamwizardry.refraction.common.tile.TileSplitter;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: mirrors {@link BlockMirror} (see it for the shared {@code EntityBlock} + custom
 * laser-raytrace idiom). Splits an incoming beam.</p>
 */
public class BlockSplitter extends Block implements EntityBlock, ILaserTrace, IPrecision, ILightSink {

	public BlockSplitter(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL).noOcclusion().randomTicks());
	}

	@Nullable
	private TileSplitter getTE(Level world, BlockPos pos) {
		BlockEntity be = world.getBlockEntity(pos);
		return be instanceof TileSplitter ? (TileSplitter) be : null;
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		TileSplitter te = getTE(world, pos);
		if (te != null) te.handle(beam);
		return true;
	}

	@Override
	public float getRotX(Level worldIn, BlockPos pos) {
		TileSplitter te = getTE(worldIn, pos);
		return te == null ? 0 : te.getRotX();
	}

	@Override
	public void setRotX(Level worldIn, BlockPos pos, float x) {
		TileSplitter te = getTE(worldIn, pos);
		if (te != null) te.setRotX(x);
	}

	@Override
	public float getRotY(Level worldIn, BlockPos pos) {
		TileSplitter te = getTE(worldIn, pos);
		return te == null ? 0 : te.getRotY();
	}

	@Override
	public void setRotY(Level worldIn, BlockPos pos, float y) {
		TileSplitter te = getTE(worldIn, pos);
		if (te != null) te.setRotY(y);
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void neighborChanged(@Nonnull BlockState state, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Block blockIn, @Nullable net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
		TileSplitter splitter = getTE(worldIn, pos);
		if (splitter == null) return;

		if (splitter.isPowered()) {
			if (!worldIn.hasNeighborSignal(pos) || worldIn.getBestNeighborSignal(pos) == 0) {
				splitter.setPowered(false);
			}
		} else {
			if (worldIn.hasNeighborSignal(pos) || worldIn.getBestNeighborSignal(pos) > 0)
				splitter.setPowered(true);
		}
	}

	@SuppressWarnings("deprecation")
	@Override
	public void randomTick(@Nonnull BlockState state, @Nonnull ServerLevel worldIn, @Nonnull BlockPos pos, @Nonnull RandomSource rand) {
		TileSplitter splitter = getTE(worldIn, pos);
		if (splitter == null) return;
		if (splitter.isPowered() && !worldIn.hasNeighborSignal(pos)) {
			splitter.setPowered(false);
		}
	}

	@SuppressWarnings("deprecation")
	@Nullable
	@Override
	public BlockHitResult collisionRayTraceLaser(@Nonnull BlockState blockState, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull Vec3 startRaw, @Nonnull Vec3 endRaw) {
		double pixels = 1.0 / 16.0;

		AABB aabb = new AABB(pixels, 0, pixels, 1 - pixels, pixels, 1 - pixels).move(-0.5, -pixels / 2, -0.5);

		BlockHitResult superResult = blockState.getCollisionShape(worldIn, pos).clip(startRaw, endRaw, pos);

		TileSplitter tile = getTE(worldIn, pos);
		if (tile == null) return null;
		Vec3 start = startRaw.subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(0.5, 0.5, 0.5);
		Vec3 end = endRaw.subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(0.5, 0.5, 0.5);

		Matrix4 matrix = new Matrix4();
		matrix.rotate(-Math.toRadians(tile.getRotX()), new Vec3(1, 0, 0));
		matrix.rotate(-Math.toRadians(tile.getRotY()), new Vec3(0, 1, 0));

		Matrix4 inverse = new Matrix4();
		inverse.rotate(Math.toRadians(tile.getRotY()), new Vec3(0, 1, 0));
		inverse.rotate(Math.toRadians(tile.getRotX()), new Vec3(1, 0, 0));

		start = matrix.apply(start);
		end = matrix.apply(end);
		Optional<Vec3> result = aabb.clip(start, end);
		if (result.isEmpty()) return null;

		Vec3 a = inverse.apply(result.get()).add(0.5, 0.5, 0.5);

		Direction side = superResult == null ? Direction.UP : superResult.getDirection();
		return new BlockHitResult(a.add(Vec3.atLowerCornerOf(pos)), side, pos, false);
	}

	@Override
	public void setPlacedBy(@Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity placer, @Nonnull ItemStack stack) {
		TileSplitter mirror = getTE(worldIn, pos);
		if (mirror == null || placer == null) return;

		Vec3 look = placer.getViewVector(1.0F);
		Direction facing = Direction.getApproximateNearest((float) look.x, (float) look.y, (float) look.z);
		float x = 0, y = 0;

		float yRot = facing.toYRot();
		if (yRot == 0) {
			x = 90;
			y = 0;
		} else if (yRot == 90) {
			x = 270;
			y = 90;
		} else if (yRot == 270) {
			x = -90;
			y = 270;
		} else if (yRot == 180) {
			x = 90;
			y = 180;
		}
		mirror.rotXPowered = x;
		mirror.rotYPowered = y;
		mirror.rotXUnpowered = x;
		mirror.rotYUnpowered = y;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
		return new TileSplitter(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
		return type == ModBlockEntities.SPLITTER.get() ? (lvl, pos, st, be) -> TileSplitter.tick(lvl, pos, st, (TileSplitter) be) : null;
	}
}
