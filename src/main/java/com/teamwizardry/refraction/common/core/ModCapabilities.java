package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.Direction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Registers Refraction's block-entity capabilities on the mod event bus.
 *
 * <p>1.21 NeoForge replaced Forge's lazy capabilities with explicit registration, so the old
 * {@code getCapability}/{@code LazyOptional} overrides on the block entities are gone. This class is
 * the single place that maps each block entity to its handler.</p>
 */
public final class ModCapabilities {

	private ModCapabilities() {
	}

	public static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ASSEMBLY_TABLE.get(),
				(be, side) -> side == Direction.DOWN ? be.output : be.inventory);
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.BUILDER.get(),
				(be, side) -> be.inventoryHandler(side));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.LASER.get(),
				(be, side) -> be.inventory);
		event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ELECTRIC_LASER.get(),
				(be, side) -> be.energy);

		if (ModList.get().isLoaded("mekanism")) {
			com.teamwizardry.refraction.integration.MekanismIntegration.registerLaserReceptors(event);
		}
	}
}
