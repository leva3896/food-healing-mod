package com.leva.foodhealing.mixin.endinglibrary;

import com.leva.foodhealing.compat.endinglibrary.UomTimeStopAttack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="com.mega.endinglib.common.eventhandler.CommonEventHandler$TimeStopEvents",remap=false)
public class UomTimeStopAttackMixin {
    @WrapOperation(method="attack(Lnet/minecraftforge/event/entity/player/AttackEntityEvent;)V",
        at=@At(value="INVOKE",target="Lcom/mega/endinglib/util/time/TimeStopUtils;canMove(Lnet/minecraft/world/entity/Entity;)Z",ordinal=0),
        require=1,expect=1,allow=1)
    private static boolean foodhealing$uomAttack(Entity player,Operation<Boolean> original,AttackEntityEvent event){
        boolean nativeResult=original.call(player);
        return UomTimeStopAttack.result(nativeResult,player,event);
    }
}
