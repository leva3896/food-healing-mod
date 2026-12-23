package com.leva.foodhealing.mixin.fantasyending;

import com.leva.foodhealing.compat.fantasyending.UomLoadState;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=LivingEntity.class,remap=false,priority=550)
public abstract class LivingUomLoadMixin {
    @WrapOperation(method="m_7378_(Lnet/minecraft/nbt/CompoundTag;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;m_21153_(F)V"),require=1,expect=1,allow=1)
    private void foodhealing$loadHealth(LivingEntity receiver,float health,Operation<Void> original,CompoundTag tag){
        boolean opened=UomLoadState.beginSetter(receiver,tag,health),returned=false;
        try{original.call(receiver,health);returned=true;}
        finally{UomLoadState.endSetter(opened,returned);}
    }
}
