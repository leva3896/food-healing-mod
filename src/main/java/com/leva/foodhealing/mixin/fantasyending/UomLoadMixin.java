package com.leva.foodhealing.mixin.fantasyending;

import com.leva.foodhealing.compat.fantasyending.UomLoadCompatibility;
import com.leva.foodhealing.compat.fantasyending.UomLoadAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="com.mega.uom.common.entity.boss.uom.UomWither",remap=false,priority=550)
public abstract class UomLoadMixin implements UomLoadAccess {
    @Shadow public abstract boolean finalSkillComing();
    @Override public boolean foodhealing$loadFinal(){return finalSkillComing();}
    @Unique private boolean foodhealing$loadAttempted;
    @WrapMethod(method="m_7378_(Lnet/minecraft/nbt/CompoundTag;)V")
    private void foodhealing$load(CompoundTag tag,Operation<Void> original) {
        boolean first=!foodhealing$loadAttempted;foodhealing$loadAttempted=true;
        try(var frame=UomLoadCompatibility.open(this,tag,first)){
            original.call(tag);
            frame.completed();
        }
    }
}
