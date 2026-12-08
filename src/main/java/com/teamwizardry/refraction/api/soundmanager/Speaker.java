package com.teamwizardry.refraction.api.soundmanager;

import com.google.common.collect.Lists;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: block/sound registry lookups go through {@link BuiltInRegistries}
 * ({@code Block.getBlockFromName}/{@code SoundEvent.REGISTRY} are gone); NBT setters/getters renamed
 * ({@code setString}->{@code putString}, {@code getTagList}->{@code getList}, etc.).</p>
 */
public class Speaker {

	public Block block;
	public List<SoundEvent> sounds = new ArrayList<>();
	public double interval = 10;
	public boolean loopOnce = false;
	public float volume = 0.5f, pitch = 1f;

	public Speaker(Block block, int interval, ArrayList<SoundEvent> sounds, float volume, float pitch, boolean loopOnce) {
		this.block = block;
		this.interval = interval;
		this.sounds = sounds;
		this.loopOnce = loopOnce;
		this.volume = volume;
		this.pitch = pitch;
	}

	Speaker() {
	}

	public CompoundTag serializeNBT() {
		CompoundTag tag = new CompoundTag();
		tag.putString("block", String.valueOf(BuiltInRegistries.BLOCK.getKey(block)));
		ListTag soundEvents = new ListTag();
		for (SoundEvent event : sounds)
			soundEvents.add(StringTag.valueOf(String.valueOf(BuiltInRegistries.SOUND_EVENT.getKey(event))));
		tag.put("soundEvents", soundEvents);
		tag.putDouble("interval", interval);
		tag.putBoolean("loopOnce", loopOnce);
		tag.putFloat("volume", volume);
		tag.putFloat("pitch", pitch);
		return tag;
	}

	public void deserializeNBT(CompoundTag nbt) {
		block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(nbt.getStringOr("block", "")));
		ListTag soundEvents = nbt.getListOrEmpty("soundEvents");
		List<SoundEvent> sounds = Lists.newArrayList();
		for (int i = 0; i < soundEvents.size(); i++)
			sounds.add(BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(soundEvents.getStringOr(i, ""))));
		this.sounds = sounds;
		interval = nbt.getDoubleOr("interval", 0.0D);
		loopOnce = nbt.getBooleanOr("loopOnce", false);
		volume = nbt.getFloatOr("volume", 0.0F);
		pitch = nbt.getFloatOr("pitch", 0.0F);
	}
}
