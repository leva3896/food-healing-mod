package com.leva.foodhealing.client;

import com.leva.foodhealing.CombatStats;
import com.leva.foodhealing.capability.IShokugiData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

final class CombatStatusOverlay {
    private CombatStatusOverlay() {}

    static void draw(GuiGraphics g, Player player, IShokugiData data, int x, int y) {
        var mc = Minecraft.getInstance();
        if (CombatStats.level(data, "latent_guard") > 0) {
            int count = data.guardCount();
            var name = Component.translatable("hud.foodhealing.latent_guard", count);
            g.drawString(mc.font, name, x, y, 0xffefeee8);
            int start = x + mc.font.width(name) + 4;
            for (int i = 0; i < 6; i++) {
                int left = start + i * 6;
                g.fill(left, y + 2, left + 5, y + 7, i < count ? 0xffefbb65 : 0xff545861);
                if (count == 6) g.fill(left + 2, y, left + 3, y + 9, 0xffffdf88);
            }
        }
        int stage = com.leva.foodhealing.RushCombat.stage(data);
        if (stage > 0) {
            var mark = switch (stage) { case 1 -> "Ⅰ"; case 2 -> "Ⅱ"; default -> "Ⅲ"; };
            int color = switch (stage) { case 1 -> 0xffffffff; case 2 -> 0xffffdf45; default -> 0xffff625e; };
            g.drawString(mc.font, Component.translatable("hud.foodhealing.rush", mark), x, y + 11, color);
        }
        long ticks = data.guardUntil() - player.level().getGameTime();
        if (ticks <= 0) return;
        int slots = (int)player.getActiveEffects().stream()
                .filter(e -> e.showIcon() && e.getEffect().isBeneficial()).count();
        int left = g.guiWidth() - 25 * (1 + slots);
        int top = mc.isDemo() ? 16 : 1;
        if (left < 0) { left = g.guiWidth() - 25; top += 54; }
        g.fill(left, top, left + 24, top + 24, 0xdb292632);
        // A split shield with an upward spear. The silhouette is visible without color.
        g.fill(left + 5, top + 3, left + 18, top + 9, 0xffffcf72);
        g.fill(left + 7, top + 9, left + 16, top + 12, 0xffffcf72);
        g.fill(left + 9, top + 12, left + 14, top + 14, 0xffffcf72);
        g.fill(left + 11, top + 2, left + 13, top + 12, 0xff303548);
        g.fill(left + 10, top + 4, left + 14, top + 6, 0xff303548);
        int seconds = (int)(Math.min(3600, ticks) + 19) / 20;
        String time = "%d:%02d".formatted(seconds / 60, seconds % 60);
        g.drawCenteredString(mc.font, time, left + 12, top + 15, 0xffffffff);
    }
}
