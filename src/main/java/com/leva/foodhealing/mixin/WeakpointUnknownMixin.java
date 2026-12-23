package com.leva.foodhealing.mixin;

import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class WeakpointUnknownMixin {
    @org.spongepowered.asm.mixin.Shadow protected abstract void actuallyHurt(DamageSource source, float amount);

    // Unlocated and PvP contacts can finish their repeats inside the primary actuallyHurt.
    // Leave totem, death, loot and kill credit to the outer hurt that is about to reach them.
    @Inject(method="hurt", at=@At(value="INVOKE", ordinal=1,
            target="Lnet/minecraft/world/entity/LivingEntity;isDeadOrDying()Z"), cancellable=true, require=1)
    private void foodhealing$singleTerminal(DamageSource source, float amount,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> callback) {
        if (com.leva.foodhealing.DamageEventHandler.outerFinishesDeath((LivingEntity)(Object)this, source))
            callback.setReturnValue(true);
    }

    // Both native branches dispatch virtually on this entity. Preserve provider overrides.
    @Redirect(method="hurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"),require=2,allow=2)
    private void foodhealing$measureUnlocated(LivingEntity self,DamageSource source,float amount) {
        try (var attempt = Weakpoints.unlocated(self,source)) {
            com.leva.foodhealing.critical.CriticalCombat.playerDamage(self,source,()->actuallyHurt(source,amount));
            if (attempt!=null) attempt.finish(true);
        }
    }

    @Inject(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V",shift=At.Shift.AFTER))
    private void foodhealing$unlocated(DamageSource source,float amount,CallbackInfo ci) {
        Weakpoints.healthWrite((LivingEntity)(Object)this,source);
    }
    @Inject(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V",ordinal=0,shift=At.Shift.AFTER))
    private void foodhealing$absorption(DamageSource source,float amount,CallbackInfo ci) {
        Weakpoints.absorptionWrite((LivingEntity)(Object)this,source);
    }
}
