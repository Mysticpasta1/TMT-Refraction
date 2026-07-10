package com.teamwizardry.refraction.common.item.armor;

import com.teamwizardry.refraction.api.beam.IReflectiveArmor;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;

/**
 * Created by Demoniaque.
 *
 * <p>1.20.1 port: LibrarianLib {@code ItemModArmor} + Forge {@code ISpecialArmor} (removed) ->
 * vanilla {@link ArmorItem} implementing {@link IReflectiveArmor}. The custom armor model/texture
 * (was {@code getArmorModel}/{@code getArmorTexture}) moves to {@code IClientItemExtensions} in the
 * client milestone; damage reduction now comes from the {@link ArmorMaterials armor material}.</p>
 */
public class ItemArmorReflectiveAlloy extends ArmorItem implements IReflectiveArmor {

	public ItemArmorReflectiveAlloy(ArmorItem.Type type) {
		super(ArmorMaterials.IRON, type, new Properties().durability(10));
	}
}
