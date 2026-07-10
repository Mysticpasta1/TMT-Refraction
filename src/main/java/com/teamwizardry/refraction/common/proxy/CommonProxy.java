package com.teamwizardry.refraction.common.proxy;

import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.internal.ClientRunnable;
import com.teamwizardry.refraction.common.core.DispenserScrewDriverBehavior;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

public class CommonProxy {

	public void init() {
		Utils.HANDLER = new RefractionInternalHandler();
		DispenserBlock.registerBehavior(com.teamwizardry.refraction.init.ModItems.SCREW_DRIVER.get(), new DispenserScrewDriverBehavior());
	}

	public void runIfClient(ClientRunnable runnable) {
	}

	public Level getWorld() {
		return null;
	}
}
