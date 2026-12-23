package com.leva.foodhealing.client;

import com.leva.foodhealing.FoodHealingMod;
import com.leva.foodhealing.network.TutorialChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID, value = Dist.CLIENT)
public final class TutorialOverlay {
    private static Connection pending;
    private static Connection reported;

    private TutorialOverlay() {}

    public static void receive(Connection origin, boolean show) {
        var listener = Minecraft.getInstance().getConnection();
        if (listener != null && listener.getConnection() == origin) {
            pending = show && reported != origin ? origin : null;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        reported = null;
    }

    @SubscribeEvent
    public static void screenVisible(ScreenEvent.Render.Post event) {
        var mc = Minecraft.getInstance();
        if (!(event.getScreen() instanceof FoodHealingScreen) || mc.screen != event.getScreen()
                || mc.player == null || mc.getConnection() == null) return;
        var connection = mc.getConnection().getConnection();
        if (reported != connection && TutorialChannel.CHANNEL.isRemotePresent(connection)) {
            TutorialChannel.reportOpened();
            reported = connection;
            pending = null;
        }
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        var mc = Minecraft.getInstance();
        if (pending == null || mc.player == null || mc.getConnection() == null
                || mc.getConnection().getConnection() != pending || mc.screen != null
                || mc.options.hideGui || mc.options.renderDebug) return;

        var key = FoodHealingKeyMappings.OPEN_GUI;
        var body = key.isUnbound() ? Component.translatable("tutorial.foodhealing.unbound")
                : Component.translatable(key.isDefault() ? "tutorial.foodhealing.default" : "tutorial.foodhealing.bound",
                        key.getTranslatedKeyMessage());
        int boxWidth = Math.min(210, width / 2);
        int left = width - boxWidth - 5;
        int top = mc.player.getActiveEffects().isEmpty() ? 6 : 60;
        var font = mc.font;
        var title = font.split(Component.translatable("tutorial.foodhealing.title"), boxWidth - 10);
        var lines = font.split(body, boxWidth - 10);
        int bottom = top + (title.size() + lines.size()) * font.lineHeight + 10;
        if (bottom > height - 56) return;
        graphics.fill(left, top, width - 5, bottom, 0xB0202020);
        int y = top + 4;
        for (var line : title) {
            graphics.drawString(font, line, left + 5, y, 0xFFE89B);
            y += font.lineHeight;
        }
        for (var line : lines) {
            graphics.drawString(font, line, left + 5, y + 2, 0xFFFFFF);
            y += font.lineHeight;
        }
    }
}
