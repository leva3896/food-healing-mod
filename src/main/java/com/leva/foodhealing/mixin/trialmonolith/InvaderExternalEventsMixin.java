package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import net.minecraftforge.event.entity.living.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skips only the exact external immortality listener; other listeners/cancellation remain native. */
@Mixin(targets = "io.github.kosianodangoo.trialmonolith.common.handler.TTMForgeEventHandler", remap = false)
public abstract class InvaderExternalEventsMixin {
    @Inject(method = "onLivingAttack", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private static void foodhealing$attack(LivingAttackEvent event, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.scope(event.getEntity(), event.getSource())) ci.cancel();
    }
    @Inject(method = "onLivingHurt", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private static void foodhealing$hurt(LivingHurtEvent event, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.scope(event.getEntity(), event.getSource())) ci.cancel();
    }
    @Inject(method = "onLivingDamage", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private static void foodhealing$damage(LivingDamageEvent event, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.scope(event.getEntity(), event.getSource())) ci.cancel();
    }
    @Inject(method = "onLivingDeath", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private static void foodhealing$death(LivingDeathEvent event, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.deathScope(event.getEntity(), event.getSource())) ci.cancel();
    }
}
