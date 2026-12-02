package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.DimWithPos;
import com.teamwizardry.refraction.common.block.BlockAXYZ;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Stores the AXYZ's bound wormhole mouth so the binding survives being carried by a Create
 * contraption.
 *
 * <p>Create 6.0 (the 1.20.1 line) does not expose a public assembly/disassembly event, so we cannot
 * hook "block captured / block placed back". Instead we rely on what Create <em>does</em> do: when a
 * contraption assembles it captures each block's {@link BlockEntity} (with its NBT) and, when it
 * disassembles, restores the block and calls {@code BlockEntity#load(tag)} on the new position
 * (see {@code Contraption#addBlocksToWorld}). Persisting the partner here means the
 * AXYZ&#8594;wormhole link is carried through the move automatically and re-registered at the AXYZ's
 * new position on {@link #load}. The old key is dropped by {@link BlockAXYZ#onRemove} during the
 * capture, so the binding simply follows the block.</p>
 */
public class TileAXYZ extends BlockEntity {

	@Nullable
	private DimWithPos partner = null;

	public TileAXYZ(BlockPos pos, BlockState state) {
		super(ModBlockEntities.AXYZ.get(), pos, state);
	}

	public void setPartner(@Nullable DimWithPos partner) {
		this.partner = partner;
		registerIfBound();
		setChanged();
	}

	@Nullable
	public DimWithPos getPartner() {
		return partner;
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (partner != null) tag.putString("partner", partner.toString());
	}

	@Override
	public void loadAdditional(@Nonnull CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		partner = tag.contains("partner") ? DimWithPos.fromString(tag.getString("partner")) : null;
		registerIfBound();
	}

	private void registerIfBound() {
		if (partner == null || level == null || level.isClientSide) return;
		BlockAXYZ block = com.teamwizardry.refraction.init.ModBlocks.AXYZ.get();
		block.mappedPositions.put(new DimWithPos(level, worldPosition), partner);
		block.save(level);
	}
}
