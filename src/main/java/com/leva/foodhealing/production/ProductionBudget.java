package com.leva.foodhealing.production;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Rotate time slices among active machines. Ordinary production never needs a ticket. */
@Mod.EventBusSubscriber(modid = "foodhealing")
public final class ProductionBudget {
    private static final Map<MinecraftServer, ProductionBudget> ACTIVE = new HashMap<>();
    private final LinkedHashMap<BlockEntity,Integer> waiting = new LinkedHashMap<>();
    private final Set<BlockEntity> admitted = new HashSet<>();
    private int tick = -1;
    private record Chunk(ServerLevel level, long pos) {}
    private ProductionBudget() {}

    public static boolean take(BlockEntity machine) {
        if (!(machine.getLevel() instanceof ServerLevel level)) return false;
        var budget = ACTIVE.computeIfAbsent(level.getServer(), ignored -> new ProductionBudget());
        int now = level.getServer().getTickCount();
        if (budget.tick != now) budget.rotate(now);
        budget.waiting.put(machine, now);
        return budget.admitted.remove(machine);
    }

    private void rotate(int now) {
        tick = now;
        admitted.clear();
        var chunks = new HashMap<Chunk,Integer>();
        var entries = waiting.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            var machine = entry.getKey();
            if (now - entry.getValue() != 1 || machine.isRemoved()) {
                entries.remove();
                continue;
            }
            if (admitted.size() >= 256) break;
            var key = new Chunk((ServerLevel)machine.getLevel(), new ChunkPos(machine.getBlockPos()).toLong());
            int count = chunks.getOrDefault(key, 0);
            if (count >= 16) continue;
            chunks.put(key, count + 1);
            admitted.add(machine);
            entries.remove();
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { ACTIVE.remove(event.getServer()); }
}
