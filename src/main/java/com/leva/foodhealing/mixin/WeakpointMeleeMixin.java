package com.leva.foodhealing.mixin;

import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Player.class)
public abstract class WeakpointMeleeMixin {
    @Redirect(method="attack",at=@At(value="INVOKE",remap=false,
            target="Lnet/minecraftforge/common/ForgeHooks;getCriticalHit(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;ZF)Lnet/minecraftforge/event/entity/player/CriticalHitEvent;"),require=1,allow=1)
    private net.minecraftforge.event.entity.player.CriticalHitEvent foodhealing$groundCriticalDefaults(
            Player attacker, Entity target, boolean fallingCritical, float initialModifier) {
        return net.minecraftforge.common.ForgeHooks.getCriticalHit(attacker,target,false,fallingCritical?1.0f:initialModifier);
    }

    @Redirect(method="attack",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean foodhealing$primary(Entity victim, DamageSource source, float amount) {
        return Weakpoints.melee(victim,source,amount);
    }
    @Redirect(method="attack", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V", ordinal=0))
    private void foodhealing$observeAttackImpulse(LivingEntity target, double strength, double x, double z) {
        target.knockback(strength, x, z);
        com.leva.foodhealing.CombatStats.afterImpulse((Entity)(Object)this, target);
    }
}
