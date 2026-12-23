package com.leva.foodhealing.client;

import com.leva.foodhealing.FoodHealingMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(FoodHealingKeyMappings.OPEN_GUI);
        event.register(FoodHealingKeyMappings.TOGGLE_SP_HUD);
        event.register(FoodHealingKeyMappings.TOGGLE_HP_HUD);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.CHAT_PANEL.id(), "health_status",
                HealthDisplayOverlay::renderForegroundOverlay);
        event.registerAboveAll("welcome_guide", TutorialOverlay::render);
    }
}
