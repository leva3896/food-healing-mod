package com.leva.foodhealing.client;

import com.leva.foodhealing.CrossbowSetting;
import com.leva.foodhealing.CrossbowSettings;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.network.CrossbowSettingPacket;
import com.leva.foodhealing.network.ToggleSkillPacket;

/** Display/request model shared with the existing screen; never writes the client capability. */
public final class CrossbowSettingsView {
    private CrossbowSettingsView() { }

    public record State(boolean owned, boolean editable, boolean masterEnabled, String reasonKey) { }

    public static State state(IShokugiData data) {
        boolean owned = data != null && data.getSkillLevel(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW) == 1;
        boolean editable = CrossbowSettings.canEdit(data);
        boolean enabled = owned && !data.isSkillDisabled(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW);
        String reason = !owned ? "locked" : !editable ? "invalid" : !enabled ? "master_off" : "ready";
        return new State(owned, editable, enabled, "gui.foodhealing.crossbow." + reason);
    }

    public static CrossbowSettingPacket preferenceRequest(IShokugiData data, CrossbowSetting setting) {
        return setting != null && CrossbowSettings.canEdit(data)
                ? new CrossbowSettingPacket(setting.id(), !data.getCrossbowPreference(setting)) : null;
    }

    public static ToggleSkillPacket masterRequest(IShokugiData data) {
        return CrossbowSettings.canEdit(data) ? new ToggleSkillPacket(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW,
                !data.isSkillDisabled(FoodHealingSkillIds.PROTOTYPE_MACHINE_CROSSBOW)) : null;
    }
}
