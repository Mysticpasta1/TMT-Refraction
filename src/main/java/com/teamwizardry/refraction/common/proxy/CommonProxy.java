package com.teamwizardry.refraction.common.proxy;

import com.teamwizardry.refraction.api.Utils;
import com.teamwizardry.refraction.api.internal.ClientRunnable;
import net.minecraft.world.level.Level;

public class CommonProxy {

	public void init() {
		Utils.HANDLER = new RefractionInternalHandler();
	}

	public void runIfClient(ClientRunnable runnable) {
	}

	public Level getWorld() {
		return null;
	}
}
