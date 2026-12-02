package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Creative-tab registration for 1.20.1.
 *
 * <p>Creative tabs are now a registry ({@link CreativeModeTab}) rather than the singleton
 * {@code CreativeTabs}/LibrarianLib {@code ModCreativeTab} of 1.12. Items are added to the tab
 * through {@link CreativeModeTab.Builder#displayItems}. As more items are ported, add them to the
 * {@code displayItems} callback below.</p>
 */
public final class ModCreativeTabs {

	public static final DeferredRegister<CreativeModeTab> TABS =
			DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup." + Constants.MOD_ID))
			.icon(() -> new ItemStack(ModItems.MIRROR.get()))
			.displayItems((params, output) -> {
				output.accept(ModItems.MIRROR.get());
				output.accept(ModItems.MAGNIFIER.get());
				output.accept(ModItems.DISCO_BALL.get());
				output.accept(ModItems.REF_CHAMBER.get());
				output.accept(ModItems.SPLITTER.get());
				output.accept(ModItems.SPECTROMETER.get());
				output.accept(ModItems.CREATIVE_LASER.get());
				output.accept(ModItems.REFLECTIVE_ALLOY_BLOCK.get());
				output.accept(ModItems.LASER.get());
				output.accept(ModItems.ELECTRIC_LASER.get());
				output.accept(ModItems.ELECTRON_EXCITER.get());
				output.accept(ModItems.WORMHOLE.get());
				output.accept(ModItems.FRICTION_DRILL.get());
				output.accept(ModItems.BUILDER.get());
				output.accept(ModItems.ASSEMBLY_TABLE.get());
				output.accept(ModItems.PROJECTOR.get());
				output.accept(ModItems.PRISM.get());
				output.accept(ModItems.LENS.get());
				for (com.teamwizardry.refraction.common.block.BlockFilter.EnumFilterType type
						: com.teamwizardry.refraction.common.block.BlockFilter.EnumFilterType.values())
					output.accept(com.teamwizardry.refraction.common.block.BlockFilter.stackFor(type));
				output.accept(ModItems.SENSOR.get());
				output.accept(ModItems.TRANSLOCATOR.get());
				output.accept(ModItems.OPTIC_FIBER.get());
				output.accept(ModItems.AXYZ.get());
				output.accept(ModItems.LASER_PEN.get());
				output.accept(ModItems.PHOTON_CANNON.get());
				output.accept(ModItems.GRENADE.get());
				output.accept(ModItems.SCREW_DRIVER.get());
				output.accept(ModItems.REFLECTIVE_ALLOY.get());
				output.accept(ModItems.LIGHT_CARTRIDGE.get());
				output.accept(ModItems.BOOK.get());
				output.accept(ModItems.REFLECTIVE_ALLOY_HELMET.get());
				output.accept(ModItems.REFLECTIVE_ALLOY_CHESTPLATE.get());
				output.accept(ModItems.REFLECTIVE_ALLOY_LEGGINGS.get());
				output.accept(ModItems.REFLECTIVE_ALLOY_BOOTS.get());

				// Pre-coloured variants of the colour-driven items. Without a "color" NBT tag these
				// are inert (the plain copies above are the uncoloured assembly-table inputs); the
				// assembly table is the survival way to colour them. These give ready-to-use copies.
				for (com.teamwizardry.refraction.common.block.BlockFilter.EnumFilterType type
						: com.teamwizardry.refraction.common.block.BlockFilter.EnumFilterType.values()) {
					output.accept(colored(ModItems.PHOTON_CANNON.get(), type.color));
					output.accept(colored(ModItems.GRENADE.get(), type.color));
					output.accept(colored(ModItems.LIGHT_CARTRIDGE.get(), type.color));
				}
			})
			.build());

	/** An item stack stamped with the {@code color} NBT tag the guns/grenade/ammo read (opaque ARGB). */
	private static ItemStack colored(net.minecraft.world.item.Item item, int rgb) {
		ItemStack stack = new ItemStack(item);
		com.teamwizardry.refraction.api.ItemData.putInt(stack, "color", 0xFF000000 | rgb);
		return stack;
	}

	private ModCreativeTabs() {
	}
}
