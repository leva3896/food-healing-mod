package com.leva.foodhealing.mixin.mekanism;

import com.leva.foodhealing.compat.MekanismRadiationCompatibility;
import mekanism.api.radiation.IRadiationManager;
import mekanism.api.radiation.capability.IRadiationEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mekanism.common.lib.radiation.capability.DefaultRadiationEntity", remap = false)
public abstract class RadiationEntityMixin {
    @Inject(method = "update(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"),
            require = 1, expect = 1, allow = 1, remap = false)
    private void foodhealing$beforeRadiationEffects(LivingEntity entity, CallbackInfo ci) {
        if (entity instanceof ServerPlayer player && IRadiationManager.INSTANCE.isRadiationEnabled()
                && MekanismRadiationCompatibility.eligible(player))
            ((IRadiationEntity) this).set(0);
    }
}
