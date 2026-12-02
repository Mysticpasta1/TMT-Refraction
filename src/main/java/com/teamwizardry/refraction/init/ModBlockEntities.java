package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.tile.TileAssemblyTable;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import com.teamwizardry.refraction.common.tile.TileCreativeLaser;
import com.teamwizardry.refraction.common.tile.TileDiscoBall;
import com.teamwizardry.refraction.common.tile.TileElectricLaser;
import com.teamwizardry.refraction.common.tile.TileElectronExciter;
import com.teamwizardry.refraction.common.tile.TileFrictionDrill;
import com.teamwizardry.refraction.common.tile.TileInvisibleRedstone;
import com.teamwizardry.refraction.common.tile.TileLaser;
import com.teamwizardry.refraction.common.tile.TileMagnifier;
import com.teamwizardry.refraction.common.tile.TileMirror;
import com.teamwizardry.refraction.common.tile.TileProjector;
import com.teamwizardry.refraction.common.tile.TileReflectionChamber;
import com.teamwizardry.refraction.common.tile.TileSpectrometer;
import com.teamwizardry.refraction.common.tile.TileSplitter;
import com.teamwizardry.refraction.common.tile.TileWormhole;
import com.teamwizardry.refraction.common.tile.TileAXYZ;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Block-entity registration for 1.20.1, replacing LibrarianLib's {@code @TileRegister}.
 *
 * <p>Each type is bound to its owning block via {@code Builder.of(TileX::new, ModBlocks.X.get())} so
 * {@code BlockEntityType#isValid} passes — otherwise Minecraft logs "invalid for ticking" and refuses
 * to run the block entity's ticker. The block hands back the tile's static {@code tick} through
 * {@code EntityBlock#getTicker}.</p>
 */
public final class ModBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
			DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MOD_ID);

	@SuppressWarnings("ConstantConditions") // build(null): data-fixer type is nullable for mod block-entities.
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileMirror>> MIRROR =
			BLOCK_ENTITIES.register("mirror", () -> BlockEntityType.Builder.of(TileMirror::new, ModBlocks.MIRROR.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSplitter>> SPLITTER =
			BLOCK_ENTITIES.register("splitter", () -> BlockEntityType.Builder.of(TileSplitter::new, ModBlocks.SPLITTER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSpectrometer>> SPECTROMETER =
			BLOCK_ENTITIES.register("spectrometer", () -> BlockEntityType.Builder.of(TileSpectrometer::new, ModBlocks.SPECTROMETER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileReflectionChamber>> REF_CHAMBER =
			BLOCK_ENTITIES.register("reflection_chamber", () -> BlockEntityType.Builder.of(TileReflectionChamber::new, ModBlocks.REF_CHAMBER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileDiscoBall>> DISCO_BALL =
			BLOCK_ENTITIES.register("disco_ball", () -> BlockEntityType.Builder.of(TileDiscoBall::new, ModBlocks.DISCO_BALL.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileAssemblyTable>> ASSEMBLY_TABLE =
			BLOCK_ENTITIES.register("assembly_table", () -> BlockEntityType.Builder.of(TileAssemblyTable::new, ModBlocks.ASSEMBLY_TABLE.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileMagnifier>> MAGNIFIER =
			BLOCK_ENTITIES.register("magnifier", () -> BlockEntityType.Builder.of(TileMagnifier::new, ModBlocks.MAGNIFIER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileLaser>> LASER =
			BLOCK_ENTITIES.register("laser", () -> BlockEntityType.Builder.of(TileLaser::new, ModBlocks.LASER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileCreativeLaser>> CREATIVE_LASER =
			BLOCK_ENTITIES.register("creative_laser", () -> BlockEntityType.Builder.of(TileCreativeLaser::new, ModBlocks.CREATIVE_LASER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileElectricLaser>> ELECTRIC_LASER =
			BLOCK_ENTITIES.register("electric_laser", () -> BlockEntityType.Builder.of(TileElectricLaser::new, ModBlocks.ELECTRIC_LASER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileElectronExciter>> ELECTRON_EXCITER =
			BLOCK_ENTITIES.register("electron_exciter", () -> BlockEntityType.Builder.of(TileElectronExciter::new, ModBlocks.ELECTRON_EXCITER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileWormhole>> WORMHOLE =
			BLOCK_ENTITIES.register("wormhole", () -> BlockEntityType.Builder.of(TileWormhole::new, ModBlocks.WORMHOLE.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileInvisibleRedstone>> INVISIBLE_REDSTONE =
			BLOCK_ENTITIES.register("invisible_redstone", () -> BlockEntityType.Builder.of(TileInvisibleRedstone::new, ModBlocks.INVISIBLE_REDSTONE.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileProjector>> PROJECTOR =
			BLOCK_ENTITIES.register("projector", () -> BlockEntityType.Builder.of(TileProjector::new, ModBlocks.PROJECTOR.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileFrictionDrill>> FRICTION_DRILL =
			BLOCK_ENTITIES.register("friction_drill", () -> BlockEntityType.Builder.of(TileFrictionDrill::new, ModBlocks.FRICTION_DRILL.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileBuilder>> BUILDER =
			BLOCK_ENTITIES.register("builder", () -> BlockEntityType.Builder.of(TileBuilder::new, ModBlocks.BUILDER.get()).build(null));

	@SuppressWarnings("ConstantConditions")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileAXYZ>> AXYZ =
			BLOCK_ENTITIES.register("axyz", () -> BlockEntityType.Builder.of(TileAXYZ::new, ModBlocks.AXYZ.get()).build(null));

	private ModBlockEntities() {
	}
}
