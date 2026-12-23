package com.leva.foodhealing.compat.mekanism;

import com.leva.foodhealing.compat.MekanismRadiationCompatibility;
import mekanism.api.Chunk3D;
import mekanism.api.Coord4D;
import mekanism.api.radiation.IRadiationManager;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.network.to_client.PacketRadiationData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import java.lang.ref.WeakReference;
import java.util.*;

/** Exact-artifact adapter. Only source-table rows are inspected; no world/chunk queries. */
public final class RadiationAdapter {
    public static final int PERIOD = 20, MAX_REMOVALS = 64;
    private static final Map<MinecraftServer, State> STATES = new WeakHashMap<>();
    private record Due(WeakReference<ServerPlayer> player, ResourceKey<Level> dimension, long next) { }
    private static final class State {
        long tick;
        final Map<UUID, Due> active = new HashMap<>();
        final LinkedHashSet<Coord4D> queue = new LinkedHashSet<>();
    }
    private RadiationAdapter() { }
    public static void close(MinecraftServer server) { STATES.remove(server); }
    public static boolean inside(double x, double y, double z, int bx, int by, int bz) {
        double dx = bx + .5 - x, dy = by + .5 - y, dz = bz + .5 - z;
        return dx * dx + dy * dy + dz * dz <= 2500.0;
    }
    public static void tick(MinecraftServer server) {
        var manager = IRadiationManager.INSTANCE;
        if (!server.isSameThread()) return;
        if (!manager.isRadiationEnabled()) { close(server); return; }
        var state = STATES.computeIfAbsent(server, ignored -> new State());
        state.tick++;
        Map<UUID, ServerPlayer> live = new HashMap<>();
        Map<Chunk3D, List<ServerPlayer>> chunks = new HashMap<>();
        for (var player : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!MekanismRadiationCompatibility.eligible(player)) continue;
            live.put(player.getUUID(), player);
            player.getCapability(Capabilities.RADIATION_ENTITY).ifPresent(cap -> {
                double before = cap.getRadiation();
                cap.set(0);
                if (Double.compare(before, cap.getRadiation()) != 0)
                    Mekanism.packetHandler().sendTo(PacketRadiationData.createPlayer(cap.getRadiation()), player);
            });
            Due old = state.active.get(player.getUUID());
            boolean fresh = old == null || old.player.get() != player || old.dimension != player.level().dimension();
            if (!fresh && state.tick < old.next) continue;
            state.active.put(player.getUUID(), new Due(new WeakReference<>(player), player.level().dimension(), state.tick + PERIOD));
            // A source is block-centered. Conservatively include the lower boundary chunk.
            int minX = (int) Math.floor((player.getX() - 50 - .5) / 16), maxX = (int) Math.floor((player.getX() + 50 - .5) / 16);
            int minZ = (int) Math.floor((player.getZ() - 50 - .5) / 16), maxZ = (int) Math.floor((player.getZ() + 50 - .5) / 16);
            for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++)
                chunks.computeIfAbsent(new Chunk3D(player.level().dimension(), x, z), ignored -> new ArrayList<>()).add(player);
        }
        state.active.keySet().retainAll(live.keySet());
        if (live.isEmpty()) { state.queue.clear(); return; }
        var sources = manager.getRadiationSources();
        // Snapshot first. Never remove while iterating the native table or any of its views.
        for (var chunk : chunks.entrySet()) for (var coord : sources.row(chunk.getKey()).keySet()) {
            if (state.queue.contains(coord)) continue;
            for (var p : chunk.getValue()) {
                if (inside(p.getX(), p.getY(), p.getZ(), coord.getX(), coord.getY(), coord.getZ())) {
                    state.queue.add(coord);
                    break;
                }
            }
        }
        long deadline = System.nanoTime() + 4_000_000L;
        int removed = 0;
        var iterator = state.queue.iterator();
        while (iterator.hasNext()) {
            var coord = iterator.next();
            boolean allowed = false;
            // The queue contains positions, never players or grants. Any currently qualified
            // player may authorize a position after the original observer leaves.
            for (var p : live.values()) {
                if (p.level().dimension() == coord.dimension && MekanismRadiationCompatibility.eligible(p)
                        && inside(p.getX(), p.getY(), p.getZ(), coord.getX(), coord.getY(), coord.getZ())) { allowed = true; break; }
            }
            iterator.remove();
            if (allowed && sources.contains(new Chunk3D(coord), coord)) {
                manager.removeRadiationSource(coord);
                removed++;
            }
            if (removed >= MAX_REMOVALS || System.nanoTime() >= deadline) break;
        }
    }
}
