package com.teamwizardry.refraction.api;

import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Base class for a block-entity that merges multiple incoming beams into one output beam.
 *
 * <p>1.20.1 port: extends {@link BlockEntity} instead of LibrarianLib's {@code TileMod}. The
 * {@code writeCustomNBT}/{@code readCustomNBT} pair becomes {@link #saveAdditional}/{@link #load};
 * LibrarianLib's automatic client sync is replaced by {@link #getUpdateTag()}/{@link #getUpdatePacket()}.
 * The {@code ITickable#update()} loop is now {@link #serverTick()}, dispatched by the owning block's
 * ticker through {@link #tick}. Subclasses override {@link #serverTick()} and must call
 * {@code super.serverTick()} (as they previously called {@code super.update()}).</p>
 */
public abstract class MultipleBeamTile extends BlockEntity {

	@Nonnull
	public HashMap<Beam, Integer> inputBeams = new HashMap<>();

	@Nullable
	public Beam outputBeam;

	protected MultipleBeamTile(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	protected void saveAdditional(@Nonnull CompoundTag cmp, net.minecraft.core.HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);
		if (outputBeam != null)
			cmp.put("output", outputBeam.serializeNBT());

		cmp.remove("inputs");
		if (!inputBeams.isEmpty()) {
			ListTag list = new ListTag();
			for (Beam beam : inputBeams.keySet()) list.add(beam.serializeNBT());
			cmp.put("inputs", list);
		}
	}

	@Override
	public void loadAdditional(@Nonnull CompoundTag cmp, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);
		if (cmp.contains("output"))
			outputBeam = new Beam(cmp.getCompound("output"));

		if (cmp.contains("inputs")) {
			ListTag list = cmp.getList("inputs", Tag.TAG_COMPOUND);
			for (int i = 0; i < list.size(); i++) {
				inputBeams.put(new Beam(list.getCompound(i)), 5);
			}
		}
	}

	@Nonnull
	@Override
	public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		saveAdditional(tag, registries);
		return tag;
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	public void handleBeam(Beam beam) {
		boolean flag = false;
		HashMap<Beam, Integer> temp = new HashMap<>(inputBeams);
		for (Beam check : temp.keySet())
			if (check.doBeamsMatch(beam)) {
				flag = true;
				inputBeams.put(check, 5);
				setChanged();
			}
		if (!flag) {
			inputBeams.put(beam, 5);
			setChanged();
		}
	}

	/**
	 * Pushes the tile's current state to tracking clients (via {@link #getUpdatePacket()}).
	 * {@link #setChanged()} alone only flags the tile for saving; renderers read the client-side
	 * copy, which never updates without this (LibrarianLib auto-synced {@code @Save} fields in 1.12).
	 */
	public void sync() {
		if (level != null && !level.isClientSide) {
			BlockState state = getBlockState();
			level.sendBlockUpdated(worldPosition, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
	}

	/** Ticker entry point; the owning block registers this via {@code EntityBlock#getTicker}. */
	public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, MultipleBeamTile be) {
		be.serverTick();
	}

	/** Per-tick logic (was {@code ITickable#update()}). Subclasses must call {@code super.serverTick()}. */
	public void serverTick() {
		if (inputBeams.isEmpty()) {
			if (outputBeam != null) {
				outputBeam = null;
				setChanged();
			}
			return;
		} else {
			HashMap<Beam, Integer> temp = new HashMap<>(inputBeams);
			boolean update = false;
			for (Beam check : temp.keySet()) {
				int count = temp.get(check);
				if (count > 0) inputBeams.put(check, count - 1);
				else inputBeams.remove(check);
				update = true;
			}
			if (update) setChanged();
		}

		List<Vec3> angles = new ArrayList<>(inputBeams.keySet().stream().map(beam -> beam.slope).toList());
		Vec3 outputDir = RotationHelper.averageDirection(angles);

		int red = 0, green = 0, blue = 0, alpha = 0;

		for (Beam beam : inputBeams.keySet()) {
			Color color = beam.getColor();

			double colorCount = 0;
			if (color.getRed() > 0) colorCount++;
			if (color.getGreen() > 0) colorCount++;
			if (color.getBlue() > 0) colorCount++;
			if (colorCount <= 0) continue;

			red += color.getRed() * color.getAlpha() / 255F / colorCount;
			green += color.getGreen() * color.getAlpha() / 255F / colorCount;
			blue += color.getBlue() * color.getAlpha() / 255F / colorCount;
			alpha += color.getAlpha();
		}

		if (!inputBeams.isEmpty()) {
			red = Math.min(red / inputBeams.size(), 255);
			green = Math.min(green / inputBeams.size(), 255);
			blue = Math.min(blue / inputBeams.size(), 255);
		}

		float[] hsbvals = Color.RGBtoHSB(red, green, blue, null);
		Color color = new Color(Color.HSBtoRGB(hsbvals[0], hsbvals[1], 1));

		color = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(alpha, 255));

		Beam beam = new Beam(level, new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5), outputDir, EffectTracker.getEffect(color));

		if (outputBeam == null || !beam.doBeamsMatch(outputBeam)) {
			outputBeam = beam;
			setChanged();
		}
	}
}
