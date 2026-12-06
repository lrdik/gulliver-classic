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

    public static final ModConfigSpec.BooleanValue ENABLE_PAPER_GLIDING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to glide by holding paper.")
            .define("enablePaperGliding", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SLIME_CLIMBING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to climb walls while holding a slimeball.")
            .define("enableSlimeClimbing", true);

    public static final ModConfigSpec.BooleanValue ENABLE_STRING_RIDING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to mount larger mobs by right-clicking them with string.")
            .define("enableStringRiding", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_STOMPING = BUILDER
            .comment("Allow giant entities (scale >= 2.0) to stomp much smaller entities.")
            .define("enableGiantStomping", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
