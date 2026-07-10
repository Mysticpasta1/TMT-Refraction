package com.teamwizardry.refraction.api.internal;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * @author WireSegal
 *
 * <p>1.20.1: {@code @SideOnly(Side.CLIENT)} -> {@code @OnlyIn(Dist.CLIENT)}.</p>
 */
@FunctionalInterface
public interface ClientRunnable {
	@OnlyIn(Dist.CLIENT)
	void run();
}
