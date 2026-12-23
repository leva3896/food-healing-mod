package com.leva.foodhealing.mixin;

import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ThrownTrident.class)
public abstract class WeakpointTridentMixin {
    @Redirect(method="onHitEntity",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean foodhealing$contact(Entity victim,DamageSource source,float amount) {
        if (!Weakpoints.eligible(victim)) return victim.hurt(source,amount);
        var hit=Weakpoints.projectile((ThrownTrident)(Object)this,victim,source);
        return Weakpoints.resolve(hit,source,()->victim.hurt(source,amount));
    }
}
