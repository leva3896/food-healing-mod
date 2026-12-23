package com.leva.foodhealing.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class FoodHealingKeyMappings {
    public static final KeyMapping OPEN_GUI = new KeyMapping(
            "key.foodhealing.open_gui",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_S,
            "key.categories.foodhealing");

    public static final KeyMapping TOGGLE_SP_HUD = new KeyMapping(
            "key.foodhealing.toggle_sp_hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.foodhealing");
    public static final KeyMapping TOGGLE_HP_HUD = new KeyMapping(
            "key.foodhealing.toggle_hp_hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.foodhealing");

    private FoodHealingKeyMappings() {
    }
}
