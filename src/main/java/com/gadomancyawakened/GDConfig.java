package com.gadomancyawakened;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings that can change while the game runs (config/gadomancyawakened-common.toml). The server's copy decides. */
public final class GDConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue FAMILIAR_UPKEEP;
    public static final ModConfigSpec.DoubleValue FAMILIAR_UPKEEP_VIS;
    public static final ModConfigSpec.IntValue FAMILIAR_UPKEEP_TICKS;
    public static final ModConfigSpec.IntValue FAMILIAR_RETRY_TICKS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Upkeep of a worn Ethereal Familiar. Off by default, as the original had none.").push("familiar_upkeep");
        FAMILIAR_UPKEEP = b.comment("A worn familiar draws vis from the aura around its wearer, and rests while the aura has too little.")
                .define("enabled", false);
        FAMILIAR_UPKEEP_VIS = b.comment("Vis it draws each time.").defineInRange("vis", 1.0, 0.01, 1000.0);
        FAMILIAR_UPKEEP_TICKS = b.comment("Ticks one draw lasts. 20 ticks are a second.").defineInRange("period_ticks", 200, 1, 72000);
        FAMILIAR_RETRY_TICKS = b.comment("Ticks a resting familiar waits before it tries again.").defineInRange("retry_ticks", 20, 1, 72000);
        b.pop();
        SPEC = b.build();
    }

    private GDConfig() {
    }
}
