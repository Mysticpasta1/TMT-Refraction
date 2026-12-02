package com.teamwizardry.refraction.api.soundmanager;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import javax.annotation.Nonnull;

/**
 * 1.20.1 port: {@code WorldSavedData} became {@link SavedData} and is obtained from a level's
 * {@link net.minecraft.world.level.storage.DimensionDataStorage} via
 * {@link net.minecraft.world.level.storage.DimensionDataStorage#computeIfAbsent}. The data is stored
 * on the overworld ({@code DimensionManager.getWorld(0)} -> {@link MinecraftServer#overworld()}).
 * {@code markDirty}->{@link SavedData#setDirty()}; {@code writeToNBT}->{@link SavedData#save};
 * {@code readFromNBT}-> a static load function.
 */
public final class WorldSavedDataSound {
	private static final String SOUND = Constants.MOD_ID + "-sound";

	public static void markDirty() {
		getSaveData().setDirty();
	}

	@Nonnull
	public static SoundSavedData getSaveData() {
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		if (server == null) return new SoundSavedData();
		ServerLevel overworld = server.overworld();
		return overworld.getDataStorage().computeIfAbsent(
				new SavedData.Factory<>(SoundSavedData::new, SoundSavedData::load), SOUND);
	}

	public static class SoundSavedData extends SavedData {

		public SoundSavedData() {
		}

		public static SoundSavedData load(CompoundTag compound, net.minecraft.core.HolderLookup.Provider registries) {
			SoundSavedData data = new SoundSavedData();
			CompoundTag nodes = compound.getCompound("speakerNodes");
			for (String key : nodes.getAllKeys()) {
				SpeakerNode speaker = new SpeakerNode();
				speaker.deserializeNBT(nodes.getCompound(key));
				SoundManager.speakerNodes.add(speaker);
			}

			ListTag list = compound.getList("speakers", Tag.TAG_COMPOUND);
			for (int i = 0; i < list.size(); i++) {
				Speaker speaker = new Speaker();
				speaker.deserializeNBT(list.getCompound(i));
				SoundManager.speakers.add(speaker);
			}
			return data;
		}

		@Override
		@Nonnull
		public CompoundTag save(@Nonnull CompoundTag compound, @Nonnull net.minecraft.core.HolderLookup.Provider registries) {
			CompoundTag speakerNodesTag = new CompoundTag();
			for (SpeakerNode node : SoundManager.speakerNodes)
				speakerNodesTag.put(node.pos.asLong() + "", node.serializeNBT());
			compound.put("speakerNodes", speakerNodesTag);

			ListTag list = new ListTag();
			for (Speaker speaker : SoundManager.speakers)
				list.add(speaker.serializeNBT());
			compound.put("speakers", list);
			return compound;
		}
	}
}
