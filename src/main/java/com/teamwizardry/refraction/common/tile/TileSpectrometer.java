package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.awt.Color;

/**
 * Created by Saad on 9/11/2016.
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}; {@code @Save Color} is persisted as
 * its packed ARGB int; {@code world.isRemote}->{@code level.isClientSide},
 * {@code markDirty()}->{@code setChanged()}.</p>
 */
public class TileSpectrometer extends MultipleBeamTile {

	public Color currentColor = new Color(0, 0, 0, 0);
	public int alpha = 0;

	public TileSpectrometer(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SPECTROMETER.get(), pos, state);
	}

	@Override
	public void serverTick() {
		super.serverTick();

		if (level.isClientSide) return;
		if (outputBeam == null && !Utils.doColorsMatch(currentColor, new Color(0, 0, 0, 0))) {
			currentColor = Utils.mixColors(currentColor, new Color(0, 0, 0, 0), 0.9);
			alpha = currentColor.getAlpha();
			setChanged();
			sync();
			return;
		}

		if (outputBeam != null && !Utils.doColorsMatch(currentColor, outputBeam.getColor())) {
			currentColor = Utils.mixColors(currentColor, outputBeam.getColor(), 0.9);
			alpha = currentColor.getAlpha();
			setChanged();
			sync();
		}
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("currentColor", currentColor.getRGB());
		tag.putInt("alpha", alpha);
	}

	@Override
	public void loadAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		if (tag.contains("currentColor")) currentColor = new Color(tag.getInt("currentColor"), true);
		alpha = tag.getInt("alpha");
	}
}
