package com.leva.foodhealing.mixin.fantasyending;

import com.leva.foodhealing.compat.fantasyending.UomLoadCompatibility;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets="com.mega.uom.common.entity.boss.uom.UomWither$UomEntityData",remap=false,priority=550)
public abstract class UomLoadWriteMixin {
    @WrapOperation(method="m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
        at=@At(value="INVOKE",target="Lcom/mega/uom/mixin/LivingEntityAccessor;HEALTH()Lnet/minecraft/network/syncher/EntityDataAccessor;"),require=1,expect=1,allow=1)
    private EntityDataAccessor<Float> foodhealing$loadComparison(Operation<EntityDataAccessor<Float>> original,
            EntityDataAccessor<?> key,Object value,boolean dirty){
        EntityDataAccessor<Float> health=original.call();
        // Only the comparison result changes. Original key/value/dirty reach the original parent writer.
        return UomLoadCompatibility.comparison(this,key,value)?null:health;
    }
}
