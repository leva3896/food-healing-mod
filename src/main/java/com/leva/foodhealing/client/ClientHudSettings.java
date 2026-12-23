package com.leva.foodhealing.client;

import com.leva.foodhealing.FoodHealingClientConfig;
import com.leva.foodhealing.FoodHealingMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID, value = Dist.CLIENT)
public final class ClientHudSettings {
    private ClientHudSettings() { }
    public static boolean overflowingBars() { return ModList.get().isLoaded("overflowingbars"); }
    public static boolean healthVisible() {
        return HudVisibility.health(FoodHealingClientConfig.showHealth(), overflowingBars());
    }
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean allowed = mc.player != null && mc.screen == null && mc.isWindowActive();
        while (FoodHealingKeyMappings.TOGGLE_SP_HUD.consumeClick()) {
            if (allowed) FoodHealingClientConfig.toggleSkillPoints();
        }
        while (FoodHealingKeyMappings.TOGGLE_HP_HUD.consumeClick()) {
            if (allowed) FoodHealingClientConfig.toggleHealth();
        }
    }
}
