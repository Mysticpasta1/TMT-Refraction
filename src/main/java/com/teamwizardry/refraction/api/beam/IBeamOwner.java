package com.teamwizardry.refraction.api.beam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A machine that remembers who placed it, so the beams it fires can be attributed to a player.
 *
 * <p>Machines remember who placed them so beams can be attributed to a player. A beam fired by a
 * block has no caster entity, so the block carries the owner instead.</p>
 *
 * <p>Only the beam <em>sources</em> implement this. Mirrors and prisms do not need it: a reflected beam
 * keeps the owner of the beam it came from, via {@link Beam#createSimilarBeam}.</p>
 */
public interface IBeamOwner {

	String OWNER_TAG = "beam_owner";

	@Nullable
	UUID getBeamOwner();

	void setBeamOwner(@Nullable UUID owner);

	/** Writes the owner into the block-entity data, if there is one. */
	static void save(ValueOutput output, @Nullable UUID owner) {
		output.storeNullable(OWNER_TAG, UUIDUtil.CODEC, owner);
	}

	/** Reads the owner back out of the block-entity data. */
	@Nullable
	static UUID load(ValueInput input) {
		return input.read(OWNER_TAG, UUIDUtil.CODEC).orElse(null);
	}

	/**
	 * Records {@code placer} as the owner of the machine just placed at {@code pos}. Call from the
	 * block's {@code setPlacedBy}. Machines placed by anything other than a player (a dispenser, a
	 * command) stay unowned.
	 */
	static void stamp(Level level, BlockPos pos, @Nullable LivingEntity placer) {
		if (placer instanceof Player player && level.getBlockEntity(pos) instanceof IBeamOwner owned)
			owned.setBeamOwner(player.getUUID());
	}
}
