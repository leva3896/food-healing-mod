package com.leva.foodhealing;

import com.leva.foodhealing.capability.IShokugiData;

/** Read-only canonical policy shared by FullAuto, Speed and launch-snapshotted i-frame/PvP gates. */
public final class CrossbowSettings {
    private CrossbowSettings() { }

    public static boolean canEdit(IShokugiData data) {
        return data != null && data.isCrossbowDataValid() && !data.isLegacyMigrationPending()
                && data.isFlightAcquisitionValid()
                && data.getSkillLevel(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW) == 1
                && data.getAcquiredSkills().entrySet().stream().allMatch(entry -> {
                    var definition = FoodHealingSkills.definitions().get(entry.getKey());
                    return definition != null && entry.getValue() >= 1 && entry.getValue() <= definition.maxLevel();
                });
    }

    public static boolean available(IShokugiData data) {
        return canEdit(data) && !data.isSkillDisabled(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW);
    }

    public static boolean effective(IShokugiData data, CrossbowSetting setting) {
        return setting != null && available(data) && data.getCrossbowPreference(setting);
    }
}
