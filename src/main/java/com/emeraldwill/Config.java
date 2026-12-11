package com.emeraldwill;

import net.minecraftforge.common.ForgeConfigSpec;

public class Config {
    public static final ForgeConfigSpec SPEC;

    /** Resolve points a player must earn (by standing firm in fear) before a ring comes for them. */
    public static final ForgeConfigSpec.DoubleValue RESOLVE_THRESHOLD;
    /** Will (0-100) a new Lantern starts with. */
    public static final ForgeConfigSpec.DoubleValue STARTING_WILL;
    /** Base lifetime of hard-light constructs in seconds (scaled by Will). */
    public static final ForgeConfigSpec.IntValue CONSTRUCT_SECONDS;
    /** Longest hard-light bridge in blocks at max Will. */
    public static final ForgeConfigSpec.IntValue MAX_BRIDGE_LENGTH;
    /** Lets creative-mode players bind a dormant ring from the creative tab (for testing). */
    public static final ForgeConfigSpec.BooleanValue CREATIVE_BINDING;
    /** Ring charge regained per second at 0 Will (adds up to +1.0 more at 100 Will). */
    public static final ForgeConfigSpec.DoubleValue BASE_RECHARGE_PER_SECOND;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("ring");
        RESOLVE_THRESHOLD = b.comment("Resolve needed before a ring seeks the player. Resolve comes from holding your ground while afraid.")
                .defineInRange("resolveThreshold", 300.0, 20.0, 100000.0);
        STARTING_WILL = b.comment("Will a freshly chosen Lantern starts with (0-100).")
                .defineInRange("startingWill", 35.0, 0.0, 100.0);
        BASE_RECHARGE_PER_SECOND = b.comment("Passive charge regained per second at 0 Will. High Will adds up to +1.0 per second.")
                .defineInRange("baseRechargePerSecond", 0.4, 0.0, 10.0);
        CREATIVE_BINDING = b.comment("Allow creative players to bind a dormant ring from the creative tab.")
                .define("creativeBinding", true);
        b.pop();
        b.push("constructs");
        CONSTRUCT_SECONDS = b.comment("Base lifetime of hard-light blocks in seconds. Scaled 0.5x-1.5x by Will.")
                .defineInRange("constructSeconds", 40, 5, 600);
        MAX_BRIDGE_LENGTH = b.comment("Longest bridge, reached at 100 Will.")
                .defineInRange("maxBridgeLength", 40, 8, 128);
        b.pop();
        SPEC = b.build();
    }
}
