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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Block-entity registration.
 *
 * <p>Each type is bound to its owning block so {@code BlockEntityType#isValid} passes - otherwise
 * Minecraft logs "invalid for ticking" and refuses to run the block entity's ticker. The block hands
 * back the tile's static {@code tick} through {@code EntityBlock#getTicker}.</p>
 */
public final class ModBlockEntities {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
			DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MOD_ID);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileMirror>> MIRROR =
			register("mirror", TileMirror::new, ModBlocks.MIRROR);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSplitter>> SPLITTER =
			register("splitter", TileSplitter::new, ModBlocks.SPLITTER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSpectrometer>> SPECTROMETER =
			register("spectrometer", TileSpectrometer::new, ModBlocks.SPECTROMETER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileReflectionChamber>> REF_CHAMBER =
			register("reflection_chamber", TileReflectionChamber::new, ModBlocks.REF_CHAMBER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileDiscoBall>> DISCO_BALL =
			register("disco_ball", TileDiscoBall::new, ModBlocks.DISCO_BALL);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileAssemblyTable>> ASSEMBLY_TABLE =
			register("assembly_table", TileAssemblyTable::new, ModBlocks.ASSEMBLY_TABLE);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileMagnifier>> MAGNIFIER =
			register("magnifier", TileMagnifier::new, ModBlocks.MAGNIFIER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileLaser>> LASER =
			register("laser", TileLaser::new, ModBlocks.LASER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileCreativeLaser>> CREATIVE_LASER =
			register("creative_laser", TileCreativeLaser::new, ModBlocks.CREATIVE_LASER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileElectricLaser>> ELECTRIC_LASER =
			register("electric_laser", TileElectricLaser::new, ModBlocks.ELECTRIC_LASER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileElectronExciter>> ELECTRON_EXCITER =
			register("electron_exciter", TileElectronExciter::new, ModBlocks.ELECTRON_EXCITER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileWormhole>> WORMHOLE =
			register("wormhole", TileWormhole::new, ModBlocks.WORMHOLE);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileInvisibleRedstone>> INVISIBLE_REDSTONE =
			register("invisible_redstone", TileInvisibleRedstone::new, ModBlocks.INVISIBLE_REDSTONE);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileProjector>> PROJECTOR =
			register("projector", TileProjector::new, ModBlocks.PROJECTOR);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileFrictionDrill>> FRICTION_DRILL =
			register("friction_drill", TileFrictionDrill::new, ModBlocks.FRICTION_DRILL);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileBuilder>> BUILDER =
			register("builder", TileBuilder::new, ModBlocks.BUILDER);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileAXYZ>> AXYZ =
			register("axyz", TileAXYZ::new, ModBlocks.AXYZ);

	private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> register(
			String name, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block> block) {
		return BLOCK_ENTITIES.register(name, () -> new BlockEntityType<>(factory, Set.of(block.get())));
	}

	private ModBlockEntities() {
	}
}
