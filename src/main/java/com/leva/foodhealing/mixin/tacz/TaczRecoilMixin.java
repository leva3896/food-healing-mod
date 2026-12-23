package com.leva.foodhealing.mixin.tacz;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tacz.guns.client.event.CameraSetupEvent", remap = false)
public abstract class TaczRecoilMixin {
    @Inject(method = "initialCameraRecoil", at = @At("HEAD"), cancellable = true, require = 1)
    private static void foodhealing$skipShotImpulse(com.tacz.guns.api.event.common.GunFireEvent event, CallbackInfo callback) {
        if (!event.getLogicalSide().isClient()) return;
        var player = Minecraft.getInstance().player;
        if (player != null && event.getShooter() == player && AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.RECOIL_REDUCTION))
            callback.cancel();
    }
}
