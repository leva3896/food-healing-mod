package com.leva.foodhealing.mixin;

import com.leva.foodhealing.ImmovableMasteryController;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.Map;

@Mixin(Explosion.class)
public abstract class ImmovableExplosionMixin {
    @org.spongepowered.asm.mixin.Unique private Entity foodhealing$guardedTarget;

    @Redirect(method="explode", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean foodhealing$blastHit(Entity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        foodhealing$guardedTarget = null;
        var direct = ((Explosion)(Object)this).getDirectSourceEntity();
        var bomb = direct instanceof com.leva.foodhealing.guard.LichBlastSource
                && direct instanceof net.minecraft.world.entity.projectile.Projectile projectile ? projectile : null;
        boolean guardian = com.leva.foodhealing.guard.GuardSequence.isExplosion(source);
        if ((guardian || bomb != null) && target instanceof net.minecraft.server.level.ServerPlayer player
                && com.leva.foodhealing.dodge.ServerDodge.immune(player)) {
            foodhealing$guardedTarget = target;
            return false;
        }
        if (!(target instanceof net.minecraft.server.level.ServerPlayer p) || !(p.isBlocking() || com.leva.foodhealing.guard.AdvancedDefense.needsScope(p))) return target.hurt(source, amount);
        try (var blast = com.leva.foodhealing.guard.GuardImpact.enter(target, source, true)) {
            boolean damaged = guardian ? com.leva.foodhealing.guard.GuardSequence.hit(target, source, () -> target.hurt(source, amount))
                    : bomb == null ? target.hurt(source, amount)
                    : com.leva.foodhealing.guard.SpecialContact.lichProjectile(target, bomb, source, amount);
            if (blast.perfect()) foodhealing$guardedTarget = target;
            return damaged;
        }
    }

    @Redirect(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void foodhealing$explosionImpulse(Entity target, Vec3 velocity) {
        if (target != foodhealing$guardedTarget && !ImmovableMasteryController.protects(target)) target.setDeltaMovement(velocity);
    }
    @Redirect(method = "explode", at = @At(value = "INVOKE",
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object foodhealing$explosionPacketImpulse(Map<Player, Vec3> hits, Object key, Object value) {
        Player player = (Player) key;
        return hits.put(player, (player == foodhealing$guardedTarget || ImmovableMasteryController.protects(player)) ? Vec3.ZERO : (Vec3) value);
    }
}
