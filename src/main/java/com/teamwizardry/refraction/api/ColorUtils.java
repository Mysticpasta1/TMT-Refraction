package com.teamwizardry.refraction.api;

import java.awt.Color;

/**
 * Small colour helpers, replacing LibrarianLib's {@code utilities.client.ColorUtils}.
 */
public final class ColorUtils {

	private ColorUtils() {
	}

	/**
	 * Pulses a colour's brightness with a slow sine wave driven by wall-clock time, so tinted items
	 * (ammo cartridges, grenades, the photon cannon) subtly shimmer. Client-only in effect but pure
	 * (no client-only types), so it can live in the common API.
	 */
	/**
	 * Tolerant per-channel colour compare (alpha ignored). Beam colours must never be gated on
	 * exact equality: {@code MultipleBeamTile}'s integer HSB round-trip shifts non-fully-saturated
	 * channels by ±1, so machines that require a specific colour use this with a small tolerance
	 * (12, matching {@code TileBuilder}'s pink check).
	 */
	public static boolean matchesIgnoringAlpha(Color a, Color b, int tolerance) {
		return Math.abs(a.getRed() - b.getRed()) <= tolerance
				&& Math.abs(a.getGreen() - b.getGreen()) <= tolerance
				&& Math.abs(a.getBlue() - b.getBlue()) <= tolerance;
	}

	public static Color pulseColor(Color color) {
		float pulse = (float) ((Math.sin(System.currentTimeMillis() / 200.0) + 1) / 2.0);
		float factor = 0.75f + 0.25f * pulse;
		float[] comps = color.getRGBColorComponents(null);
		return new Color(
				Math.min(1f, comps[0] * factor),
				Math.min(1f, comps[1] * factor),
				Math.min(1f, comps[2] * factor));
	}
}
