package com.teamwizardry.refraction.api.soundmanager;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: {@code World}->{@link Level}, {@code IBlockState}->{@link BlockState},
 * {@code SoundCategory}->{@link SoundSource}, {@code WorldTickEvent}->{@link LevelTickEvent},
 * {@code WorldEvent.Load}->{@link LevelEvent.Load}, {@code BlockEvent} moved to
 * {@code net.neoforged.neoforge.event.level}, dimension comparison via {@link Level#dimension()}.</p>
 */
public class SoundManager {

	public static SoundManager INSTANCE = new SoundManager();
	public static int soundRange = 15;

	public static Set<Speaker> speakers = new HashSet<>();
	public static Set<SpeakerNode> speakerNodes = new HashSet<>();

	private SoundManager() {
		NeoForge.EVENT_BUS.register(this);
	}

	/**
	 * If the block you want is usually placed by world.setBlockstate rather than a player, then use this when the
	 * block is added to the world in your block class.
	 *
	 * @param world The world obj the block is spawned in.
	 * @param pos   The blockpos the block spawned in.
	 * @param block The Block class
	 */
	public void addSpeakerNode(Level world, BlockPos pos, Block block) {
		for (Speaker speaker : speakers) {
			if (speaker.block == block) {

				boolean match = true;
				for (SpeakerNode node : speakerNodes) {
					if (node.pos.equals(pos) && node.world.dimension() == world.dimension())
						match = false;
				}
				if (match) addSpeakerNode(speaker, world, pos);
			}
		}
	}

	public void addSpeakerNode(Speaker speaker, Level world, BlockPos pos) {
		speakerNodes.add(new SpeakerNode(speaker, pos.immutable(), world));
		WorldSavedDataSound.markDirty();
	}

	public void addSpeaker(Block block, int interval, ArrayList<SoundEvent> sounds, float volume, float pitch, boolean loopOnce) {
		for (Speaker speaker : speakers) if (speaker.block == block) return;
		speakers.add(new Speaker(block, interval, sounds, volume, pitch, loopOnce));
		WorldSavedDataSound.markDirty();
	}

	@SubscribeEvent
	public void tick(LevelTickEvent.Post event) {
		speakerNodes.removeIf(node -> {
			if (node.world == null) return false;
			BlockState state = node.world.getBlockState(node.pos);
			if (event.getLevel().dimension() != node.world.dimension()) return false;
			if (state.getBlock() == node.speaker.block) {

				boolean shouldEmit = shouldEmit(node.world, node.pos);
				if (shouldEmit && !node.active) {
					SpeakerNode activeNode = searchForActiveNode(node.world, node.speaker.block, node.pos);
					if (activeNode == null) {
						node.active = true;
						WorldSavedDataSound.markDirty();
					}
				} else if (!shouldEmit && node.active) {
					node.active = false;
					activateNearbyNode(node.world, node.speaker.block, node.pos);
					WorldSavedDataSound.markDirty();
				}

				if (node.active) {
					if (node.tick >= node.speaker.interval) {
						node.tick = 0;
						WorldSavedDataSound.markDirty();

						node.world.playSound(null, node.pos, node.speaker.sounds.get(node.queue), SoundSource.BLOCKS, node.speaker.volume, node.speaker.pitch);

						if (node.queue >= node.speaker.sounds.size() - 1) {
							if (!node.speaker.loopOnce) {
								node.queue = 0;
								WorldSavedDataSound.markDirty();
							} else return true;
						} else {
							node.queue++;
							WorldSavedDataSound.markDirty();
						}
					} else {
						node.tick++;
						WorldSavedDataSound.markDirty();
					}
				}
				return false;
			} else {
				activateNearbyNode(node.world, node.speaker.block, node.pos);
				WorldSavedDataSound.markDirty();
				return true;
			}
		});
	}

	public boolean shouldEmit(Level world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (state.getBlock() instanceof ISoundEmitter soundEmitter) {
			return soundEmitter.shouldEmit(world, pos);
		}
		return false;
	}

	public boolean activateNearbyNode(@Nonnull Level world, @Nonnull Block block, @Nonnull BlockPos pos) {
		if (searchForActiveNode(world, block, pos) == null) {
			SpeakerNode node = searchForInertNode(world, block, pos);
			if (node != null && shouldEmit(world, node.pos)) {
				node.active = true;
				WorldSavedDataSound.markDirty();
				return true;
			}
		}
		return false;
	}

	@Nullable
	public SpeakerNode searchForInertNode(@Nonnull Level world, @Nonnull Block block, @Nonnull BlockPos pos) {
		for (SpeakerNode node : speakerNodes) {
			if (!node.active
					&& node.world != null
					&& node.world.dimension() == world.dimension()
					&& node.speaker.block == block)
				if (Math.abs(node.pos.compareTo(pos)) < soundRange &&
						Math.abs(node.pos.compareTo(pos)) > 0) return node;
		}
		return null;
	}

	@Nullable
	public SpeakerNode searchForActiveNode(@Nonnull Level world, @Nonnull Block block, @Nonnull BlockPos pos) {
		for (SpeakerNode node : speakerNodes) {
			if (node.active
					&& node.world != null
					&& node.world.dimension() == world.dimension()
					&& node.speaker.block == block)
				if (Math.abs(node.pos.compareTo(pos)) < soundRange &&
						Math.abs(node.pos.compareTo(pos)) > 0) return node;
		}
		return null;
	}

	@SubscribeEvent
	public void blockBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
		if (!(event.getLevel() instanceof Level level)) return;
		speakerNodes.removeIf(node -> {
			if (node.world == null || node.world.dimension() != level.dimension()) return false;
			if (node.pos.asLong() == event.getPos().asLong()) {
				activateNearbyNode(node.world, node.speaker.block, node.pos);
				return true;
			} else return false;
		});
	}

	@SubscribeEvent
	public void place(BlockEvent.EntityPlaceEvent event) {
		if (!(event.getLevel() instanceof Level level)) return;
		for (Speaker speaker : speakers)
			if (speaker.block == event.getPlacedBlock().getBlock()) {
				addSpeakerNode(speaker, level, event.getPos());
				return;
			}
	}

	@SubscribeEvent
	public void load(LevelEvent.Load event) {
		WorldSavedDataSound.getSaveData();
	}
}
