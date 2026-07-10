package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.item.ItemBook;
import com.teamwizardry.refraction.common.item.ItemGrenade;
import com.teamwizardry.refraction.common.item.ItemLaserPen;
import com.teamwizardry.refraction.common.item.ItemLightCartridge;
import com.teamwizardry.refraction.common.item.ItemPhotonCannon;
import com.teamwizardry.refraction.common.item.ItemReflectiveAlloy;
import com.teamwizardry.refraction.common.item.ItemScrewDriver;
import com.teamwizardry.refraction.common.item.armor.ItemArmorReflectiveAlloy;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * Item registration for 1.20.1.
 *
 * <p>{@link BlockItem}s are registered here rather than being derived automatically as in 1.12.
 * Plain items (LaserPen, Grenade, PhotonCannon, ScrewDriver, ReflectiveAlloy, LightCartridge, Book,
 * armor) are added as their classes are ported. The old ore-dictionary registration is replaced by
 * item tags in {@code src/main/resources/data/refraction/tags/items/}.</p>
 */
public final class ModItems {

	public static final DeferredRegister<Item> ITEMS =
			DeferredRegister.create(ForgeRegistries.ITEMS, Constants.MOD_ID);

	public static final RegistryObject<Item> MIRROR = blockItem("mirror", ModBlocks.MIRROR);
	public static final RegistryObject<Item> MAGNIFIER = blockItem("magnifier", ModBlocks.MAGNIFIER);
	public static final RegistryObject<Item> DISCO_BALL = blockItem("disco_ball", ModBlocks.DISCO_BALL);
	public static final RegistryObject<Item> REF_CHAMBER = blockItem("reflection_chamber", ModBlocks.REF_CHAMBER);
	public static final RegistryObject<Item> SPLITTER = blockItem("splitter", ModBlocks.SPLITTER);
	public static final RegistryObject<Item> SPECTROMETER = blockItem("spectrometer", ModBlocks.SPECTROMETER);
	public static final RegistryObject<Item> CREATIVE_LASER = blockItem("creative_laser", ModBlocks.CREATIVE_LASER);
	public static final RegistryObject<Item> REFLECTIVE_ALLOY_BLOCK = blockItem("reflective_alloy_block", ModBlocks.REFLECTIVE_ALLOY_BLOCK);
	public static final RegistryObject<Item> LASER = blockItem("laser", ModBlocks.LASER);
	public static final RegistryObject<Item> ELECTRIC_LASER = blockItem("electric_laser", ModBlocks.ELECTRIC_LASER);
	public static final RegistryObject<Item> ELECTRON_EXCITER = blockItem("electron_exciter", ModBlocks.ELECTRON_EXCITER);
	public static final RegistryObject<Item> WORMHOLE = blockItem("wormhole", ModBlocks.WORMHOLE);
	public static final RegistryObject<Item> FRICTION_DRILL = blockItem("friction_drill", ModBlocks.FRICTION_DRILL);
	public static final RegistryObject<Item> BUILDER = blockItem("builder", ModBlocks.BUILDER);
	public static final RegistryObject<Item> ASSEMBLY_TABLE = blockItem("assembly_table", ModBlocks.ASSEMBLY_TABLE);
	public static final RegistryObject<Item> PROJECTOR = blockItem("projector", ModBlocks.PROJECTOR);
	public static final RegistryObject<Item> PRISM = blockItem("prism", ModBlocks.PRISM);
	public static final RegistryObject<Item> LENS = blockItem("lens", ModBlocks.LENS);
	public static final RegistryObject<Item> FILTER = ITEMS.register("filter",
			() -> new com.teamwizardry.refraction.common.item.ItemFilter(ModBlocks.FILTER.get(), new Item.Properties()));
	public static final RegistryObject<Item> SENSOR = blockItem("sensor", ModBlocks.SENSOR);
	public static final RegistryObject<Item> TRANSLOCATOR = blockItem("translocator", ModBlocks.TRANSLOCATOR);
	public static final RegistryObject<Item> OPTIC_FIBER = blockItem("optic_fiber", ModBlocks.OPTIC_FIBER);
	public static final RegistryObject<Item> AXYZ = blockItem("axyz", ModBlocks.AXYZ);

	// Plain items.
	public static final RegistryObject<Item> LASER_PEN = ITEMS.register("laser_pen", ItemLaserPen::new);
	public static final RegistryObject<Item> PHOTON_CANNON = ITEMS.register("photon_cannon", ItemPhotonCannon::new);
	public static final RegistryObject<Item> GRENADE = ITEMS.register("grenade", ItemGrenade::new);
	public static final RegistryObject<Item> SCREW_DRIVER = ITEMS.register("screw_driver", ItemScrewDriver::new);
	public static final RegistryObject<Item> REFLECTIVE_ALLOY = ITEMS.register("reflective_alloy", ItemReflectiveAlloy::new);
	public static final RegistryObject<Item> LIGHT_CARTRIDGE = ITEMS.register("light_cartridge", ItemLightCartridge::new);
	public static final RegistryObject<Item> BOOK = ITEMS.register("book", ItemBook::new);

	public static final RegistryObject<Item> REFLECTIVE_ALLOY_HELMET = ITEMS.register("reflective_alloy_helmet", () -> new ItemArmorReflectiveAlloy(ArmorItem.Type.HELMET));
	public static final RegistryObject<Item> REFLECTIVE_ALLOY_CHESTPLATE = ITEMS.register("reflective_alloy_chestplate", () -> new ItemArmorReflectiveAlloy(ArmorItem.Type.CHESTPLATE));
	public static final RegistryObject<Item> REFLECTIVE_ALLOY_LEGGINGS = ITEMS.register("reflective_alloy_leggings", () -> new ItemArmorReflectiveAlloy(ArmorItem.Type.LEGGINGS));
	public static final RegistryObject<Item> REFLECTIVE_ALLOY_BOOTS = ITEMS.register("reflective_alloy_boots", () -> new ItemArmorReflectiveAlloy(ArmorItem.Type.BOOTS));

	private static RegistryObject<Item> blockItem(String name, Supplier<? extends net.minecraft.world.level.block.Block> block) {
		return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
	}

	private ModItems() {
	}
}
