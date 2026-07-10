package com.teamwizardry.refraction.api;

/**
 * @author WireSegal
 *
 * <p>Ported off LibrarianLib's annotation-driven config. The values below are the former defaults;
 * to make them user-configurable again, bind them to a {@link net.minecraftforge.common.ForgeConfigSpec}
 * in a {@code RefractionConfig} class registered via
 * {@code ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, spec)} and copy the parsed
 * values into these fields on {@code ModConfigEvent}.</p>
 */
public final class ConfigValues {
	/** How far a beam can travel. */
	public static int BEAM_RANGE = 128;
	/** Factor to multiply the potency-over-distance falloff by. */
	public static int DISTANCE_LOSS = 1;
	/** Strength the sun provides to magnifiers (max 255). */
	public static int SOLAR_ALPHA = 16;
	/** Strength glowstone provides to the glowstone laser (max 255). */
	public static int GLOWSTONE_ALPHA = 64;
	/** Strength electricity provides to the electric laser (max 255). */
	public static int ELECTRIC_ALPHA = 64;
	/** How long glowstone fuel lasts in the glowstone laser. */
	public static int GLOWSTONE_FUEL_EXPIRE_DELAY = 500;
	/** Max energy stored in the electric laser (formerly Tesla). */
	public static int MAX_TESLA = 100000;
	/** Energy per tick required to feed the electric laser. */
	public static int TESLA_PER_TICK = 50;
	/** Visual lifetime of beam particles. */
	public static int BEAM_PARTICLE_LIFE = 1;
	/** Disco ball bounce/reflect limit. */
	public static int DISCO_BALL_BEAM_BOUNCE_LIMIT = 2;
	/** Absolute maximum times a beam may bounce/reflect (infinite-loop guard). */
	public static int BEAM_BOUNCE_LIMIT = 50;
	/** Walking through a beam sets players on fire. */
	public static boolean ALL_BEAM_HARM_PLAYERS = true;
	/** Walking through a beam sets non-players on fire. */
	public static boolean ALL_BEAM_HARM_NON_PLAYERS = true;
	/** Divisor applied to a beam reflected off full reflective-alloy armor. */
	public static double PLAYER_BEAM_REFLECT_STRENGTH_DIVSION = 1.4;
	/** Completely removes the photon cannon from the game. */
	public static boolean DISABLE_PHOTON_CANNON = false;
	/** Render beams with additive blending. */
	public static boolean ADDITIVE_BLENDING = true;
	/** Use the flat minimalistic beam texture. */
	public static boolean USE_FLAT_BEAM_TEXTURE = false;

	/** Index of refraction of air. */
	public static double AIR_IOR = 1;
	/** Index of refraction of glass. */
	public static double GLASS_IOR = 1.2;
	/** Index of refraction of red light. */
	public static double RED_IOR = 0.6;
	/** Index of refraction of green light. */
	public static double GREEN_IOR = 0.4;
	/** Index of refraction of blue light. */
	public static double BLUE_IOR = 0.2;

	/** 1-in-X chance the strongest laser triggers beam effects. */
	public static int BEAM_EFFECT_TRIGGER_CHANCE = 10;
	public static int EXTRA_FAIL_CHANCE_GREEN = 1;
	public static int EXTRA_FAIL_CHANCE_YELLOW = 10;
	public static int EXTRA_FAIL_CHANCE_RED = 1;
	public static int EXTRA_FAIL_CHANCE_PINK = 1;
	public static int EXTRA_FAIL_CHANCE_PURPLE = 5;
	public static int EXTRA_FAIL_CHANCE_ITEM_SMELTING = 100;

	/**
	 * Forge Energy inserted per point of beam potency per tick.
	 *
	 * <p>Must stay below {@code TESLA_PER_TICK / ELECTRIC_ALPHA} (by default {@code 50/64 ≈ 0.78}) or
	 * an electric laser aimed into an energy acceptor that feeds it back produces more energy than it
	 * consumes.</p>
	 */
	public static double ENERGY_PER_POTENCY = 0.5;
	/** Mekanism Joules per point of beam potency per tick, fed to a laser receptor. */
	public static double JOULES_PER_POTENCY = 0.2;
	/** Botania mana per point of beam potency per tick. */
	public static double MANA_PER_POTENCY = 0.04;
	/** Lowest Tinkers' temperature a red beam can sustain (Tinkers' solid fuel is 800). */
	public static int TINKERS_MIN_TEMPERATURE = 800;
	/** Highest Tinkers' temperature a red beam can sustain (Tinkers' blazing blood is 1500). */
	public static int TINKERS_MAX_TEMPERATURE = 1500;

	private ConfigValues() {
	}
}
