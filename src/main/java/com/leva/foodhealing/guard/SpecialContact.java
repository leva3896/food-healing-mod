package com.leva.foodhealing.guard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import java.util.function.Consumer;

/** One provider activation against one victim. No provider classes enter the common module. */
public final class SpecialContact implements AutoCloseable {
    private static final ThreadLocal<SpecialContact> active = new ThreadLocal<>();
    private final SpecialContact parent;
    private final Entity target;
    private final Entity attacker;
    private net.minecraft.world.entity.projectile.Projectile bolt;
    private DamageSource source;
    private Consumer<Entity> pending;
    private boolean blocked;
    private boolean area;
    private float incoming;
    private boolean fullyBlocked;

    public static void areaVictim(Entity target, Entity attacker, Consumer<Entity> original) {
        if (!(target instanceof ServerPlayer player)
                || !com.leva.foodhealing.AdvancedFoodCombat.enabled(player, com.leva.foodhealing.FoodHealingSkillIds.GUARD_UP)
                || !(player.isBlocking() || AdvancedDefense.needsScope(player))) {
            original.accept(target);
            return;
        }
        try (var contact = new SpecialContact(target, attacker)) {
            contact.area = true;
            original.accept(target);
        }
    }

    private static SpecialContact area(Entity target) {
        var c = active.get();
        return c != null && c.area && c.target == target ? c : null;
    }

    public static void areaSoul(Entity target, Consumer<Entity> effect) {
        var c = area(target);
        if (c == null) effect.accept(target);
        else c.pending = effect;
    }

    public static boolean areaDamage(Entity target, DamageSource source, float damage) {
        var c = area(target);
        if (c == null) return target.hurt(source, damage);
        c.source = source;
        c.incoming = damage;
        boolean result = target.hurt(source, damage);
        var soul = c.pending;
        c.pending = null;
        if (soul != null) {
            if (!c.fullyBlocked) soul.accept(target);
            else if (c.reflect && c.attacker != null && c.attacker != target && c.attacker.isAlive()
                    && c.attacker.level() == target.level()) soul.accept(c.attacker);
        }
        return result;
    }

    public static void areaStop(Entity target, net.minecraft.world.phys.Vec3 movement) {
        var c = area(target);
        if (c == null || !c.fullyBlocked) target.setDeltaMovement(movement);
    }
    private boolean reflect;

    private SpecialContact(Entity target, Entity attacker) {
        this.target = target;
        this.attacker = attacker;
        parent = active.get();
        active.set(this);
    }
    public static Entity owner(Entity p, DamageSource source) {
        var c = active.get();
        return c != null && c.target == p && c.source == source ? c.attacker : null;
    }
    /** The native bolt creates an unattributed damage source immediately before hurt. */
    public static boolean lichProjectile(Entity target, net.minecraft.world.entity.projectile.Projectile bolt,
                                   DamageSource source, float amount) {
        if (!(target instanceof ServerPlayer) || !(bolt.getOwner() instanceof net.minecraft.world.entity.LivingEntity owner)
                || owner == target || owner.level() != target.level()) return target.hurt(source, amount);
        try (var contact = new SpecialContact(target, owner)) {
            contact.bolt = bolt;
            contact.source = source;
            return target.hurt(source, amount);
        }
    }

    public static boolean dreamBeam(net.minecraft.world.entity.LivingEntity target, Entity caster,
                                    DamageSource source, float amount) {
        if (!(target instanceof ServerPlayer player) || !(caster instanceof net.minecraft.world.entity.LivingEntity owner))
            return target.hurt(source, amount);
        try (var contact = new SpecialContact(target, owner)) {
            contact.source = source;
            boolean accepted = target.hurt(source, amount);
            if (!contact.blocked) return accepted;
            if (contact.reflect && owner != target && owner.isAlive() && owner.level() == player.level()) {
                owner.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 4), player);
                owner.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.POISON, 100, 3), player);
            }
            return false;
        }
    }

    private static SpecialContact boltHit(ServerPlayer player, DamageSource source) {
        var c = active.get();
        return c != null && c.bolt != null && c.target == player && c.source == source ? c : null;
    }

    static boolean needsGuardUp(ServerPlayer player, DamageSource source) {
        return boltHit(player, source) != null;
    }

    static net.minecraft.world.phys.Vec3 blockPosition(ServerPlayer player, DamageSource source) {
        var c = boltHit(player, source);
        if (c != null) {
            if (c.bolt instanceof LichBlastSource) return c.bolt.position();
            var incoming = c.bolt.getDeltaMovement();
            if (incoming.horizontalDistanceSqr() > 1.0e-8) return player.position().subtract(incoming);
            return c.bolt.position();
        }
        Entity owner = owner(player, source);
        return owner == null ? source.getSourcePosition() : owner.position();
    }

    static DamageSource returnSource(ServerPlayer player, DamageSource source) {
        var c = boltHit(player, source);
        return c == null ? player.damageSources().thorns(player) : new DamageSource(source.typeHolder(), c.bolt, player);
    }
    public static boolean hurt(Entity target, Entity owner, DamageSource source, float amount, Consumer<Entity> pending) {
        if (pending == null) return target.hurt(source,amount);
        try (var contact = new SpecialContact(target, owner)) {
            contact.source = source;
            contact.pending = pending;
            return target.hurt(source,amount);
        }
    }
    static void guarded(GuardSuccess event) {
        var c = active.get();
        if (c == null || c.target != event.player || c.source != event.source) return;
        c.blocked = true;
        c.fullyBlocked = c.area && event.blockedDamage >= c.incoming && c.incoming > 0;
        c.reflect = com.leva.foodhealing.AdvancedFoodCombat.enabled(event.player, com.leva.foodhealing.FoodHealingSkillIds.REFLECTION);
    }
    @Override public void close() {
        if (parent == null) active.remove(); else active.set(parent);
        if (area || pending == null) return;
        if (!blocked) pending.accept(target);
        else if (reflect && attacker != null && attacker != target && attacker.isAlive()) pending.accept(attacker);
    }
}
