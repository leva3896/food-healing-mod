package com.leva.foodhealing.mixin;

import com.leva.foodhealing.client.DodgeRig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class DodgePlayerPoseMixin {
    @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"))
    private void foodhealing$begin(AbstractClientPlayer p,float yaw,float partial,PoseStack stack,MultiBufferSource buf,int light,CallbackInfo ci){
        DodgeRig.enter(p,((PlayerRenderer)(Object)this).getModel(),stack,partial);
    }
    @Inject(method="setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",at=@At("RETURN"))
    private void foodhealing$face(AbstractClientPlayer p,PoseStack stack,float age,float yaw,float partial,CallbackInfo ci){
        DodgeRig.face(p,stack,yaw,partial);
    }
    @Inject(method="render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("RETURN"))
    private void foodhealing$end(AbstractClientPlayer p,float yaw,float partial,PoseStack stack,MultiBufferSource buf,int light,CallbackInfo ci){DodgeRig.exit(p);}
}
