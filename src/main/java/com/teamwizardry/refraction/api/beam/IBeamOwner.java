package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A machine that remembers who placed it, so the beams it fires can be attributed to a player.
 *
 * <p>Claim protection (see {@code FTBChunksIntegration}) asks a beam whose it is before letting it
 * cross into a claimed chunk. A beam fired by a block has no caster entity, so the block has to carry
 * the owner instead.</p>
 *
 * <p>Only the beam <em>sources</em> implement this. Mirrors and prisms do not need it: a reflected beam
 * keeps the owner of the beam it came from, via {@link Beam#createSimilarBeam}.</p>
 */
public interface IBeamOwner {

	String OWNER_TAG = "beam_owner";

	@Nullable
	UUID getBeamOwner();

	void setBeamOwner(@Nullable UUID owner);

	/** Writes the owner into {@code tag}, if there is one. Call from {@code saveAdditional}. */
	static void save(CompoundTag tag, @Nullable UUID owner) {
		if (owner != null) tag.putUUID(OWNER_TAG, owner);
	}

	/** Reads the owner back out of {@code tag}. Call from {@code load}. */
	@Nullable
	static UUID load(CompoundTag tag) {
		return tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
	}

	/**
	 * Records {@code placer} as the owner of the machine just placed at {@code pos}. Call from the
	 * block's {@code setPlacedBy}. Machines placed by anything other than a player (a dispenser, a
	 * Create contraption redeploying itself) stay unowned and fall back to positional ownership.
	 */
	static void stamp(Level level, BlockPos pos, @Nullable LivingEntity placer) {
		if (placer instanceof Player player && level.getBlockEntity(pos) instanceof IBeamOwner owned)
			owned.setBeamOwner(player.getUUID());
	}
}
