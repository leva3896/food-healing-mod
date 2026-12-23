package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowIFrames;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Count native outer hurt layers only while an exact projectile invocation is on the stack.
 * Needed for same-source reentry from Player's pre-super LivingAttackEvent; no damage rule changes here. */
@Mixin({Player.class,ServerPlayer.class})
public abstract class PlayerHurtScopeMixin {
    @Inject(method="hurt",at=@At("HEAD"))
    private void foodhealing$enterPlayerHurt(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci) { CrossbowIFrames.enterHurt(); }
    @Inject(method="hurt",at=@At("RETURN"))
    private void foodhealing$exitPlayerHurt(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci) { CrossbowIFrames.exitHurt(); }
}
