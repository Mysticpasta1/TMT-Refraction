package com.teamwizardry.refraction.client.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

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
				delegate.dimensionTypeRegistration(), true, 0);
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

	@Override
	public LevelChunk getChunk(int x, int z) {
		return delegate.getChunk(x, z);
	}

	@Override
	public List<? extends Player> players() {
		return delegate.players();
	}

	@Override
	public RecipeAccess recipeAccess() {
		return delegate.recipeAccess();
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
	public MapItemSavedData getMapData(MapId id) {
		return delegate.getMapData(id);
	}

	@Override
	public void destroyBlockProgress(int breakerId, BlockPos pos, int progress) {
	}

	@Override
	public void levelEvent(@Nullable Entity player, int type, BlockPos pos, int data) {
	}

	@Override
	public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
	}

	@Override
	public TickRateManager tickRateManager() {
		return delegate.tickRateManager();
	}

	@Override
	public void playSeededSound(@Nullable Entity player, double x, double y, double z, Holder<SoundEvent> sound,
								SoundSource source, float volume, float pitch, long seed) {
	}

	@Override
	public void playSeededSound(@Nullable Entity player, Entity entity, Holder<SoundEvent> sound, SoundSource source,
								float volume, float pitch, long seed) {
	}

	@Override
	public void sendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags) {
	}

	@Override
	public void addParticle(ParticleOptions particle, double x, double y, double z, double xs, double ys, double zs) {
	}

	@Override
	public void explode(Entity source, net.minecraft.world.damagesource.DamageSource damageSource,
						net.minecraft.world.level.ExplosionDamageCalculator calculator, double x, double y, double z,
						float radius, boolean fire, ExplosionInteraction interaction, ParticleOptions smallParticles,
						ParticleOptions largeParticles,
						net.minecraft.util.random.WeightedList<net.minecraft.core.particles.ExplosionParticleInfo> particleInfo,
						Holder<SoundEvent> sound) {
	}

	@Override
	public void setRespawnData(LevelData.RespawnData respawnData) {
		delegate.setRespawnData(respawnData);
	}

	@Override
	public LevelData.RespawnData getRespawnData() {
		return delegate.getRespawnData();
	}

	@Override
	public Collection<? extends net.neoforged.neoforge.entity.PartEntity<?>> dragonParts() {
		return delegate.dragonParts();
	}

	@Override
	public ClockManager clockManager() {
		return delegate.clockManager();
	}

	@Override
	public EnvironmentAttributeSystem environmentAttributes() {
		return delegate.environmentAttributes();
	}

	@Override
	public long nextSubTickCount() {
		return delegate.nextSubTickCount();
	}

	@Override
	public int getSeaLevel() {
		return delegate.getSeaLevel();
	}

	@Override
	public Holder<net.minecraft.world.level.biome.Biome> getUncachedBiome(int x, int y, int z) {
		return delegate.getUncachedBiome(x, y, z);
	}

	@Override
	public net.minecraft.world.level.border.WorldBorder getWorldBorder() {
		return delegate.getWorldBorder();
	}

	@Override
	public LevelData getLevelData() {
		return delegate.getLevelData();
	}

	@Nullable
	@Override
	public MinecraftServer getServer() {
		return delegate.getServer();
	}

	@Override
	public net.minecraft.util.RandomSource getRandom() {
		return delegate.getRandom();
	}

	@Override
	public void playSound(@Nullable Entity player, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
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
			public Entity get(UUID uuid) {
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
			public void get(net.minecraft.world.phys.AABB box, Consumer<Entity> consumer) {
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
