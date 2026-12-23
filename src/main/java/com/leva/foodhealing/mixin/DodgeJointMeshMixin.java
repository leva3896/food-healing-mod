package com.leva.foodhealing.mixin;

import com.leva.foodhealing.client.DodgeJointMesh;
import com.leva.foodhealing.client.DodgeRig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
public abstract class DodgeJointMeshMixin {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Inject(method="compile",at=@At("HEAD"),cancellable=true)
    private void foodhealing$joint(PoseStack.Pose pose,VertexConsumer buf,int light,int overlay,
            float r,float g,float b,float a,CallbackInfo ci){
        DodgeRig.Joint joint=DodgeRig.joint((ModelPart)(Object)this);
        if(joint!=null && cubes.size()==1 && DodgeJointMesh.draw(cubes.get(0),joint,pose,buf,light,overlay,r,g,b,a))
            ci.cancel();
    }
}
