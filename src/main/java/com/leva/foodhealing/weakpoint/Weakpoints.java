package com.leva.foodhealing.weakpoint;

import com.leva.foodhealing.critical.CriticalCombat;
import com.leva.foodhealing.critical.CriticalFormula;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import static com.leva.foodhealing.weakpoint.WeakpointHit.*;

/** Transient server call scopes; no tick cache, packet, equipment change or damage writes. */
public final class Weakpoints {
    private record Primary(ServerPlayer player, Entity target) {}
    private static final ThreadLocal<Primary> primary = new ThreadLocal<>();
    private static final ThreadLocal<Attempt> damage = new ThreadLocal<>();

    public static void attack(ServerPlayer player, Entity target) {
        var previous = primary.get();
        primary.set(new Primary(player,target));
        try { player.attack(target); }
        finally { restore(primary,previous); }
    }
    static <T> void restore(ThreadLocal<T> local,T previous) {
        if (previous == null) local.remove(); else local.set(previous);
    }
    public static boolean eligible(Entity entity) {
        return !entity.level().isClientSide && HitGeometry.target(entity)!=null;
    }
    /** Available to damage-stage consumers only within this source and victim's own transaction. */
    public static WeakpointHit current(LivingEntity victim, DamageSource source) {
        var frame = damage.get();
        return frame != null && frame.hit.target()==victim && frame.source==source ? frame.hit : null;
    }
    public static void healthWrite(LivingEntity victim, DamageSource source) {
        if (current(victim,source)!=null) damage.get().written=true;
    }
    /** Unknown contacts still need a before/after measurement, including absorption-only hits. */
    public static Attempt unlocated(LivingEntity victim, DamageSource source) {
        if (com.leva.foodhealing.guard.AdvancedDefense.reflected(source)) return null;
        if (!(victim instanceof Mob) || victim.level().isClientSide || current(victim,source)!=null) return null;
        if (source.getDirectEntity()==null && source.getEntity()==null) return null;
        var origin=primary.get();
        Route route=origin!=null && origin.target!=victim && source.getDirectEntity()==origin.player
                ? Route.SECONDARY_MELEE : Route.OTHER;
        var attempt = new Attempt(HitGeometry.unknown(victim,source,route,"native-damage-no-contact"),source);
        attempt.criticalScope.insideNativeHurt();
        return attempt;
    }
    public static void absorptionWrite(LivingEntity victim,DamageSource source) {
        var frame=damage.get();
        if (frame!=null && frame.source==source && frame.hit.target()==victim
                && victim.getAbsorptionAmount()<frame.absorption) frame.absorbed=true;
    }
    public static boolean melee(Entity victim, DamageSource source, float amount) {
        if (!eligible(victim)) return victim.hurt(source,amount);
        var packet = primary.get();
        WeakpointHit hit;
        if (packet!=null && packet.target==victim && packet.player==source.getDirectEntity()) {
            var player=packet.player;
            Vec3 eye=player.getEyePosition();
            hit=HitGeometry.trace(victim,source,Route.MELEE,eye,eye.add(player.getLookAngle().scale(player.getEntityReach())));
        } else hit=HitGeometry.unknown(victim,source,Route.OTHER,"no-primary-contact");
        return resolve(hit,source,()->victim.hurt(source,amount));
    }
    public static WeakpointHit projectile(Projectile projectile,Entity victim,DamageSource source) {
        Vec3 from=projectile.position();
        return HitGeometry.trace(victim,source,Route.PROJECTILE,from,from.add(projectile.getDeltaMovement()));
    }
    public static boolean resolve(WeakpointHit hit,DamageSource source,BooleanSupplier original) {
        try (var attempt=new Attempt(hit,source)) { return attempt.finish(original.getAsBoolean()); }
    }
    static void publish(WeakpointHit hit,boolean landed) {
        MinecraftForge.EVENT_BUS.post(new Resolved(hit,landed));
    }
    public static final class Attempt implements AutoCloseable {
        private final Attempt parent;
        private final WeakpointHit hit;
        private final DamageSource source;
        private final float hp, absorption;
        private double nestedLoss;
        private boolean finished, landed, written, absorbed;
        private final CriticalCombat.Strike strike;
        private final CriticalCombat.Damage criticalScope;
        private final boolean notify;
        public Attempt(WeakpointHit hit,DamageSource source) { this(hit,source,true,new CriticalCombat.Strike()); }
        Attempt(WeakpointHit hit,DamageSource source,boolean notify,CriticalCombat.Strike strike) {
            this.strike=strike;
            criticalScope=new CriticalCombat.Damage(hit.target(),source,hit,strike);
            this.hit=hit; this.source=source; this.notify=notify;
            hp=hit.target().getHealth(); absorption=hit.target().getAbsorptionAmount();
            parent=damage.get(); damage.set(this);
        }
        public boolean finish(boolean accepted) {
            if (finished) return accepted;
            finished=true;
            double loss = CriticalFormula.observedLoss(hp, absorption,
                    hit.target().getHealth(), hit.target().getAbsorptionAmount());
            for (Attempt ancestor = parent; ancestor != null; ancestor = ancestor.parent) {
                if (ancestor.hit.target() == hit.target()) {
                    ancestor.nestedLoss += loss;
                    break;
                }
            }
            landed=accepted && ((written && hit.target().getHealth()<hp) || absorbed);
            if (landed) criticalScope.landed(loss - nestedLoss);
            return accepted;
        }
        boolean landed() { return landed; }
        public void close() {
            restore(damage,parent);
            criticalScope.close();
            if (notify && finished) {
                publish(hit,landed);
                if (landed) strike.confirm();
            }
        }
    }
    private Weakpoints() {}
}
