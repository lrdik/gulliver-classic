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

    public static final ModConfigSpec.BooleanValue RESET_SIZE_ON_DEATH = BUILDER
            .comment("If true, dying resets your permanent base size back to 1.0x. If false (default), Eternal Elixirs persist after death until cured with an Equilibrium Antidote.")
            .define("resetSizeOnDeath", false);

    public static final ModConfigSpec.BooleanValue ENABLE_PAPER_GLIDING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to glide by holding paper and catch thermal updrafts over fire/campfires/lava.")
            .define("enablePaperGliding", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SLIME_CLIMBING = BUILDER
            .comment("Allow tiny players (scale <= 0.5) to climb and cling to walls while holding a slimeball.")
            .define("enableSlimeClimbing", true);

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

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_GROUND_SLAM = BUILDER
            .comment("Allow giant players (scale >= 2.0) landing from a height while holding Shift to unleash a shockwave that damages and launches nearby mobs.")
            .define("enableGiantGroundSlam", true);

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

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_HAY_SLEEP = BUILDER
            .comment("Giant players (scale >= 2.0) cannot use tiny regular beds, and instead sleep on a size-scaled Hay Bale mattress (2x4 at 2x, 3x8 at 4x, 5x15 at 8x).")
            .define("enableGiantHaySleep", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SIZE_SOUNDS = BUILDER
            .comment("Scale entity voice, footstep, eating, and hurt sound pitch & volume based on entity size.")
            .define("enableSizeSounds", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_FOOTSTEPS = BUILDER
            .comment("Giants (scale >= 2.0) produce deep booming footsteps, landing thuds, and ground dust particles.")
            .define("enableGiantFootsteps", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_CAMERA_SHAKE = BUILDER
            .comment("Subtle camera rumble when a giant walks or lands nearby.")
            .define("enableGiantCameraShake", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SIZE_METABOLISM = BUILDER
            .comment("Tiny players get much more food value from snacks and lose hunger slowly; giants burn more hunger while sprinting.")
            .define("enableSizeMetabolism", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SIZE_PHYSICS = BUILDER
            .comment("Scale knockback, explosion blast push, thorny plant damage (cacti/berry bushes), and flowing water current push with size.")
            .define("enableSizePhysics", true);

    public static final ModConfigSpec.BooleanValue ENABLE_SIZE_MINING_SPEED = BUILDER
            .comment("Softly scale block mining speed with size (giants mine +20% to +60% faster, tiny players -14% to -40% slower).")
            .define("enableSizeMiningSpeed", true);

    public static final ModConfigSpec.BooleanValue ENABLE_ANTI_SUFFOCATION = BUILDER
            .comment("Pause growth safely when a shrinking potion expires inside a tight tunnel until there is enough headroom.")
            .define("enableAntiSuffocation", true);

    public static final ModConfigSpec.BooleanValue ENABLE_CHEST_LOOT = BUILDER
            .comment("Add Gulliver Classic brews, potions, and elixirs to dungeon, mineshaft, temple, and witch chest loot tables.")
            .define("enableChestLoot", true);

    public static final ModConfigSpec.BooleanValue ENABLE_WEATHER_WIND = BUILDER
            .comment("Rain, snow, and thunderstorms create wind gusts that push tiny players (especially while gliding on Paper).")
            .define("enableWeatherWind", true);

    public static final ModConfigSpec.BooleanValue ENABLE_HONEY_AND_COBWEBS = BUILDER
            .comment("Tiny players can climb honey blocks without slimeballs and stick harder in cobwebs; giants tear straight through cobwebs.")
            .define("enableHoneyAndCobwebs", true);

    public static final ModConfigSpec.BooleanValue ENABLE_WANDERING_TRADER_DEALS = BUILDER
            .comment("Allow Wandering Traders to sell Gulliver brews, extreme Tier III potions, and permanent size elixirs.")
            .define("enableWanderingTraderDeals", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_CLEAVE = BUILDER
            .comment("Giant players (scale >= 2.0) perform wide sweeping cleave attacks that hit nearby enemies in front of them.")
            .define("enableGiantCleave", true);

    public static final ModConfigSpec.BooleanValue ENABLE_GIANT_3X3_MINING = BUILDER
            .comment("Giant players (scale >= 4.0) mine a 3x3 area matching their held tool (hold Shift to mine a single block).")
            .define("enableGiant3x3Mining", true);

    public static final ModConfigSpec.BooleanValue ENABLE_WILD_SCALED_MOBS = BUILDER
            .comment("Allow naturally spawning non-boss mobs to rarely appear as tiny or giant variants (disabled by default).")
            .define("enableWildScaledMobs", false);

    public static final ModConfigSpec.DoubleValue WILD_SCALED_MOB_CHANCE = BUILDER
            .comment("Spawn chance for wild tiny/giant mobs when enableWildScaledMobs is true (0.04 = 4%).")
            .defineInRange("wildScaledMobChance", 0.04, 0.0, 0.5);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
