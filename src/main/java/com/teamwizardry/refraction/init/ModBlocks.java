package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.block.BlockAXYZ;
import com.teamwizardry.refraction.common.block.BlockAssemblyTable;
import com.teamwizardry.refraction.common.block.BlockBeamLight;
import com.teamwizardry.refraction.common.block.BlockBuilder;
import com.teamwizardry.refraction.common.block.BlockCreativeLaser;
import com.teamwizardry.refraction.common.block.BlockDarkBridge;
import com.teamwizardry.refraction.common.block.BlockDiscoBall;
import com.teamwizardry.refraction.common.block.BlockElectricLaser;
import com.teamwizardry.refraction.common.block.BlockElectronExciter;
import com.teamwizardry.refraction.common.block.BlockFilter;
import com.teamwizardry.refraction.common.block.BlockFrictionDrill;
import com.teamwizardry.refraction.common.block.BlockInvisible;
import com.teamwizardry.refraction.common.block.BlockInvisibleRedstone;
import com.teamwizardry.refraction.common.block.BlockLaser;
import com.teamwizardry.refraction.common.block.BlockLens;
import com.teamwizardry.refraction.common.block.BlockLightBridge;
import com.teamwizardry.refraction.common.block.BlockMagnifier;
import com.teamwizardry.refraction.common.block.BlockMirror;
import com.teamwizardry.refraction.common.block.BlockOpticFiber;
import com.teamwizardry.refraction.common.block.BlockPrism;
import com.teamwizardry.refraction.common.block.BlockProjector;
import com.teamwizardry.refraction.common.block.BlockReflectionChamber;
import com.teamwizardry.refraction.common.block.BlockReflectiveAlloyBlock;
import com.teamwizardry.refraction.common.block.BlockSensor;
import com.teamwizardry.refraction.common.block.BlockSpectrometer;
import com.teamwizardry.refraction.common.block.BlockSplitter;
import com.teamwizardry.refraction.common.block.BlockTranslocator;
import com.teamwizardry.refraction.common.block.BlockWormHole;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Block registration for 1.20.1 ({@link DeferredRegister}).
 *
 * <p>PORTING: only the blocks whose {@code BlockXxx} class has been migrated are wired up here.
 * Remaining 1.12 blocks still to port: Laser, Prism, Lens, ElectronExciter, LightBridge(+Base),
 * DarkBridge, Sensor, OpticFiber, Translocator, AXYZ, Filter, WormHole, ElectricLaser,
 * AssemblyTable, and the disabled Builder/Projector/FrictionDrill. As each lands, add a
 * {@code register(...)} line, a matching {@code BlockItem} in {@link ModItems}, and (for
 * tile-backed blocks) add the block to its {@link ModBlockEntities} builder.</p>
 */
public final class ModBlocks {

	public static final DeferredRegister<Block> BLOCKS =
			DeferredRegister.create(ForgeRegistries.BLOCKS, Constants.MOD_ID);

	public static final RegistryObject<Block> MIRROR = BLOCKS.register("mirror", BlockMirror::new);
	public static final RegistryObject<Block> MAGNIFIER = BLOCKS.register("magnifier", BlockMagnifier::new);
	public static final RegistryObject<Block> DISCO_BALL = BLOCKS.register("disco_ball", BlockDiscoBall::new);
	public static final RegistryObject<Block> REF_CHAMBER = BLOCKS.register("reflection_chamber", BlockReflectionChamber::new);
	public static final RegistryObject<Block> SPLITTER = BLOCKS.register("splitter", BlockSplitter::new);
	public static final RegistryObject<Block> SPECTROMETER = BLOCKS.register("spectrometer", BlockSpectrometer::new);
	public static final RegistryObject<Block> CREATIVE_LASER = BLOCKS.register("creative_laser", BlockCreativeLaser::new);
	public static final RegistryObject<Block> REFLECTIVE_ALLOY_BLOCK = BLOCKS.register("reflective_alloy_block", BlockReflectiveAlloyBlock::new);

	public static final RegistryObject<Block> LASER = BLOCKS.register("laser", BlockLaser::new);
	public static final RegistryObject<Block> ELECTRIC_LASER = BLOCKS.register("electric_laser", BlockElectricLaser::new);
	public static final RegistryObject<Block> ELECTRON_EXCITER = BLOCKS.register("electron_exciter", BlockElectronExciter::new);
	public static final RegistryObject<Block> WORMHOLE = BLOCKS.register("wormhole", BlockWormHole::new);
	public static final RegistryObject<Block> FRICTION_DRILL = BLOCKS.register("friction_drill", BlockFrictionDrill::new);
	public static final RegistryObject<Block> BUILDER = BLOCKS.register("builder", BlockBuilder::new);
	public static final RegistryObject<Block> ASSEMBLY_TABLE = BLOCKS.register("assembly_table", BlockAssemblyTable::new);
	public static final RegistryObject<Block> PROJECTOR = BLOCKS.register("projector", BlockProjector::new);
	public static final RegistryObject<Block> PRISM = BLOCKS.register("prism", BlockPrism::new);
	public static final RegistryObject<Block> LENS = BLOCKS.register("lens", BlockLens::new);
	public static final RegistryObject<Block> FILTER = BLOCKS.register("filter", BlockFilter::new);
	public static final RegistryObject<Block> SENSOR = BLOCKS.register("sensor", BlockSensor::new);
	public static final RegistryObject<Block> TRANSLOCATOR = BLOCKS.register("translocator", BlockTranslocator::new);
	public static final RegistryObject<Block> OPTIC_FIBER = BLOCKS.register("optic_fiber", BlockOpticFiber::new);
	public static final RegistryObject<BlockAXYZ> AXYZ = BLOCKS.register("axyz", BlockAXYZ::new);

	// Item-less blocks (no BlockItem in ModItems).
	public static final RegistryObject<Block> LIGHT_BRIDGE = BLOCKS.register("light_bridge", BlockLightBridge::new);
	public static final RegistryObject<Block> DARK_BRIDGE = BLOCKS.register("dark_bridge", BlockDarkBridge::new);
	public static final RegistryObject<Block> INVISIBLE = BLOCKS.register("invisible_block", BlockInvisible::new);
	public static final RegistryObject<Block> BEAM_LIGHT = BLOCKS.register("beam_light", BlockBeamLight::new);
	public static final RegistryObject<Block> INVISIBLE_REDSTONE = BLOCKS.register("invisible_redstone", BlockInvisibleRedstone::new);

	private ModBlocks() {
	}
}
