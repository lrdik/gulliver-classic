package com.lrdik.gulliverclassic;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue MIN_SCALE = BUILDER
            .comment("Minimum allowed entity scale (classic Gulliver is 0.125 = 1/8 size).")
            .defineInRange("minScale", 0.125, 0.0625, 1.0);

    public static final ModConfigSpec.DoubleValue MAX_SCALE = BUILDER
            .comment("Maximum allowed entity scale (classic Gulliver is 8.0 = 8x size).")
            .defineInRange("maxScale", 8.0, 1.0, 16.0);

    public static final ModConfigSpec.BooleanValue SMOOTH_SIZE_TRANSITIONS = BUILDER
            .comment("Smoothly animate growth and shrinking instead of snapping instantly.")
            .define("smoothSizeTransitions", true);

    public static final ModConfigSpec.BooleanValue ENABLE_PAPER_GLIDING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to glide by holding paper and catch thermal updrafts over fire/campfires.")
            .define("enablePaperGliding", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SLIME_CLIMBING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to climb walls while holding a slimeball.")
            .define("enableSlimeClimbing", true);

    public static final ModConfigSpec.BooleanValue ENABLE_STRING_RIDING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to mount larger mobs by right-clicking them with string.")
            .define("enableStringRiding", true);

    public static final ModConfigSpec.BooleanValue ENABLE_MOUNT_STEERING = BUILDER
            .comment("Allow tiny riders to steer any ridden mob (including 3D flight on bats/parrots/bees/phantoms, wall-climbing on spiders, and gliding on chickens) by holding string or the mob's favorite food.")
            .define("enableMountSteering", true);

    public static final ModConfigSpec.DoubleValue FLIGHT_STAMINA_SECONDS = BUILDER
            .comment("Base flight stamina duration in seconds for ridden flying mobs before they tire and glide down to rest (0 = infinite).")
            .defineInRange("flightStaminaSeconds", 15.0, 0.0, 120.0);

    public static final ModConfigSpec.BooleanValue ENABLE_FISHING_GRAPPLE = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to use a fishing rod as a grappling hook.")
            .define("enableFishingGrapple", true);

    public static final ModConfigSpec.BooleanValue ENABLE_LILY_PAD_RAFT = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to float and paddle across water while holding a lily pad.")
            .define("enableLilyPadRaft", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_STOMPING = BUILDER
            .comment("Allow giant entities (scale >= 2.0) to stomp much smaller entities.")
            .define("enableGiantStomping", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_TRAMPLING = BUILDER
            .comment("Allow giant entities (scale >= 2.0) to trample farmland, crops, grass, and flowers underfoot.")
            .define("enableGiantTrampling", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_GRAB_THROW = BUILDER
            .comment("Allow giant players (scale >= 2.0) to sneak + right-click smaller mobs with an empty hand to pick them up, and left-click to throw them. (Frozen/disabled by default for now)")
            .define("enableGiantGrabThrow", false);

    public static final ModConfigSpec.BooleanValue ENABLE_TINY_PREDATORS = BUILDER
            .comment("Untamed cats, ocelots, foxes, and chickens hunt tiny players (scale <= 0.5).")
            .define("enableTinyPredators", true);

    public static final ModConfigSpec.BooleanValue ENABLE_TINY_GRASS_STEALTH = BUILDER
            .comment("Tiny players (scale <= 0.5) become much harder for mobs to detect when hiding in grass, ferns, flowers, or crops.")
            .define("enableTinyGrassStealth", true);

    public static final ModConfigSpec.BooleanValue ENABLE_TINY_WOOL_SLEEP = BUILDER
            .comment("Tiny players (scale <= 0.5) cannot use huge regular beds, and instead sleep on wool blocks or carpets.")
            .define("enableTinyWoolSleep", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
