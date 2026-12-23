package com.leva.foodhealing.mixin;

import com.leva.foodhealing.client.DodgeRig;
import net.minecraft.client.model.HumanoidModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class DodgeArmorPoseMixin {
    @Inject(method="copyPropertiesTo(Lnet/minecraft/client/model/HumanoidModel;)V",at=@At("RETURN"))
    private void foodhealing$armorJoints(HumanoidModel<?> target,CallbackInfo ci){
        DodgeRig.copyArmor((HumanoidModel<?>)(Object)this,target);
    }
}
