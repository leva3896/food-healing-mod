package com.leva.foodhealing.guard;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** One provider activation (guardian detonation or UOM pulse). Each component still goes through its own native hurt and Forge event. */
public final class GuardSequence {
    private static final ThreadLocal<GuardSequence> active = new ThreadLocal<>();
    private final Map<ServerPlayer, GuardSuccess> successes = new LinkedHashMap<>();
    private record Shield(ServerPlayer player, InteractionHand hand, ItemStack stack) {}
    private final Map<Shield, Float> wear = new LinkedHashMap<>();
    private DamageSource explosion;
    private Entity victim;
    private DamageSource component;

    private GuardSequence() {}

    public static void run(Runnable original) {
        var parent = active.get();
        var blast = new GuardSequence();
        active.set(blast);
        try {
            original.run();
        } finally {
            if (parent == null) active.remove(); else active.set(parent);
        }
        blast.wear.forEach((shield, amount) -> {
            if (!shield.stack.isEmpty() && shield.player.getItemInHand(shield.hand) == shield.stack)
                AdvancedDefense.wearHeld(shield.player, shield.hand, amount);
        });
        blast.successes.values().forEach(MinecraftForge.EVENT_BUS::post);
    }

    public static void explosion(DamageSource source) { active.get().explosion = source; }

    public static boolean isExplosion(DamageSource source) {
        var blast = active.get();
        return blast != null && blast.explosion == source;
    }

    public static <T> T hit(Entity victim, DamageSource source, Supplier<T> original) {
        var blast = active.get();
        if (blast == null || !(victim instanceof ServerPlayer)) return original.get();
        var previousVictim = blast.victim;
        var previousSource = blast.component;
        blast.victim = victim;
        blast.component = source;
        try { return original.get(); }
        finally { blast.victim = previousVictim; blast.component = previousSource; }
    }

    private static GuardSequence matching(ServerPlayer player, DamageSource source) {
        var blast = active.get();
        return blast != null && blast.victim == player && blast.component == source ? blast : null;
    }

    private static float sum(float a, float b) { return (float)Math.min(Float.MAX_VALUE, (double)a + b); }

    static boolean deferWear(ServerPlayer player, DamageSource source, InteractionHand hand, float amount) {
        var blast = matching(player, source);
        if (blast == null) return false;
        var shield = new Shield(player, hand, player.getItemInHand(hand));
        blast.wear.merge(shield, amount, GuardSequence::sum);
        return true;
    }

    static boolean collect(GuardSuccess hit) {
        var blast = matching(hit.player, hit.source);
        if (blast == null) return false;
        blast.successes.merge(hit.player, hit, (first, next) -> new GuardSuccess(first.player, first.source,
                first.result == GuardWindow.Result.JUST ? first.result : next.result,
                sum(first.blockedDamage, next.blockedDamage)));
        return true;
    }
}
