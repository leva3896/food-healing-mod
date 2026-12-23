package com.leva.foodhealing.mixin.hyperlink;
import com.leva.foodhealing.compat.hyperlink.FumetsuAdapter;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Used only when the existing Trial/Invader native-write boundary is not installed. */
@Mixin(value=LivingEntity.class,remap=false,priority=600)
public abstract class FumetsuVanillaWriterMixin {
    @WrapOperation(method="m_6475_(Lnet/minecraft/world/damagesource/DamageSource;F)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;m_21153_(F)V"),require=1,expect=1,allow=1)
    private void foodhealing$fumetsuWriter(LivingEntity target,float requested,Operation<Void> original,DamageSource source,float amount) {
        try(var writer=FumetsuAdapter.nativeWrite(target,source,requested)) { original.call(target,requested); }
    }
}
