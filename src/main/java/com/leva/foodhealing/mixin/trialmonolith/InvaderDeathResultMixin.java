package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ForgeHooks.class, remap = false)
public abstract class InvaderDeathResultMixin {
    @Inject(method = "onLivingDeath", at = @At("RETURN"), require = 1, expect = 1, allow = 1)
    private static void foodhealing$result(LivingEntity target, DamageSource source, CallbackInfoReturnable<Boolean> ci) {
        InvaderBreakRealmAdapter.deathResult(target, source, ci.getReturnValue());
    }
}
