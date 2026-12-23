package com.leva.foodhealing;

/** Stable save/wire IDs; translated labels are never persistence keys. */
public enum CrossbowSetting {
    FULL_AUTO("crossbow_fullauto", true, "full_auto"),
    PROJECTILE_SPEED("crossbow_speed", true, "speed"),
    IGNORE_IFRAMES("crossbow_iframe", true, "iframe"),
    ENHANCED_PVP("crossbow_pvp", false, "pvp"),
    PROJECTILE_IMMUNITY("crossbow_entity_immunity", true, "immunity");

    private final String id;
    private final boolean defaultValue;
    private final String labelKey;

    CrossbowSetting(String id, boolean defaultValue, String label) {
        this.id = id;
        this.defaultValue = defaultValue;
        this.labelKey = "gui.foodhealing.crossbow." + label;
    }

    public String id() { return id; }
    public boolean defaultValue() { return defaultValue; }
    public String labelKey() { return labelKey; }

    public static CrossbowSetting byId(String id) {
        for (CrossbowSetting setting : values()) if (setting.id.equals(id)) return setting;
        return null;
    }
}
