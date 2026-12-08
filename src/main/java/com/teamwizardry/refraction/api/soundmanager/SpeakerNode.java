package com.teamwizardry.refraction.api.soundmanager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: a dimension is a {@link ResourceKey}&lt;{@link Level}&gt; stored by its location
 * string; {@code FMLCommonHandler...getWorld(int)} is replaced by
 * {@link ServerLifecycleHooks#getCurrentServer()} + {@link MinecraftServer#getLevel}.</p>
 */
public class SpeakerNode {

	public Speaker speaker;
	public BlockPos pos;
	public Level world;
	public int queue = 0;
	public int tick = 0;
	public boolean active = false;

	public SpeakerNode(Speaker speaker, BlockPos pos, Level world) {
		this.speaker = speaker;
		this.pos = pos;
		this.world = world;
	}

	SpeakerNode() {
	}

	public CompoundTag serializeNBT() {
		CompoundTag nbt = new CompoundTag();
		nbt.put("speaker", speaker.serializeNBT());
		nbt.putLong("pos", pos.asLong());
		nbt.putString("dim", world.dimension().identifier().toString());
		nbt.putInt("queue", queue);
		nbt.putInt("tick", tick);
		nbt.putBoolean("active", active);
		return nbt;
	}

	public void deserializeNBT(CompoundTag nbt) {
		speaker = new Speaker();
		speaker.deserializeNBT(nbt.getCompoundOrEmpty("speaker"));
		pos = BlockPos.of(nbt.getLongOr("pos", 0L));
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(nbt.getStringOr("dim", "")));
		world = server == null ? null : server.getLevel(dim);
		queue = nbt.getIntOr("queue", 0);
		tick = nbt.getIntOr("tick", 0);
		active = nbt.getBooleanOr("active", false);
	}
}
