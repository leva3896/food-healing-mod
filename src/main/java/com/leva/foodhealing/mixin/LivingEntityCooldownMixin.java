package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowIFrames;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.objectweb.asm.Opcodes;

/** Forge 47.2.0 LivingEntity.hurt has one invulnerableTime read: the >10 cooldown branch.
 * Return a comparison operand only; never write the target timer or change other immunity gates. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCooldownMixin {
    @Inject(method="hurt",at=@At("HEAD"))
    private void foodhealing$enterHurt(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci) { CrossbowIFrames.enterHurt(); }
    @Inject(method="hurt",at=@At("RETURN"))
    private void foodhealing$exitHurt(DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci) { CrossbowIFrames.exitLivingHurt((LivingEntity)(Object)this,source,ci.getReturnValue()); }
    @Redirect(method="hurt",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/LivingEntity;invulnerableTime:I",opcode=Opcodes.GETFIELD),require=1)
    private int foodhealing$normalCooldown(LivingEntity target,DamageSource source,float amount) {
        return CrossbowIFrames.consume(target,source) ? 0 : target.invulnerableTime;
    }
}
