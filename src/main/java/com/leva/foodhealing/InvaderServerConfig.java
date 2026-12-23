package com.leva.foodhealing;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** World/server-owned settings; existing COMMON settings and files are unchanged. */
public final class InvaderServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue BASE_DURABILITY;
    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        BASE_DURABILITY = builder.comment("Invader Break Realm base virtual durability. Applies only at the first positive eligible hit.",
                "The applied L2 level health scale is snapshotted separately; existing entities never refill on config changes.")
                .defineInRange("invaderBreakRealmBaseVirtualDurability", 9450, 1, 1_000_000_000);
        SPEC = builder.build();
    }
    private InvaderServerConfig() { }
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, "foodhealing-server.toml");
    }
    public static int base() { return SPEC.isLoaded() ? BASE_DURABILITY.get() : 9450; }
}
