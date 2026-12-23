package com.leva.foodhealing.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.capability.IShokugiData;

/** The core never resolves optional classes unless the exact supported mod is present. */
public final class TaczAmmoCompatibility {
    public static final String SUPPORTED_VERSION = "1.1.7-hotfix2";
    public static final String RELEASE_118_VERSION = "1.1.8";
    public static final String HOTFIX_120_VERSION = "1.2.0-hotfix";
    private static boolean ready;

    private TaczAmmoCompatibility() { }

    public static boolean supported() {
        if (ModList.get() == null) return false;
        return ModList.get().getModContainerById("tacz")
                .map(mod -> {
                    String version = mod.getModInfo().getVersion().toString();
                    return supportedVersion(version) && (!HOTFIX_120_VERSION.equals(version) || Tacz120Shape.artifact());
                })
                .orElse(false);
    }

    public static boolean shootingSkillsSupported() {
        return supported() && ModList.get().getModContainerById("tacz")
                .map(mod -> !SUPPORTED_VERSION.equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }

    public static boolean supportedVersion(String version) {
        return SUPPORTED_VERSION.equals(version) || RELEASE_118_VERSION.equals(version)
                || HOTFIX_120_VERSION.equals(version);
    }

    /** Canonical acquisition only; corrupt levels must not become Lv10 by clamping. */
    public static int canonicalLevel(IShokugiData data) {
        if (data == null || data.isLegacyMigrationPending() || !data.isAmmoAcquisitionValid()
                || data.isSkillDisabled(FoodHealingSkillIds.TACZ_AMMO_CONSERVATION)) return 0;
        int level = data.getSkillLevel(FoodHealingSkillIds.TACZ_AMMO_CONSERVATION);
        if (level < 1 || level > 10) return 0;
        var definitions = FoodHealingSkills.definitions();
        for (var entry : data.getAcquiredSkills().entrySet()) {
            var definition = definitions.get(entry.getKey());
            if (definition == null || entry.getValue() < 1 || entry.getValue() > definition.maxLevel()) return 0;
        }
        return level;
    }

    public static void initialize() {
        if (supported()) {
            com.leva.foodhealing.compat.tacz.TaczAmmoAdapter.register();
            ready = true;
        }
    }

    public static boolean ready() { return supported() && ready; }

    public static void onEnabled(ServerPlayer player) {
        if (supported()) com.leva.foodhealing.compat.tacz.TaczAmmoAdapter.normalizeActive(player);
    }
}
