package com.teamwizardry.refraction.client.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.minecraft.world.level.gameevent.GameEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * A level that is the client's world in every way that matters to a renderer, except that it is not the
 * client's world.
 *
 * <p>That distinction is the whole point. Create keeps a machine's moving parts out of its block model —
 * a press's head, a deployer's pole, a cog on a shaft, a chain conveyor's wheel — and draws them from its
 * block-entity renderer, which begins with
 * {@code if (VisualizationManager.supportsVisualization(be.getLevel())) return;}. Flywheel answers that
 * with "yes" for exactly one level: {@code Minecraft.getInstance().level}. For any other client-side level
 * it answers "no", and the renderer draws the parts itself, which is what a preview needs — Flywheel only
 * ever draws blocks that really exist in the world, and a ghost does not.</p>
 *
 * <p>Taking the level off the ghost entity instead does not work: Create's {@code SafeBlockEntityRenderer}
 * opens with {@code if (!be.hasLevel()) return;}, so a level-less entity is skipped before its renderer is
 * even reached. It needs a level; it just must not be <em>that</em> level.</p>
 *
 * <p>Everything is forwarded to the real level, so block lookups, lighting and biome tints all answer with
 * the real world. Nothing here mutates: a preview only ever reads.</p>
 */
public class PreviewLevel extends Level {

	private final Level delegate;

	public PreviewLevel(Level delegate) {
		super((WritableLevelData) delegate.getLevelData(), delegate.dimension(), delegate.registryAccess(),
				delegate.dimensionTypeRegistration(), delegate.getProfilerSupplier(),
				true, false, 0, 0);
		this.delegate = delegate;
	}

	@Override
	public BlockState getBlockState(BlockPos pos) {
		return delegate.getBlockState(pos);
	}

	@Override
	public FluidState getFluidState(BlockPos pos) {
		return delegate.getFluidState(pos);
	}

	@Nullable
	@Override
	public BlockEntity getBlockEntity(BlockPos pos) {
		return delegate.getBlockEntity(pos);
	}

	@Override
	public ChunkSource getChunkSource() {
		return delegate.getChunkSource();
	}

	@Nullable
	@Override
	public LevelChunk getChunk(int x, int z) {
		return delegate.getChunk(x, z);
	}

	@Override
	public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
		return delegate.getUncachedNoiseBiome(x, y, z);
	}

	@Override
	public float getShade(Direction direction, boolean shade) {
		return delegate.getShade(direction, shade);
	}

	@Override
	public List<? extends Player> players() {
		return delegate.players();
	}

	@Override
	public RecipeManager getRecipeManager() {
		return delegate.getRecipeManager();
	}

	@Override
	public Scoreboard getScoreboard() {
		return delegate.getScoreboard();
	}

	@Nullable
	@Override
	public Entity getEntity(int id) {
		return delegate.getEntity(id);
	}

	@Nullable
	@Override
	public MapItemSavedData getMapData(net.minecraft.world.level.saveddata.maps.MapId id) {
		return delegate.getMapData(id);
	}

	@Override
	public net.minecraft.world.level.saveddata.maps.MapId getFreeMapId() {
		return delegate.getFreeMapId();
	}

	@Override
	public void setMapData(net.minecraft.world.level.saveddata.maps.MapId id, MapItemSavedData data) {
	}

	@Override
	public void destroyBlockProgress(int breakerId, BlockPos pos, int progress) {
	}

	@Override
	public void levelEvent(@Nullable Player player, int type, BlockPos pos, int data) {
	}

	@Override
	public void gameEvent(net.minecraft.core.Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
	}

	@Override
	public net.minecraft.world.TickRateManager tickRateManager() {
		return delegate.tickRateManager();
	}

	@Override
	public net.minecraft.world.item.alchemy.PotionBrewing potionBrewing() {
		return delegate.potionBrewing();
	}

	@Override
	public void setDayTimeFraction(float dayTimeFraction) {
		delegate.setDayTimeFraction(dayTimeFraction);
	}

	@Override
	public float getDayTimeFraction() {
		return delegate.getDayTimeFraction();
	}

	@Override
	public float getDayTimePerTick() {
		return delegate.getDayTimePerTick();
	}

	@Override
	public void setDayTimePerTick(float dayTimePerTick) {
		delegate.setDayTimePerTick(dayTimePerTick);
	}

	@Override
	public void playSeededSound(@Nullable Player player, double x, double y, double z, Holder<SoundEvent> sound,
								SoundSource source, float volume, float pitch, long seed) {
	}

	@Override
	public void playSeededSound(@Nullable Player player, Entity entity, Holder<SoundEvent> sound, SoundSource source,
								float volume, float pitch, long seed) {
	}

	@Override
	public void sendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags) {
	}

	@Override
	public void addParticle(ParticleOptions particle, double x, double y, double z, double xs, double ys, double zs) {
	}

	@Override
	public String gatherChunkSourceStats() {
		return "";
	}

	@Override
	public net.minecraft.world.flag.FeatureFlagSet enabledFeatures() {
		return delegate.enabledFeatures();
	}

	@Override
	public net.minecraft.world.ticks.LevelTickAccess<net.minecraft.world.level.block.Block> getBlockTicks() {
		return delegate.getBlockTicks();
	}

	@Override
	public net.minecraft.world.ticks.LevelTickAccess<net.minecraft.world.level.material.Fluid> getFluidTicks() {
		return delegate.getFluidTicks();
	}

	@Override
	protected LevelEntityGetter<Entity> getEntities() {
		// A preview never asks about entities; the ghosts are blocks.
		return new LevelEntityGetter<>() {
			@Nullable
			@Override
			public Entity get(int id) {
				return null;
			}

			@Nullable
			@Override
			public Entity get(java.util.UUID uuid) {
				return null;
			}

			@Override
			public Iterable<Entity> getAll() {
				return List.of();
			}

			@Override
			public <U extends Entity> void get(net.minecraft.world.level.entity.EntityTypeTest<Entity, U> test,
											   net.minecraft.util.AbortableIterationConsumer<U> consumer) {
			}

			@Override
			public void get(net.minecraft.world.phys.AABB box, java.util.function.Consumer<Entity> consumer) {
			}

			@Override
			public <U extends Entity> void get(net.minecraft.world.level.entity.EntityTypeTest<Entity, U> test,
											   net.minecraft.world.phys.AABB box,
											   net.minecraft.util.AbortableIterationConsumer<U> consumer) {
			}
		};
	}

	/** Reuses one preview level per real level, so a frame full of ghosts doesn't build a level each. */
	private static Level cachedFor;
	private static PreviewLevel cached;

	@Nullable
	public static PreviewLevel of(@Nullable Level real) {
		if (real == null) return null;
		if (real instanceof PreviewLevel preview) return preview;
		if (cached == null || cachedFor != real) {
			cachedFor = real;
			cached = new PreviewLevel(real);
		}
		return cached;
	}
}
