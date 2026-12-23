package com.leva.foodhealing.mixin;

import com.leva.foodhealing.client.DodgeRig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class DodgePlayerModelMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("RETURN"))
    private void foodhealing$parts(LivingEntity actor,float swing,float stride,float age,float yaw,float pitch,CallbackInfo ci){
        DodgeRig.animate((PlayerModel<?>)(Object)this,actor);
    }
    @Inject(method="translateToHand",at=@At("RETURN"))
    private void foodhealing$wrist(HumanoidArm arm,PoseStack pose,CallbackInfo ci){
        DodgeRig.hand((PlayerModel<?>)(Object)this,arm,pose);
    }
}
