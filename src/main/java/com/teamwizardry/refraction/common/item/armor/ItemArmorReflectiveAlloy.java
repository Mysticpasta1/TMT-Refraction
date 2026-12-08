package com.teamwizardry.refraction.common.item.armor;

import com.teamwizardry.refraction.api.beam.IReflectiveArmor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

/**
 * Created by Demoniaque.
 *
 * <p>26.4: armor is data-driven. The item carries the vanilla humanoid-armor components
 * (equippable slot, armor attributes, durability and repair material) while the reflective
 * behavior is supplied by {@link IReflectiveArmor}.</p>
 */
public class ItemArmorReflectiveAlloy extends Item implements IReflectiveArmor {

	public ItemArmorReflectiveAlloy(ArmorType type, Properties properties) {
		super(properties.humanoidArmor(ArmorMaterials.IRON, type).durability(10));
	}
}
