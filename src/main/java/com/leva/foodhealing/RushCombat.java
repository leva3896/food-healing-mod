package com.leva.foodhealing;

import com.leva.foodhealing.capability.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Server-owned counter; movement and HUD derive the stage from the same saved value. */
public final class RushCombat {
    private RushCombat() {}

    public record Hits(int pursuit, boolean wolf) {
        public int total() { return (1 + Math.min(9, Math.max(0, pursuit))) * (wolf ? 2 : 1); }
    }

    public static boolean enabled(IShokugiData data) {
        return FoodHealingSkills.advancedUnlocked(data) && FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.RUSH);
    }

    public static int stage(IShokugiData data) { return enabled(data) ? data.rushCount() / 10 : 0; }

    public static int stage(Player player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(RushCombat::stage).orElse(0);
    }

    public static int multiplier(IShokugiData data) {
        return 1 + stage(data) * (CombatStats.level(data, "steadfast_stance") > 0 ? 3 : 1);
    }

    public static Hits hits(IShokugiData data) {
        return new Hits(FoodHealingSkills.getEnabledLevel(data, FoodHealingSkillIds.PURSUIT),
                FoodHealingSkills.advancedUnlocked(data) && FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.LATENT_BEAST));
    }

    public static void advance(ServerPlayer player, IShokugiData data, int hits) {
        if (hits <= 0 || !enabled(data) || data.rushCount() >= 30) return;
        data.setRushCount(data.rushCount() + Math.min(30, hits));
        CapabilityEvents.syncToClient(player);
    }

    public static void consumed(ServerPlayer player) {
        player.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(data -> data.rushCount() > 0).ifPresent(data -> {
            data.setRushCount(0);
            CapabilityEvents.syncToClient(player);
        });
    }
}
