package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import io.github.kosianodangoo.trialmonolith.common.helper.EntityHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityHelper.class, remap = false)
public abstract class InvaderRemovalPermitMixin {
    @Inject(method = "cannotBeRemoved", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private static void foodhealing$terminalOnly(Entity target, CallbackInfoReturnable<Boolean> ci) {
        if (target instanceof LivingEntity living && InvaderBreakRealmAdapter.accepted(living)) ci.setReturnValue(false);
    }
}
