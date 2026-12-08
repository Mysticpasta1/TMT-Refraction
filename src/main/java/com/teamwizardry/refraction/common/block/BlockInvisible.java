package com.teamwizardry.refraction.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nonnull;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code getRenderType(INVISIBLE)}->{@link #getRenderShape}=={@link RenderShape#INVISIBLE};
 * {@code isCollidable() == false}->empty {@link #getCollisionShape}; the BlockItem is intentionally
 * <b>not</b> registered (this block has no item form).</p>
 */
public class BlockInvisible extends Block {

	public BlockInvisible(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).noOcclusion().noCollision());
	}

	@Nonnull
	@Override
	public RenderShape getRenderShape(@Nonnull BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Nonnull
	@Override
	public VoxelShape getCollisionShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
		return Shapes.empty();
	}
}
