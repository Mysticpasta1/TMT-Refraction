package com.teamwizardry.refraction.common.block;

import com.teamwizardry.refraction.api.beam.Effect;
import com.teamwizardry.refraction.common.effect.EffectBurn;
import com.teamwizardry.refraction.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;

/**
 * Created by Saad on 8/16/2016.
 *
 * <p>1.20.1 port: keeps the smoke {@link #animateTick}; the 1.12 dark-spawning random tick
 * ({@code EnumCreatureType}/{@code Biome.SpawnListEntry}/reflection mob construction) is a fully
 * rewritten API in 1.20.1 ({@code NaturalSpawner}/{@code MobCategory}) and is deferred (TODO) rather
 * than ported incorrectly.</p>
 */
public class BlockDarkBridge extends BlockLightBridgeBase {

	public BlockDarkBridge(BlockBehaviour.Properties properties) {
		super(properties.mapColor(MapColor.NONE).strength(-1.0F, 3600000.0F)
				.sound(BlockSoundSets.GLASS).noOcclusion().randomTicks().noLootTable());
	}

	@SuppressWarnings("deprecation")
	@Override
	public void randomTick(@Nonnull BlockState state, @Nonnull ServerLevel world, @Nonnull BlockPos pos, @Nonnull RandomSource random) {
		// TODO(gameplay): dark-bridge hostile spawning. The 1.12 EnumCreatureType/Biome.SpawnListEntry
		//  reflection path is gone; reimplement with NaturalSpawner + MobCategory.MONSTER against the
		//  biome's mob settings when the spawning milestone lands.
	}

	@Override
	public void animateTick(@Nonnull BlockState stateIn, @Nonnull Level worldIn, @Nonnull BlockPos pos, @Nonnull RandomSource rand) {
		worldIn.addParticle(ParticleTypes.SMOKE,
				pos.getX() + rand.nextDouble(),
				pos.getY() + 1.01,
				pos.getZ() + rand.nextDouble(),
				0.0D, 0.0D, 0.0D);
	}

	@Override
	protected boolean checkEffect(Effect effect) {
		return effect instanceof EffectBurn;
	}

	@Override
	protected BlockLightBridgeBase getBridgeBlock() {
		return (BlockLightBridgeBase) ModBlocks.DARK_BRIDGE.get();
	}

	@Override
	public boolean shouldEmit(@Nonnull Level world, @Nonnull BlockPos pos) {
		return false;
	}
}
