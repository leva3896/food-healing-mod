package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.TrialBreakRealmAdapter;
import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Native write boundary shared by exact Trial cap permission and Invader's scoped entity ledger. */
@Mixin(LivingEntity.class)
public abstract class TrialBreakRealmWriteMixin {
    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/damagesource/CombatTracker;recordDamage(Lnet/minecraft/world/damagesource/DamageSource;F)V"), require = 1, expect = 1, allow = 1)
    private void foodhealing$postAbsorption(CombatTracker tracker, DamageSource source, float amount) {
        tracker.recordDamage(source, amount);
        // Observe the native final damage after event processing and absorption, including L2's moved event.
        TrialBreakRealmAdapter.finalDamage((LivingEntity) (Object) this, source, amount);
        InvaderBreakRealmAdapter.postAbsorption((LivingEntity) (Object) this, source, amount);
    }

    @Redirect(method = "actuallyHurt", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"), require = 1, expect = 1, allow = 1)
    private void foodhealing$trialNativeWrite(LivingEntity target, float requested, DamageSource source, float amount) {
        try (var nativeWrite = com.leva.foodhealing.compat.hyperlink.FumetsuAdapter.nativeWrite(target, source, requested)) {
            if (!InvaderBreakRealmAdapter.writeHealth(target, source)) TrialBreakRealmAdapter.writeHealth(target, source, requested);
        }
    }
}
