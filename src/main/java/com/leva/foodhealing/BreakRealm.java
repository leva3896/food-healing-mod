package com.leva.foodhealing;

import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Scoped permission for an exact external death gate, after native damage has already run.
 * No damage execution/replay API: incoming and final amounts remain in the native pipeline.
 * Registry predicates and scopes must never mutate target state or cancel Forge events.
 */
public final class BreakRealm {
    public enum Result { UNSUPPORTED, INELIGIBLE, RECURSION_BLOCKED, NATIVE, BYPASSED }

    private final Map<ResourceLocation, Predicate<LivingDeathEvent>> adapters;
    private final ThreadLocal<Scope> current = new ThreadLocal<>();

    public BreakRealm(Map<ResourceLocation, Predicate<LivingDeathEvent>> adapters) {
        this.adapters = Map.copyOf(adapters);
    }

    public static boolean eligible(LivingDeathEvent event) {
        return !event.isCanceled() && eligible(event.getEntity(), event.getSource());
    }

    /** Shared authority only; each adapter must bind this to its native transaction. */
    public static boolean eligible(LivingEntity target, DamageSource source) {
        return attacker(target, source) != null;
    }

    /** Actual player, or a currently scoped exact native turret shot; never rewrites DamageSource. */
    public static ServerPlayer attacker(LivingEntity target, DamageSource source) {
        if (target instanceof Player || target.level().isClientSide() || target.isRemoved()) return null;
        if (!(source.getEntity() instanceof ServerPlayer)) {
            var cause=source.getEntity();
            return cause!=null && cause.getClass().getName().equals("com.entropy.tacz_turrets.turret.TurretEntity")
                    ? com.leva.foodhealing.compat.turrets.TurretAuthority.breakRealmPlayer(target, source) : null;
        }
        if (target instanceof Player || target.level().isClientSide()
                || target.isRemoved() || !(source.getEntity() instanceof ServerPlayer player)
                || player.level() != target.level() || player.isRemoved()
                || !player.server.isSameThread()) return null;
        var direct = source.getDirectEntity();
        if (source.is(DamageTypes.GENERIC) || source.is(DamageTypes.GENERIC_KILL)
                || (direct != player && !(direct instanceof Projectile projectile
                && projectile.getOwner() == player && projectile.level() == target.level()))) return null;
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> FoodHealingSkills.isCanonicalSkillEnabled(data, FoodHealingSkillIds.BREAK_REALM_MASTERY))
                .orElse(false) ? player : null;
    }

    /** Calls the supplied original operation exactly once, including all no-op paths. */
    public Result run(ResourceLocation id, LivingDeathEvent event, Runnable original) {
        Scope previous = current.get();
        Predicate<LivingDeathEvent> adapter = adapters.get(id);
        Result initial = adapter == null ? Result.UNSUPPORTED : !eligible(event) ? Result.INELIGIBLE : Result.NATIVE;
        for (Scope ancestor = previous; ancestor != null; ancestor = ancestor.previous) {
            if (ancestor.event == event || ancestor.event.getEntity() == event.getEntity()) {
                initial = Result.RECURSION_BLOCKED;
                break;
            }
        }
        Scope scope = new Scope(id, event, previous, initial);
        // Even an unsupported nested operation masks the outer permit.
        current.set(scope);
        try {
            if (initial == Result.NATIVE && !adapter.test(event)) scope.result = Result.UNSUPPORTED;
            original.run();
            return scope.result;
        } finally {
            if (previous == null) current.remove();
            else current.set(previous);
        }
    }

    /** Only the matching original callback may consume its one permit. */
    public boolean consume(ResourceLocation id, LivingDeathEvent event, LivingEntity target) {
        Scope scope = current.get();
        if (scope == null || scope.result != Result.NATIVE || !scope.id.equals(id)
                || scope.event != event || event.getEntity() != target || !eligible(event)) return false;
        scope.result = Result.BYPASSED;
        return true;
    }

    /** Read-only diagnostics; there is no fallback or replay implementation. */
    public int depth() {
        int depth = 0;
        for (Scope scope = current.get(); scope != null; scope = scope.previous) depth++;
        return depth;
    }

    public int fallbackCount() { return 0; }

    private static final class Scope {
        final ResourceLocation id;
        final LivingDeathEvent event;
        final Scope previous;
        Result result;
        Scope(ResourceLocation id, LivingDeathEvent event, Scope previous, Result result) {
            this.id = id;
            this.event = event;
            this.previous = previous;
            this.result = result;
        }
    }
}
