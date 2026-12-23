package com.leva.foodhealing.mixin;

import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Mob.class)
public abstract class CombatMobImpulseMixin {
    @Redirect(method="doHurtTarget", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void foodhealing$observeAttackImpulse(LivingEntity target, double strength, double x, double z) {
        target.knockback(strength, x, z);
        com.leva.foodhealing.CombatStats.afterImpulse((Entity)(Object)this, target);
    }
}
