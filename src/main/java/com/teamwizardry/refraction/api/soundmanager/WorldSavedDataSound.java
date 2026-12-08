package com.teamwizardry.refraction.api.soundmanager;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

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
		return overworld.getDataStorage().computeIfAbsent(SoundSavedData.TYPE);
	}

	public static class SoundSavedData extends SavedData {

		public static final net.minecraft.world.level.saveddata.SavedDataType<SoundSavedData> TYPE =
				new net.minecraft.world.level.saveddata.SavedDataType<>(
						Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sound"),
						SoundSavedData::new,
						CompoundTag.CODEC.xmap(SoundSavedData::fromTag, SoundSavedData::toTag),
						net.minecraft.util.datafix.DataFixTypes.LEVEL);

		public SoundSavedData() {
		}

		private static SoundSavedData fromTag(CompoundTag compound) {
			SoundSavedData data = new SoundSavedData();
			CompoundTag nodes = compound.getCompoundOrEmpty("speakerNodes");
			for (String key : nodes.keySet()) {
				SpeakerNode speaker = new SpeakerNode();
				speaker.deserializeNBT(nodes.getCompoundOrEmpty(key));
				SoundManager.speakerNodes.add(speaker);
			}

			ListTag list = compound.getListOrEmpty("speakers");
			for (int i = 0; i < list.size(); i++) {
				Speaker speaker = new Speaker();
				speaker.deserializeNBT(list.getCompoundOrEmpty(i));
				SoundManager.speakers.add(speaker);
			}
			return data;
		}

		private static CompoundTag toTag(SoundSavedData data) {
			CompoundTag compound = new CompoundTag();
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
