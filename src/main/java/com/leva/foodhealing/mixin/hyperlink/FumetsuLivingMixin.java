package com.leva.foodhealing.mixin.hyperlink;
import com.leva.foodhealing.compat.hyperlink.FumetsuAdapter;
import com.leva.foodhealing.compat.hyperlink.FumetsuHealthAccess;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.*;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=LivingEntity.class,remap=false,priority=600)
public abstract class FumetsuLivingMixin implements FumetsuHealthAccess {
    @Shadow @Final private static EntityDataAccessor<Float> f_20961_;
    @Override public Object foodhealing$fumetsuHealthKey() { return f_20961_; }
    @WrapMethod(method="m_21223_()F")
    private float foodhealing$fumetsuRead(Operation<Float> original) {
        try(var read=FumetsuAdapter.read(this)) { return original.call(); }
    }
}
