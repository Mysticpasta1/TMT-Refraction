package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.api.internal.ClientRunnable;
import com.teamwizardry.refraction.common.proxy.RefractionInternalHandler;

import javax.annotation.Nonnull;

/**
 * Physical-client variant of {@link RefractionInternalHandler}. It keeps the server-side
 * {@code fireLaserPacket} behaviour (the integrated server and client share {@code Utils.HANDLER},
 * and beams only ever spawn server-side) while actually executing client runnables.
 */
public final class ClientInternalHandler extends RefractionInternalHandler {

	@Override
	public void runIfClient(@Nonnull ClientRunnable runnable) {
		runnable.run();
	}
}
