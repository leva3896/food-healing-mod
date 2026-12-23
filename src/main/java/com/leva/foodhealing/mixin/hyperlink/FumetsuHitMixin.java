package com.leva.foodhealing.mixin.hyperlink;

import com.leva.foodhealing.compat.hyperlink.FumetsuAdapter;
import com.leva.foodhealing.compat.hyperlink.FumetsuHealthAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="com.sakurafuld.hyperdaimc.content.hyper.fumetsu.FumetsuEntity",remap=false,priority=600)
public abstract class FumetsuHitMixin extends Monster {
    protected FumetsuHitMixin(EntityType<? extends Monster> type,Level level) { super(type,level); }
    @WrapMethod(method="m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    private boolean foodhealing$fumetsuHit(DamageSource source,float amount,Operation<Boolean> original) {
        try(var frame=FumetsuAdapter.open(this,source,getEntityData(),((FumetsuHealthAccess)this).foodhealing$fumetsuHealthKey(),amount)) {
            return original.call(source,amount);
        }
    }
}
