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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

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

	public static final DeferredRegister.Blocks BLOCKS =
			DeferredRegister.createBlocks(Constants.MOD_ID);

	public static final DeferredBlock<Block> MIRROR = block("mirror", BlockMirror::new);
	public static final DeferredBlock<Block> MAGNIFIER = block("magnifier", BlockMagnifier::new);
	public static final DeferredBlock<Block> DISCO_BALL = block("disco_ball", BlockDiscoBall::new);
	public static final DeferredBlock<Block> REF_CHAMBER = block("reflection_chamber", BlockReflectionChamber::new);
	public static final DeferredBlock<Block> SPLITTER = block("splitter", BlockSplitter::new);
	public static final DeferredBlock<Block> SPECTROMETER = block("spectrometer", BlockSpectrometer::new);
	public static final DeferredBlock<Block> CREATIVE_LASER = block("creative_laser", BlockCreativeLaser::new);
	public static final DeferredBlock<Block> REFLECTIVE_ALLOY_BLOCK = block("reflective_alloy_block", BlockReflectiveAlloyBlock::new);

	public static final DeferredBlock<Block> LASER = block("laser", BlockLaser::new);
	public static final DeferredBlock<Block> ELECTRIC_LASER = block("electric_laser", BlockElectricLaser::new);
	public static final DeferredBlock<Block> ELECTRON_EXCITER = block("electron_exciter", BlockElectronExciter::new);
	public static final DeferredBlock<Block> WORMHOLE = block("wormhole", BlockWormHole::new);
	public static final DeferredBlock<Block> FRICTION_DRILL = block("friction_drill", BlockFrictionDrill::new);
	public static final DeferredBlock<Block> BUILDER = block("builder", BlockBuilder::new);
	public static final DeferredBlock<Block> ASSEMBLY_TABLE = block("assembly_table", BlockAssemblyTable::new);
	public static final DeferredBlock<Block> PROJECTOR = block("projector", BlockProjector::new);
	public static final DeferredBlock<Block> PRISM = block("prism", BlockPrism::new);
	public static final DeferredBlock<Block> LENS = block("lens", BlockLens::new);
	public static final DeferredBlock<Block> FILTER = block("filter", BlockFilter::new);
	public static final DeferredBlock<Block> SENSOR = block("sensor", BlockSensor::new);
	public static final DeferredBlock<Block> TRANSLOCATOR = block("translocator", BlockTranslocator::new);
	public static final DeferredBlock<Block> OPTIC_FIBER = block("optic_fiber", BlockOpticFiber::new);
	public static final DeferredBlock<BlockAXYZ> AXYZ = block("axyz", BlockAXYZ::new);

	// Item-less blocks (no BlockItem in ModItems).
	public static final DeferredBlock<Block> LIGHT_BRIDGE = block("light_bridge", BlockLightBridge::new);
	public static final DeferredBlock<Block> DARK_BRIDGE = block("dark_bridge", BlockDarkBridge::new);
	public static final DeferredBlock<Block> INVISIBLE = block("invisible_block", BlockInvisible::new);
	public static final DeferredBlock<Block> BEAM_LIGHT = block("beam_light", BlockBeamLight::new);
	public static final DeferredBlock<Block> INVISIBLE_REDSTONE = block("invisible_redstone", BlockInvisibleRedstone::new);

	private static <B extends Block> DeferredBlock<B> block(String name, java.util.function.Function<BlockBehaviour.Properties, B> factory) {
		return BLOCKS.register(name, key -> factory.apply(BlockBehaviour.Properties.of()
				.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, key))));
	}

	private ModBlocks() {
	}
}
