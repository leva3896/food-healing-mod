package com.leva.foodhealing.weakpoint;

import com.leva.foodhealing.critical.CriticalCombat;
import com.leva.foodhealing.critical.CriticalFormula;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.BooleanSupplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import static com.leva.foodhealing.weakpoint.WeakpointHit.*;

/** One native bullet collision may be split into armor and armor-piercing damage calls. */
public final class GunContact {
    private static final ThreadLocal<GunContact> active = new ThreadLocal<>();
    private final Projectile bullet;
    private final Entity target;
    private WeakpointHit hit;
    private final CriticalCombat.Strike strike=new CriticalCombat.Strike();
    private boolean landed;
    private float unsplit;
    private final java.util.List<Wear> wear = new java.util.ArrayList<>(1);
    private record Wear(ServerPlayer player, net.minecraft.world.InteractionHand hand,
                        net.minecraft.world.item.ItemStack stack, float damage) {}

    public static boolean deferWear(ServerPlayer p, DamageSource source, net.minecraft.world.InteractionHand hand, float damage) {
        var contact = active.get();
        if (contact == null || contact.target != p || contact.bullet != source.getDirectEntity()) return false;
        var stack = p.getItemInHand(hand);
        if (!stack.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)) return false;
        for (int i = 0; i < contact.wear.size(); i++) {
            var earlier = contact.wear.get(i);
            if (earlier.stack == stack && earlier.hand == hand) {
                contact.wear.set(i, new Wear(p, hand, stack, earlier.damage + damage));
                return true;
            }
        }
        contact.wear.add(new Wear(p, hand, stack, damage));
        return true;
    }
    private com.leva.foodhealing.guard.GuardSuccess guarded;

    public static void unsplit(Projectile bullet, float amount) {
        var c = active.get();
        if (c != null && c.bullet == bullet) c.unsplit = amount;
    }
    public static double logicalDamage(Entity victim, DamageSource source, float component, float adjusted) {
        var c = active.get();
        if (c == null || c.target != victim || c.bullet != source.getDirectEntity()) return adjusted;
        return c.unsplit > 0 ? adjusted * ((double)c.unsplit / component) : Double.POSITIVE_INFINITY;
    }
    public static boolean collect(com.leva.foodhealing.guard.GuardSuccess success) {
        var c = active.get();
        if (c == null || c.target != success.player || c.bullet != success.source.getDirectEntity()) return false;
        var first = c.guarded;
        c.guarded = first == null ? success : new com.leva.foodhealing.guard.GuardSuccess(
                first.player, first.source, first.result, first.blockedDamage + success.blockedDamage);
        return true;
    }
    private GunContact(Projectile bullet,Entity target,Vec3 point,boolean head) {
        this.bullet=bullet; this.target=target;
        if (Weakpoints.eligible(target)) hit=new WeakpointHit(bullet.getOwner(),bullet,HitGeometry.target(target),Route.TACZ,
                head?Part.HEAD:Part.BODY,point,null,"tacz-native");
    }
    public static void collide(Projectile bullet,Entity target,Vec3 point,boolean head,Runnable original) {
        var previous=active.get();
        var contact=(Weakpoints.eligible(target) || target instanceof ServerPlayer)?new GunContact(bullet,target,point,head):null;
        Weakpoints.restore(active,contact);
        try { original.run(); }
        finally { Weakpoints.restore(active,previous); }
        if (contact!=null) {
            for (Wear wear : contact.wear) {
                if (wear.player.getItemInHand(wear.hand) == wear.stack && !wear.stack.isEmpty())
                    com.leva.foodhealing.guard.AdvancedDefense.wearHeld(wear.player, wear.hand, wear.damage);
            }
            if (contact.guarded != null) net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(contact.guarded);
            if (contact.hit!=null) Weakpoints.publish(contact.hit,contact.landed);
            if (contact.landed) contact.strike.confirm();
        }
    }
    public static void flag(Projectile bullet,Entity target,boolean head) {
        var c=active.get();
        if (c!=null && c.hit!=null && c.bullet==bullet && c.target==target)
            c.hit=new WeakpointHit(bullet.getOwner(),bullet,c.hit.target(),Route.TACZ,
                    head?Part.HEAD:Part.BODY,c.hit.point(),null,"tacz-final-headshot");
    }
    public static boolean component(Projectile bullet,Entity victim,DamageSource source,BooleanSupplier nativeHurt) {
        var c=active.get();
        if (c==null || c.bullet!=bullet || c.target!=victim) return nativeHurt.getAsBoolean();
        if (victim instanceof ServerPlayer player) {
            float hp=player.getHealth(), absorption=player.getAbsorptionAmount();
            try (var scope=new CriticalCombat.Damage(player,source,null,c.strike)) {
                boolean accepted=nativeHurt.getAsBoolean();
                if (accepted && (player.getHealth()<hp || player.getAbsorptionAmount()<absorption)) {
                    scope.landed(CriticalFormula.observedLoss(hp, absorption, player.getHealth(), player.getAbsorptionAmount()));
                    c.landed = true;
                }
                return accepted;
            }
        }
        try (var part=new Weakpoints.Attempt(c.hit,source,false,c.strike)) {
            boolean result=part.finish(nativeHurt.getAsBoolean());
            c.landed |= part.landed();
            return result;
        }
    }
}
