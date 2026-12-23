package com.leva.foodhealing;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Local presentation preferences only; never stored in player canonical data or packets. */
public final class FoodHealingClientConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue SHOW_SP;
    private static final ForgeConfigSpec.BooleanValue SHOW_HEALTH;
    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("hud");
        SHOW_SP = builder.comment("Show the available skill points HUD.").define("showSkillPoints", true);
        SHOW_HEALTH = builder.comment("Show FHR numeric health. Overflowing Bars overrides display without changing this preference.")
                .define("showHealth", true);
        builder.pop();
        SPEC = builder.build();
    }
    private FoodHealingClientConfig() { }
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, "foodhealing-client.toml");
    }
    public static boolean showSkillPoints() { return !SPEC.isLoaded() || SHOW_SP.get(); }
    public static boolean showHealth() { return !SPEC.isLoaded() || SHOW_HEALTH.get(); }
    public static void toggleSkillPoints() { SHOW_SP.set(!showSkillPoints()); SPEC.save(); }
    public static void toggleHealth() { SHOW_HEALTH.set(!showHealth()); SPEC.save(); }
}
