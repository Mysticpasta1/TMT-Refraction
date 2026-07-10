package com.teamwizardry.refraction.common.core;

import com.teamwizardry.refraction.api.ConfigValues;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RefractionConfig {

    private RefractionConfig() {}

    public static final ForgeConfigSpec COMMON;

    // Beam
    public static final ForgeConfigSpec.IntValue BEAM_RANGE;
    public static final ForgeConfigSpec.IntValue DISTANCE_LOSS;
    public static final ForgeConfigSpec.IntValue BEAM_BOUNCE_LIMIT;
    public static final ForgeConfigSpec.IntValue BEAM_PARTICLE_LIFE;
    public static final ForgeConfigSpec.IntValue BEAM_EFFECT_TRIGGER_CHANCE;
    public static final ForgeConfigSpec.BooleanValue ADDITIVE_BLENDING;
    public static final ForgeConfigSpec.BooleanValue USE_FLAT_BEAM_TEXTURE;

    // Source strengths
    public static final ForgeConfigSpec.IntValue SOLAR_ALPHA;
    public static final ForgeConfigSpec.IntValue GLOWSTONE_ALPHA;
    public static final ForgeConfigSpec.IntValue ELECTRIC_ALPHA;
    public static final ForgeConfigSpec.IntValue GLOWSTONE_FUEL_EXPIRE_DELAY;

    // Energy
    public static final ForgeConfigSpec.IntValue MAX_TESLA;
    public static final ForgeConfigSpec.IntValue TESLA_PER_TICK;

    // Disco ball
    public static final ForgeConfigSpec.IntValue DISCO_BALL_BEAM_BOUNCE_LIMIT;

    // Beam harm
    public static final ForgeConfigSpec.BooleanValue ALL_BEAM_HARM_PLAYERS;
    public static final ForgeConfigSpec.BooleanValue ALL_BEAM_HARM_NON_PLAYERS;

    // Armor reflection
    public static final ForgeConfigSpec.DoubleValue PLAYER_BEAM_REFLECT_STRENGTH_DIVSION;

    // Misc
    public static final ForgeConfigSpec.BooleanValue DISABLE_PHOTON_CANNON;

    // Optics
    public static final ForgeConfigSpec.DoubleValue AIR_IOR;
    public static final ForgeConfigSpec.DoubleValue GLASS_IOR;
    public static final ForgeConfigSpec.DoubleValue RED_IOR;
    public static final ForgeConfigSpec.DoubleValue GREEN_IOR;
    public static final ForgeConfigSpec.DoubleValue BLUE_IOR;

    // Fail chances
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_GREEN;
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_YELLOW;
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_RED;
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_PINK;
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_PURPLE;
    public static final ForgeConfigSpec.IntValue EXTRA_FAIL_CHANCE_ITEM_SMELTING;

    // Cross-mod integration
    public static final ForgeConfigSpec.DoubleValue ENERGY_PER_POTENCY;
    public static final ForgeConfigSpec.DoubleValue JOULES_PER_POTENCY;
    public static final ForgeConfigSpec.DoubleValue MANA_PER_POTENCY;
    public static final ForgeConfigSpec.IntValue TINKERS_MIN_TEMPERATURE;
    public static final ForgeConfigSpec.IntValue TINKERS_MAX_TEMPERATURE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Beam settings").push("beam");
        BEAM_RANGE = builder
                .comment("How far a beam can travel.")
                .defineInRange("beam_range", 128, 1, 1024);
        DISTANCE_LOSS = builder
                .comment("Factor to multiply the potency-over-distance falloff by.")
                .defineInRange("distance_loss", 1, 0, 100);
        BEAM_BOUNCE_LIMIT = builder
                .comment("Absolute maximum times a beam may bounce/reflect (infinite-loop guard).")
                .defineInRange("beam_bounce_limit", 50, 1, 1000);
        BEAM_PARTICLE_LIFE = builder
                .comment("Visual lifetime of beam particles in ticks.")
                .defineInRange("beam_particle_life", 1, 0, 100);
        BEAM_EFFECT_TRIGGER_CHANCE = builder
                .comment("1-in-X chance the strongest laser triggers beam effects.")
                .defineInRange("beam_effect_trigger_chance", 10, 1, 1000);
        ADDITIVE_BLENDING = builder
                .comment("Render beams with additive blending.")
                .define("additive_blending", true);
        USE_FLAT_BEAM_TEXTURE = builder
                .comment("Use the flat minimalistic beam texture.")
                .define("use_flat_beam_texture", false);
        builder.pop();

        builder.comment("Source strength settings (max 255)").push("sources");
        SOLAR_ALPHA = builder
                .comment("Strength the sun provides to magnifiers.")
                .defineInRange("solar_alpha", 16, 0, 255);
        GLOWSTONE_ALPHA = builder
                .comment("Strength glowstone provides to the glowstone laser.")
                .defineInRange("glowstone_alpha", 64, 0, 255);
        ELECTRIC_ALPHA = builder
                .comment("Strength electricity provides to the electric laser.")
                .defineInRange("electric_alpha", 64, 0, 255);
        GLOWSTONE_FUEL_EXPIRE_DELAY = builder
                .comment("How long glowstone fuel lasts in the glowstone laser (ticks).")
                .defineInRange("glowstone_fuel_expire_delay", 500, 1, 10000);
        builder.pop();

        builder.comment("Energy (Forge Energy) settings").push("energy");
        MAX_TESLA = builder
                .comment("Max energy stored in the electric laser.")
                .defineInRange("max_tesla", 100000, 1, 10000000);
        TESLA_PER_TICK = builder
                .comment("Energy per tick required to feed the electric laser.")
                .defineInRange("tesla_per_tick", 50, 1, 100000);
        builder.pop();

        builder.comment("Disco ball").push("disco_ball");
        DISCO_BALL_BEAM_BOUNCE_LIMIT = builder
                .comment("Disco ball bounce/reflect limit.")
                .defineInRange("disco_ball_beam_bounce_limit", 2, 1, 100);
        builder.pop();

        builder.comment("Beam harm settings").push("harm");
        ALL_BEAM_HARM_PLAYERS = builder
                .comment("Walking through a beam sets players on fire.")
                .define("all_beam_harm_players", true);
        ALL_BEAM_HARM_NON_PLAYERS = builder
                .comment("Walking through a beam sets non-players on fire.")
                .define("all_beam_harm_non_players", true);
        builder.pop();

        builder.comment("Armor reflection").push("armor");
        PLAYER_BEAM_REFLECT_STRENGTH_DIVSION = builder
                .comment("Divisor applied to a beam reflected off full reflective-alloy armor.")
                .defineInRange("player_beam_reflect_strength_division", 1.4, 0.1, 100.0);
        builder.pop();

        builder.comment("Miscellaneous").push("misc");
        DISABLE_PHOTON_CANNON = builder
                .comment("Completely removes the photon cannon from the game.")
                .define("disable_photon_cannon", false);
        builder.pop();

        builder.comment("Optics / index of refraction").push("optics");
        AIR_IOR = builder
                .comment("Index of refraction of air.")
                .defineInRange("air_ior", 1.0, 0.01, 10.0);
        GLASS_IOR = builder
                .comment("Index of refraction of glass.")
                .defineInRange("glass_ior", 1.2, 0.01, 10.0);
        RED_IOR = builder
                .comment("Index of refraction of red light.")
                .defineInRange("red_ior", 0.6, 0.01, 10.0);
        GREEN_IOR = builder
                .comment("Index of refraction of green light.")
                .defineInRange("green_ior", 0.4, 0.01, 10.0);
        BLUE_IOR = builder
                .comment("Index of refraction of blue light.")
                .defineInRange("blue_ior", 0.2, 0.01, 10.0);
        builder.pop();

        builder.comment("Effect fail chances").push("fail_chances");
        EXTRA_FAIL_CHANCE_GREEN = builder
                .comment("1-in-X failure chance for green beam effects.")
                .defineInRange("extra_fail_chance_green", 1, 1, 1000);
        EXTRA_FAIL_CHANCE_YELLOW = builder
                .comment("1-in-X failure chance for yellow beam effects.")
                .defineInRange("extra_fail_chance_yellow", 10, 1, 1000);
        EXTRA_FAIL_CHANCE_RED = builder
                .comment("1-in-X failure chance for red beam effects.")
                .defineInRange("extra_fail_chance_red", 1, 1, 1000);
        EXTRA_FAIL_CHANCE_PINK = builder
                .comment("1-in-X failure chance for pink beam effects.")
                .defineInRange("extra_fail_chance_pink", 1, 1, 1000);
        EXTRA_FAIL_CHANCE_PURPLE = builder
                .comment("1-in-X failure chance for purple beam effects.")
                .defineInRange("extra_fail_chance_purple", 5, 1, 1000);
        EXTRA_FAIL_CHANCE_ITEM_SMELTING = builder
                .comment("1-in-X failure chance for item smelting via beam.")
                .defineInRange("extra_fail_chance_item_smelting", 100, 1, 10000);
        builder.pop();

        builder.comment("Cross-mod integration. Each section only applies when the mod is installed.").push("integration");
        ENERGY_PER_POTENCY = builder
                .comment("Forge Energy inserted per point of beam potency per tick.",
                        "Keep below tesla_per_tick / electric_alpha (50/64 by default) so an electric",
                        "laser cannot be wired into a loop that generates more energy than it burns.")
                .defineInRange("energy_per_potency", 0.5, 0.0, 64.0);
        JOULES_PER_POTENCY = builder
                .comment("Mekanism Joules fed to a laser receptor per point of beam potency per tick.")
                .defineInRange("joules_per_potency", 0.2, 0.0, 64.0);
        MANA_PER_POTENCY = builder
                .comment("Botania mana per point of beam potency per tick. 0.04 makes a full-strength",
                        "beam worth about 10 mana/tick, comparable to a few endoflames.")
                .defineInRange("mana_per_potency", 0.04, 0.0, 16.0);
        TINKERS_MIN_TEMPERATURE = builder
                .comment("Tinkers' temperature a barely-lit red beam sustains. Solid fuel is 800.")
                .defineInRange("tinkers_min_temperature", 800, 1, 10000);
        TINKERS_MAX_TEMPERATURE = builder
                .comment("Tinkers' temperature a full-strength red beam sustains. Blazing blood is 1500.")
                .defineInRange("tinkers_max_temperature", 1500, 1, 10000);
        builder.pop();

        COMMON = builder.build();
    }

    @SubscribeEvent
    public static void onModConfigEvent(final ModConfigEvent event) {
        ForgeConfigSpec spec = COMMON;
        if (spec == null || !spec.isLoaded())
            return;

        ConfigValues.BEAM_RANGE = BEAM_RANGE.get();
        ConfigValues.DISTANCE_LOSS = DISTANCE_LOSS.get();
        ConfigValues.BEAM_BOUNCE_LIMIT = BEAM_BOUNCE_LIMIT.get();
        ConfigValues.BEAM_PARTICLE_LIFE = BEAM_PARTICLE_LIFE.get();
        ConfigValues.BEAM_EFFECT_TRIGGER_CHANCE = BEAM_EFFECT_TRIGGER_CHANCE.get();
        ConfigValues.ADDITIVE_BLENDING = ADDITIVE_BLENDING.get();
        ConfigValues.USE_FLAT_BEAM_TEXTURE = USE_FLAT_BEAM_TEXTURE.get();

        ConfigValues.SOLAR_ALPHA = SOLAR_ALPHA.get();
        ConfigValues.GLOWSTONE_ALPHA = GLOWSTONE_ALPHA.get();
        ConfigValues.ELECTRIC_ALPHA = ELECTRIC_ALPHA.get();
        ConfigValues.GLOWSTONE_FUEL_EXPIRE_DELAY = GLOWSTONE_FUEL_EXPIRE_DELAY.get();

        ConfigValues.MAX_TESLA = MAX_TESLA.get();
        ConfigValues.TESLA_PER_TICK = TESLA_PER_TICK.get();

        ConfigValues.DISCO_BALL_BEAM_BOUNCE_LIMIT = DISCO_BALL_BEAM_BOUNCE_LIMIT.get();

        ConfigValues.ALL_BEAM_HARM_PLAYERS = ALL_BEAM_HARM_PLAYERS.get();
        ConfigValues.ALL_BEAM_HARM_NON_PLAYERS = ALL_BEAM_HARM_NON_PLAYERS.get();

        ConfigValues.PLAYER_BEAM_REFLECT_STRENGTH_DIVSION = PLAYER_BEAM_REFLECT_STRENGTH_DIVSION.get();

        ConfigValues.DISABLE_PHOTON_CANNON = DISABLE_PHOTON_CANNON.get();

        ConfigValues.AIR_IOR = AIR_IOR.get();
        ConfigValues.GLASS_IOR = GLASS_IOR.get();
        ConfigValues.RED_IOR = RED_IOR.get();
        ConfigValues.GREEN_IOR = GREEN_IOR.get();
        ConfigValues.BLUE_IOR = BLUE_IOR.get();

        ConfigValues.EXTRA_FAIL_CHANCE_GREEN = EXTRA_FAIL_CHANCE_GREEN.get();
        ConfigValues.EXTRA_FAIL_CHANCE_YELLOW = EXTRA_FAIL_CHANCE_YELLOW.get();
        ConfigValues.EXTRA_FAIL_CHANCE_RED = EXTRA_FAIL_CHANCE_RED.get();
        ConfigValues.EXTRA_FAIL_CHANCE_PINK = EXTRA_FAIL_CHANCE_PINK.get();
        ConfigValues.EXTRA_FAIL_CHANCE_PURPLE = EXTRA_FAIL_CHANCE_PURPLE.get();
        ConfigValues.EXTRA_FAIL_CHANCE_ITEM_SMELTING = EXTRA_FAIL_CHANCE_ITEM_SMELTING.get();

        ConfigValues.ENERGY_PER_POTENCY = ENERGY_PER_POTENCY.get();
        ConfigValues.JOULES_PER_POTENCY = JOULES_PER_POTENCY.get();
        ConfigValues.MANA_PER_POTENCY = MANA_PER_POTENCY.get();
        ConfigValues.TINKERS_MIN_TEMPERATURE = TINKERS_MIN_TEMPERATURE.get();
        ConfigValues.TINKERS_MAX_TEMPERATURE = TINKERS_MAX_TEMPERATURE.get();
    }
}
