package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.container.BuilderMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {

	public static final DeferredRegister<MenuType<?>> MENUS =
			DeferredRegister.create(Registries.MENU, Constants.MOD_ID);

	public static final DeferredHolder<MenuType<?>, MenuType<BuilderMenu>> BUILDER = MENUS.register("builder",
			() -> IMenuTypeExtension.create((id, playerInv, buf) -> new BuilderMenu(id, playerInv, buf.readVarInt())));
}
