package com.teamwizardry.refraction.api.internal;


/**
 * @author WireSegal
 *
 * <p>1.20.1: {@code @SideOnly(Side.CLIENT)} -> {@code @OnlyIn(Dist.CLIENT)}.</p>
 */
@FunctionalInterface
public interface ClientRunnable {
		void run();
}
