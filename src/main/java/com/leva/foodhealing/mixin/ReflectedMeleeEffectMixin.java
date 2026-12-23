package com.leva.foodhealing.mixin;

import com.leva.foodhealing.guard.MeleeEffectContact;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Mob.class)
public abstract class ReflectedMeleeEffectMixin {
    @Redirect(method="doHurtTarget", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean foodhealing$nativeMelee(Entity victim, DamageSource source, float damage) {
        return MeleeEffectContact.attack((Mob)(Object)this, victim, source, damage);
    }
}
