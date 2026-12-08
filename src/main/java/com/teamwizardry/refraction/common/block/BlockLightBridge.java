package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.common.effect.EffectAttract;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;

/**
 * Created by Saad on 8/16/2016.
 *
 * <p>1.20.1 port: unbreakable, full light level; {@code setLightLevel(1f)}->{@code lightLevel(s -> 15)}.</p>
 */
public class BlockLightBridge extends BlockLightBridgeBase {

	public BlockLightBridge(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(-1.0F, 3600000.0F)
				.sound(BlockSoundSets.GLASS).noOcclusion().lightLevel(s -> 15).noLootTable());
	}

	@Override
	protected boolean checkEffect(Effect effect) {
		return effect instanceof EffectAttract;
	}

	@Override
	protected BlockLightBridgeBase getBridgeBlock() {
		return (BlockLightBridgeBase) ModBlocks.LIGHT_BRIDGE.get();
	}

	@Override
	public boolean shouldEmit(@Nonnull Level world, @Nonnull BlockPos pos) {
		return true;
	}
}
