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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Item registration.
 *
 * <p>26.4 requires every {@link Item.Properties} to carry the item's registry id before the item is
 * constructed, so all factories receive properties that were prepared by {@link #item} or
 * {@link #blockItem}.</p>
 */
public final class ModItems {

	public static final DeferredRegister.Items ITEMS =
			DeferredRegister.createItems(Constants.MOD_ID);

	public static final DeferredItem<Item> MIRROR = blockItem("mirror", ModBlocks.MIRROR);
	public static final DeferredItem<Item> MAGNIFIER = blockItem("magnifier", ModBlocks.MAGNIFIER);
	public static final DeferredItem<Item> DISCO_BALL = blockItem("disco_ball", ModBlocks.DISCO_BALL);
	public static final DeferredItem<Item> REF_CHAMBER = blockItem("reflection_chamber", ModBlocks.REF_CHAMBER);
	public static final DeferredItem<Item> SPLITTER = blockItem("splitter", ModBlocks.SPLITTER);
	public static final DeferredItem<Item> SPECTROMETER = blockItem("spectrometer", ModBlocks.SPECTROMETER);
	public static final DeferredItem<Item> CREATIVE_LASER = blockItem("creative_laser", ModBlocks.CREATIVE_LASER);
	public static final DeferredItem<Item> REFLECTIVE_ALLOY_BLOCK = blockItem("reflective_alloy_block", ModBlocks.REFLECTIVE_ALLOY_BLOCK);
	public static final DeferredItem<Item> LASER = blockItem("laser", ModBlocks.LASER);
	public static final DeferredItem<Item> ELECTRIC_LASER = blockItem("electric_laser", ModBlocks.ELECTRIC_LASER);
	public static final DeferredItem<Item> ELECTRON_EXCITER = blockItem("electron_exciter", ModBlocks.ELECTRON_EXCITER);
	public static final DeferredItem<Item> WORMHOLE = blockItem("wormhole", ModBlocks.WORMHOLE);
	public static final DeferredItem<Item> FRICTION_DRILL = blockItem("friction_drill", ModBlocks.FRICTION_DRILL);
	public static final DeferredItem<Item> BUILDER = blockItem("builder", ModBlocks.BUILDER);
	public static final DeferredItem<Item> ASSEMBLY_TABLE = blockItem("assembly_table", ModBlocks.ASSEMBLY_TABLE);
	public static final DeferredItem<Item> PROJECTOR = blockItem("projector", ModBlocks.PROJECTOR);
	public static final DeferredItem<Item> PRISM = blockItem("prism", ModBlocks.PRISM);
	public static final DeferredItem<Item> LENS = blockItem("lens", ModBlocks.LENS);
	public static final DeferredItem<Item> FILTER = item("filter",
			properties -> new com.teamwizardry.refraction.common.item.ItemFilter(ModBlocks.FILTER.get(), properties));
	public static final DeferredItem<Item> SENSOR = blockItem("sensor", ModBlocks.SENSOR);
	public static final DeferredItem<Item> TRANSLOCATOR = blockItem("translocator", ModBlocks.TRANSLOCATOR);
	public static final DeferredItem<Item> OPTIC_FIBER = blockItem("optic_fiber", ModBlocks.OPTIC_FIBER);
	public static final DeferredItem<Item> AXYZ = blockItem("axyz", ModBlocks.AXYZ);

	// Plain items.
	public static final DeferredItem<Item> LASER_PEN = item("laser_pen", ItemLaserPen::new);
	public static final DeferredItem<Item> PHOTON_CANNON = item("photon_cannon", ItemPhotonCannon::new);
	public static final DeferredItem<Item> GRENADE = item("grenade", ItemGrenade::new);
	public static final DeferredItem<Item> SCREW_DRIVER = item("screw_driver", ItemScrewDriver::new);
	public static final DeferredItem<Item> REFLECTIVE_ALLOY = item("reflective_alloy", ItemReflectiveAlloy::new);
	public static final DeferredItem<Item> LIGHT_CARTRIDGE = item("light_cartridge", ItemLightCartridge::new);
	public static final DeferredItem<Item> BOOK = item("book", ItemBook::new);

	public static final DeferredItem<Item> REFLECTIVE_ALLOY_HELMET = item("reflective_alloy_helmet",
			properties -> new ItemArmorReflectiveAlloy(ArmorType.HELMET, properties));
	public static final DeferredItem<Item> REFLECTIVE_ALLOY_CHESTPLATE = item("reflective_alloy_chestplate",
			properties -> new ItemArmorReflectiveAlloy(ArmorType.CHESTPLATE, properties));
	public static final DeferredItem<Item> REFLECTIVE_ALLOY_LEGGINGS = item("reflective_alloy_leggings",
			properties -> new ItemArmorReflectiveAlloy(ArmorType.LEGGINGS, properties));
	public static final DeferredItem<Item> REFLECTIVE_ALLOY_BOOTS = item("reflective_alloy_boots",
			properties -> new ItemArmorReflectiveAlloy(ArmorType.BOOTS, properties));

	private static <I extends Item> DeferredItem<I> item(String name, Function<Item.Properties, I> factory) {
		return ITEMS.register(name, key -> factory.apply(properties(key)));
	}

	private static DeferredItem<Item> blockItem(String name, Supplier<? extends net.minecraft.world.level.block.Block> block) {
		return ITEMS.register(name, key -> new com.teamwizardry.refraction.common.item.RefractionBlockItem(block.get(), properties(key).useBlockDescriptionPrefix()));
	}

	private static Item.Properties properties(net.minecraft.resources.Identifier id) {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
	}

	private ModItems() {
	}
}
