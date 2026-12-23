package com.leva.foodhealing.guard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/** Scope only the native hurt call. A nested hit, even with the same source, has its own result. */
public final class GuardImpact implements AutoCloseable {
    private static final ThreadLocal<GuardImpact> current = new ThreadLocal<>();
    private final GuardImpact parent;
    private final Entity victim;
    private final DamageSource source;
    private final boolean blast;
    private boolean perfect;
    private boolean steady;
    private boolean blocked;
    private boolean heroic;
    private int originalImmunity;
    private float originalLastHit;
    private float originalWalk;
    net.minecraft.world.InteractionHand automaticHand;

    public static GuardImpact forHit(Entity target, DamageSource source) {
        GuardImpact hit = current.get();
        return hit != null && !hit.blast && hit.victim == target && hit.source == source ? hit : null;
    }
    public static GuardImpact forPlayer(Entity target) {
        GuardImpact hit = current.get();
        return hit != null && !hit.blast && hit.victim == target ? hit : null;
    }
    public void blocked(boolean recoilProtection) {
        blocked = true;
        steady = recoilProtection;
    }
    public static float protect(ServerPlayer player, DamageSource source, float modified, float component) {
        GuardImpact hit = forHit(player, source);
        if (hit == null || hit.blocked || !AdvancedDefense.heroic(player, source, modified, component, hit.originalImmunity, hit.originalLastHit))
            return modified;
        hit.heroic = true;
        return 0;
    }
    public static boolean cancelReaction(ServerPlayer player, DamageSource source) {
        GuardImpact hit = forHit(player, source);
        if (hit == null || !hit.heroic) return false;
        player.invulnerableTime = hit.originalImmunity;
        ((com.leva.foodhealing.mixin.RushHurtAccess)player).foodhealing$setLastHurt(hit.originalLastHit);
        player.walkAnimation.setSpeed(hit.originalWalk);
        return true;
    }
    public static boolean stopsRecoil(Entity victim, Entity attacker) {
        GuardImpact hit = current.get();
        return hit != null && hit.steady && hit.victim == victim && hit.source.getDirectEntity() == attacker;
    }

    private GuardImpact(Entity victim, DamageSource source, boolean blast) {
        parent = current.get();
        this.victim = victim;
        this.source = source;
        this.blast = blast;
        if (victim instanceof ServerPlayer p) {
            originalImmunity = p.invulnerableTime;
            originalLastHit = ((com.leva.foodhealing.mixin.RushHurtAccess)p).foodhealing$getLastHurt();
            originalWalk = p.walkAnimation.speed();
        }
        current.set(this);
    }
    public static GuardImpact enter(Entity victim, DamageSource source, boolean blast) {
        return new GuardImpact(victim, source, blast);
    }
    public static boolean scoped() { return current.get() != null; }
    public static void just(ServerPlayer p, DamageSource source) {
        GuardImpact hit = current.get();
        if (hit != null && hit.victim == p && hit.source == source) hit.perfect = true;
    }
    public static boolean absorbs(Entity victim, DamageSource source) {
        GuardImpact hit = current.get();
        return hit != null && hit.victim == victim && hit.source == source && hit.steady;
    }
    public static boolean protectsFromBlockedAttacker(Entity defender, Entity attacker) {
        GuardImpact hit = current.get();
        return hit != null && hit.perfect && hit.victim == defender && hit.source.getDirectEntity() == attacker;
    }
    public boolean perfect() { return steady || heroic; }
    @Override public void close() {
        if (parent == null) current.remove();
        else {
            if (!blast && (steady || heroic) && parent.blast && parent.source == source && parent.victim == victim) parent.steady = true;
            current.set(parent);
        }
    }
}

