package com.leva.foodhealing.production;

import com.leva.foodhealing.FoodHealingBaseStatIds;
import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class IndustrialYield {
    private IndustrialYield() {}

    public static long personal(ServerPlayer player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(FoodHealingSkills::advancedUnlocked)
                .map(d -> Math.max(0L, d.getBaseStatPoints(FoodHealingBaseStatIds.INDUSTRIAL_YIELD))).orElse(0L);
    }

    /** Query only when an output has committed. This includes changes within this very tick. */
    public static long shared(Level world) {
        if (!(world instanceof ServerLevel level) || !level.getServer().isSameThread()) return 0;
        long best = 0;
        for (var p : level.getServer().getPlayerList().getPlayers())
            if (!p.isRemoved() && !p.hasDisconnected()) best = Math.max(best, personal(p));
        return best;
    }
}
