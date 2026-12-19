/* Forge adaptation of ToroHealth-Continued configuration, GPL-3.0-only. */
package net.kairost.torohealth;

import net.minecraftforge.common.ForgeConfigSpec;

final class ClientConfig {
    enum Anchor { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }
    enum Frame { LIGHT, HEAVY }
    enum Change { NONE, LAST, CUMULATIVE }
    enum Visibility { NONE, WHEN_HOLDING_WEAPON, ALWAYS }

    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED, HUD, PORTRAIT, HUD_HURT, PARTICLES,
            PARTICLE_BRIGHT, WORLD_BRIGHT, WORLD_TARGET, WORLD_HURT;
    static final ForgeConfigSpec.IntValue HUD_DISTANCE, HUD_DELAY, HUD_X, HUD_Y, PARTICLE_DISTANCE,
            DAMAGE_COLOR, HEAL_COLOR, WORLD_DISTANCE, FRIEND, FRIEND_TRAIL, FOE, FOE_TRAIL;
    static final ForgeConfigSpec.DoubleValue HUD_SCALE;
    static final ForgeConfigSpec.EnumValue<Anchor> ANCHOR;
    static final ForgeConfigSpec.EnumValue<Frame> FRAME;
    static final ForgeConfigSpec.EnumValue<Change> CHANGE;
    static final ForgeConfigSpec.EnumValue<Visibility> WORLD;

    static {
        var b = new ForgeConfigSpec.Builder();
        ENABLED = b.define("enabled", true);
        b.push("hud");
        HUD = b.define("enabled", true);
        PORTRAIT = b.define("showEntity", true);
        FRAME = b.defineEnum("frameStyle", Frame.LIGHT);
        CHANGE = b.defineEnum("healthChange", Change.LAST);
        HUD_HURT = b.define("onlyWhenHurt", false);
        HUD_DISTANCE = b.defineInRange("distance", 128, 4, 128);
        HUD_DELAY = b.defineInRange("hideDelayTicks", 20, 0, 200);
        ANCHOR = b.defineEnum("anchor", Anchor.TOP_LEFT);
        HUD_X = b.defineInRange("xMargin", 2, 0, 1000);
        HUD_Y = b.defineInRange("yMargin", 2, 0, 1000);
        HUD_SCALE = b.defineInRange("scale", 1.0, 0.5, 3.0);
        b.pop().push("particles");
        PARTICLES = b.define("enabled", true);
        PARTICLE_BRIGHT = b.define("fullBright", false);
        PARTICLE_DISTANCE = b.defineInRange("distance", 64, 4, 128);
        DAMAGE_COLOR = color(b, "damageColor", 0xFF0000);
        HEAL_COLOR = color(b, "healColor", 0x00FF00);
        b.pop().push("worldBars");
        WORLD = b.defineEnum("visibility", Visibility.NONE);
        WORLD_BRIGHT = b.define("fullBright", false);
        WORLD_TARGET = b.define("onlyWhenLookingAt", false);
        WORLD_HURT = b.define("onlyWhenHurt", false);
        WORLD_DISTANCE = b.defineInRange("distance", 64, 4, 128);
        b.pop().push("barColors");
        FRIEND = color(b, "friendColor", 0x00FF00);
        FRIEND_TRAIL = color(b, "friendTrailColor", 0x008000);
        FOE = color(b, "foeColor", 0xFF0000);
        FOE_TRAIL = color(b, "foeTrailColor", 0x800000);
        b.pop();
        SPEC = b.build();
    }

    private static ForgeConfigSpec.IntValue color(ForgeConfigSpec.Builder b, String key, int value) {
        return b.comment("RGB as a decimal integer (0 to 16777215)").defineInRange(key, value, 0, 0xFFFFFF);
    }

    private ClientConfig() {}
}
