package com.leva.foodhealing.production;

import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.WeakHashMap;

public final class MassProduction {
    public static final String ID = "foodhealing:mass_food_production";
    private record Sample(int tick, long level) {}
    private static final WeakHashMap<MinecraftServer, Sample> levels = new WeakHashMap<>();
    private MassProduction() {}

    public static long personal(Player player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(FoodHealingSkills::advancedUnlocked)
                .map(data -> Math.max(0L, data.getBaseStatPoints(ID))).orElse(0L);
    }

    public static long shared(Level world) {
        if (!(world instanceof ServerLevel level)) return 0;
        MinecraftServer server = level.getServer();
        var sample = levels.get(server);
        if (sample == null || sample.tick != server.getTickCount()) {
            long highest = 0;
            for (var player : server.getPlayerList().getPlayers())
                highest = Math.max(highest, personal(player));
            sample = new Sample(server.getTickCount(), highest);
            levels.put(server, sample);
        }
        return sample.level;
    }

    /** Never produce a backlog. A native completion consumes a single eligible cycle. */
    public static int progress(int previous, int step, int limit, long level) {
        if (step <= 0 || level <= 0) return (int)Math.min(Integer.MAX_VALUE, (long)previous + step);
        long room = Math.max(0L, (long)limit - previous);
        long multiplier = 1 + 4 * Math.min(level, room);
        return (int)(previous + Math.min(room, multiplier > room / step ? room : multiplier * step));
    }

    public static long portions(int base, long rank) {
        return rank > Long.MAX_VALUE - base ? Long.MAX_VALUE : base + rank;
    }
}
