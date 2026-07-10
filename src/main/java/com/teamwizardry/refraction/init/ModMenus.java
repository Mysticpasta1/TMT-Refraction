package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.container.BuilderMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenus {

	public static final DeferredRegister<MenuType<?>> MENUS =
			DeferredRegister.create(ForgeRegistries.MENU_TYPES, Constants.MOD_ID);

	public static final RegistryObject<MenuType<BuilderMenu>> BUILDER = MENUS.register("builder",
			() -> IForgeMenuType.create((id, playerInv, buf) -> new BuilderMenu(id, playerInv, buf.readVarInt())));
}
