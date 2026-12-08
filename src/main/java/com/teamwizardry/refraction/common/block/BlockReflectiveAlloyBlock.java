package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.RefractionTooltips;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.ILightSink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Created by Saad on 10/16/2016.
 *
 * <p>1.20.1 port: {@code BlockMod}->{@link Block}; {@code addInformation}->{@link #appendHoverText}
 * (via {@link RefractionTooltips}); {@code isBeaconBase}->Forge ; {@code EnumFacing}
 * ->{@link Direction}, {@code Vec3d}->{@link Vec3}. The old screwdriver tool-class hook is dropped
 * (tool classes were removed in favour of tags).</p>
 */
public class BlockReflectiveAlloyBlock extends Block implements ILightSink {

	public BlockReflectiveAlloyBlock(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.METAL).strength(1F).sound(BlockSoundSets.METAL));
	}
	public void appendHoverText(@Nonnull ItemStack stack, @Nonnull Item.TooltipContext context, @Nonnull List<Component> tooltip, @Nonnull TooltipFlag flag) {
		RefractionTooltips.simpleName(this, tooltip);
	}

	@Override
	public boolean handleBeam(@Nonnull Level world, @Nonnull BlockPos pos, @Nonnull Beam beam) {
		Direction facing = Utils.getCollisionSide(beam.trace);
		if (facing == null) return true;

		Vec3 incomingDir = beam.slope;
		Vec3 outgoingDir;
		Vec3 outgoingLoc = beam.finalLoc;
		switch (facing) {
			case UP:
				outgoingDir = new Vec3(incomingDir.x, Math.abs(incomingDir.y), incomingDir.z);
				outgoingLoc = outgoingLoc.subtract(0, 0.001, 0);
				break;
			case DOWN:
				outgoingDir = new Vec3(incomingDir.x, -Math.abs(incomingDir.y), incomingDir.z);
				break;
			case NORTH:
				outgoingDir = new Vec3(incomingDir.x, incomingDir.y, -Math.abs(incomingDir.z));
				break;
			case SOUTH:
				outgoingDir = new Vec3(incomingDir.x, incomingDir.y, Math.abs(incomingDir.z));
				outgoingLoc = outgoingLoc.subtract(0, 0, 0.001);
				break;
			case EAST:
				outgoingDir = new Vec3(Math.abs(incomingDir.x), incomingDir.y, incomingDir.z);
				outgoingLoc = outgoingLoc.subtract(0.001, 0, 0);
				break;
			case WEST:
				outgoingDir = new Vec3(-Math.abs(incomingDir.x), incomingDir.y, incomingDir.z);
				break;
			default:
				outgoingDir = incomingDir;
		}
		beam.createSimilarBeam(outgoingLoc, outgoingDir, beam.effect.copy().setPotency((int) (beam.getAlpha() / 1.05))).spawn();
		return true;
	}

	// 1.20.1: "beacon base" is no longer a block method — add this block to the
	// `minecraft:beacon_base_blocks` block tag via datapack (data/minecraft/tags/blocks/) instead.
}
