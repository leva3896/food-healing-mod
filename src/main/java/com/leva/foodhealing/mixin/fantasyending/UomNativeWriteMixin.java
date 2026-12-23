package com.leva.foodhealing.mixin.fantasyending;
import com.leva.foodhealing.compat.fantasyending.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.network.syncher.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets="com.mega.uom.common.entity.boss.uom.UomWither$UomEntityData",remap=false,priority=600)
public abstract class UomNativeWriteMixin {
    @WrapOperation(method="m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
        at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/goals/TimeStopSkillGoal;timeStop(Lcom/mega/uom/common/entity/boss/uom/UomWither;)V"),require=1,expect=1,allow=1)
    private void foodhealing$timeStop(@Coerce Object goal,@Coerce Object target,Operation<Void> original) {
        UomBridgeState.beforeTimeStop(target);
        original.call(goal,target);
        UomBridgeState.afterTimeStop(target);
    }
    @Redirect(method="m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
        at=@At(value="INVOKE",target="Ljava/lang/Math;min(FF)F"),require=1,expect=1,allow=1)
    private float foodhealing$cap(float limit,float accepted,EntityDataAccessor<?> key,Object value,boolean dirty) {
        return UomBridgeState.cap(UomBridgeAuthority.owner(this),UomBridgeAuthority.healthKey(key),value,limit,accepted);
    }
    @WrapOperation(method="m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/network/syncher/SynchedEntityData;m_276349_(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V"),require=1,expect=1,allow=1)
    private void foodhealing$write(@Coerce Object receiver,EntityDataAccessor<?> key,Object value,boolean dirty,Operation<Void> original) {
        UomBridgeState.checkWrite(UomBridgeAuthority.owner(this),UomBridgeAuthority.healthKey(key),value);
        original.call(receiver,key,value,dirty);
    }
}
