package com.teamwizardry.refraction.client;

import com.teamwizardry.refraction.client.gui.book.GuideBookScreen;
import com.teamwizardry.refraction.client.gui.builder.GuiBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The only door from common code into a client screen.
 *
 * <p>Callers must guard on {@code level.isClientSide} and then call these methods <em>directly</em>.
 * Java resolves a class on first use, so on a dedicated server this class — and the {@code Screen}
 * subclasses it names — is never loaded. Do <b>not</b> reach for
 * {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> new SomeScreen())}: the lambda
 * captures the screen type in the enclosing class's constant pool, and Forge's dist cleaner then
 * blows up the moment that enclosing class is loaded on a server. That is exactly what stopped this
 * mod from booting a dedicated server.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class ClientScreens {

	public static void openGuideBook() {
		Minecraft.getInstance().setScreen(new GuideBookScreen());
	}

	public static void openBuilder(BlockPos pos) {
		Minecraft.getInstance().setScreen(new GuiBuilder(pos));
	}

	private ClientScreens() {
	}
}
