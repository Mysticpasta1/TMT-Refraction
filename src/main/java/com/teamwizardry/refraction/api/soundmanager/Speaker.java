package com.teamwizardry.refraction.api.soundmanager;

import com.google.common.collect.Lists;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: block/sound registry lookups go through {@link ForgeRegistries}
 * ({@code Block.getBlockFromName}/{@code SoundEvent.REGISTRY} are gone); NBT setters/getters renamed
 * ({@code setString}->{@code putString}, {@code getTagList}->{@code getList}, etc.).</p>
 */
public class Speaker implements INBTSerializable<CompoundTag> {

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

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag tag = new CompoundTag();
		tag.putString("block", String.valueOf(ForgeRegistries.BLOCKS.getKey(block)));
		ListTag soundEvents = new ListTag();
		for (SoundEvent event : sounds)
			soundEvents.add(StringTag.valueOf(String.valueOf(ForgeRegistries.SOUND_EVENTS.getKey(event))));
		tag.put("soundEvents", soundEvents);
		tag.putDouble("interval", interval);
		tag.putBoolean("loopOnce", loopOnce);
		tag.putFloat("volume", volume);
		tag.putFloat("pitch", pitch);
		return tag;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(nbt.getString("block")));
		ListTag soundEvents = nbt.getList("soundEvents", Tag.TAG_STRING);
		List<SoundEvent> sounds = Lists.newArrayList();
		for (int i = 0; i < soundEvents.size(); i++)
			sounds.add(ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(soundEvents.getString(i))));
		this.sounds = sounds;
		interval = nbt.getDouble("interval");
		loopOnce = nbt.getBoolean("loopOnce");
		volume = nbt.getFloat("volume");
		pitch = nbt.getFloat("pitch");
	}
}
