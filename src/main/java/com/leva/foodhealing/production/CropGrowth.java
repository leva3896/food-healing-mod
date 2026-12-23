package com.leva.foodhealing.production;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import java.util.HashMap;
import java.util.WeakHashMap;

public final class CropGrowth {
    private static final WeakHashMap<ServerLevel, Budget> budgets = new WeakHashMap<>();
    private static final class Budget {
        long tick = Long.MIN_VALUE;

        final HashMap<Long,Integer> chunks = new HashMap<>();
    }
    private static final WeakHashMap<net.minecraft.server.MinecraftServer, ServerBudget> servers = new WeakHashMap<>();
    private static final class ServerBudget {
        int tick;
        int remaining;
    }
    private CropGrowth() {}
    private static boolean growing(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return !crop.isMaxAge(state);
        if (!state.getBlock().getClass().getName().equals("com.pam.pamhc2trees.blocks.BlockPamFruit")) return false;
        var age = state.getBlock().getStateDefinition().getProperty("age");
        return age instanceof IntegerProperty && state.getValue((IntegerProperty)age) < 7;
    }
    public static void afterTick(BlockState original, ServerLevel level, BlockPos pos, RandomSource rng) {
        if (!growing(original)) return;
        long rank = MassProduction.shared(level);
        if (rank <= 0) return;
        var budget = budgets.computeIfAbsent(level, ignored -> new Budget());
        if (budget.tick != level.getGameTime()) {
            budget.tick = level.getGameTime();

            budget.chunks.clear();
        }
        var server = level.getServer();
        var global = servers.computeIfAbsent(server, ignored -> new ServerBudget());
        if (global.tick != server.getTickCount()) {
            global.tick = server.getTickCount();
            global.remaining = 4096;
        }
        long chunk = net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        int used = budget.chunks.getOrDefault(chunk,0);
        int allowed = (int)Math.min(rank, Math.min(64, Math.min(256 - used, global.remaining)));
        for (int i = 0; i < allowed; i++) {
            var state = level.getBlockState(pos);
            if (!state.is(original.getBlock()) || !growing(state)) break;
            global.remaining--;
            budget.chunks.put(chunk, ++used);
            state.getBlock().randomTick(state, level, pos, rng);
        }
    }
}
