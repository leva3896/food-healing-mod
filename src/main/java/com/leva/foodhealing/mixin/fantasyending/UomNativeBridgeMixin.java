package com.leva.foodhealing.mixin.fantasyending;

import com.leva.foodhealing.compat.fantasyending.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.ForgeHooks;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.objectweb.asm.Opcodes;

@Pseudo
@Mixin(targets="com.mega.uom.common.entity.boss.uom.UomWither",remap=false,priority=600)
public abstract class UomNativeBridgeMixin implements UomBridgeAccess {
    @Shadow private float maxDamagePertick;
    @Shadow private int customInvulnerableTime;
    @Shadow public abstract boolean finalSkillComing();
    @Shadow protected abstract void actuallyHurt0(DamageSource source,float amount);

    @Override public boolean foodhealing$bridgeEligible(Object source) { return UomBridgeAuthority.eligible(this,source); }
    @Override public UomBridgeState.Health foodhealing$bridgeHealth() { return UomBridgeAuthority.health(this,maxDamagePertick,finalSkillComing()); }
    @Override public boolean foodhealing$bridgeFollowup() { return UomBridgeAuthority.followup(); }
    @Override public UomBridgeAccess.Transition foodhealing$bridgeTransition(Object source) { return UomBridgeAuthority.transition(this,source); }

    @WrapMethod(method="m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    private boolean foodhealing$hit(DamageSource source,float amount,Operation<Boolean> original) {
        try (UomBridgeState.Frame ignored=UomBridgeState.open(this,source)) { return original.call(source,amount); }
    }
    @WrapMethod(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V")
    private void foodhealing$native(DamageSource source,float amount,Operation<Void> original) {
        if (!UomBridgeState.enterNative(this,source)) return;
        try { original.call(source,amount); }
        catch(UomBridgeState.LowHpAbort invalidated) {
            // Never disguise an unexpected failure after native global side effects as cancellation.
            if(invalidated.sideEffectsStarted())throw invalidated;
        }
        finally { UomBridgeState.leaveNative(this,source); }
    }
    @Inject(method="m_6475_(Lnet/minecraft/world/damagesource/DamageSource;F)V",
        at=@At(value="FIELD",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;customInvulnerableTime:I",opcode=Opcodes.PUTFIELD),require=1,expect=1,allow=1)
    private void foodhealing$connect(DamageSource source,float amount,CallbackInfo ci) {
        if (!UomBridgeState.beginAdded(this,source,amount)) return;
        try { actuallyHurt0(source,amount); } finally { UomBridgeState.endAdded(this,source); }
    }
    @Redirect(method={"m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z","m_6475_(Lnet/minecraft/world/damagesource/DamageSource;F)V"},
        at=@At(value="FIELD",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;customInvulnerableTime:I",opcode=Opcodes.GETFIELD),require=2,expect=2,allow=2)
    private int foodhealing$timer(@Coerce Object target,DamageSource source,float amount) {
        return UomBridgeState.bypassTimer(target,source)?0:customInvulnerableTime;
    }
    @WrapOperation(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;m_21153_(F)V"),require=1,expect=1,allow=1)
    private void foodhealing$nativeWrite(@Coerce Object receiver,float requested,Operation<Void> original,DamageSource source,float amount) {
        try(var write=UomBridgeState.nativeWrite(this,source,requested)) {
            original.call(receiver,requested);
        }
    }

    @Redirect(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lnet/minecraftforge/common/ForgeHooks;onLivingHurt(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F"),require=1,expect=1,allow=1)
    private float foodhealing$hurt(LivingEntity target,DamageSource source,float amount) {
        return UomBridgeState.filter(this,source,ForgeHooks.onLivingHurt(target,source,amount));
    }
    @Redirect(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F"),require=1,expect=1,allow=1)
    private float foodhealing$damage(LivingEntity target,DamageSource source,float amount) {
        return UomBridgeState.filter(this,source,ForgeHooks.onLivingDamage(target,source,amount));
    }
    @WrapOperation(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;m_21161_(Lnet/minecraft/world/damagesource/DamageSource;F)F"),require=1,expect=1,allow=1)
    private float foodhealing$armor(@Coerce Object target,DamageSource source,float amount,Operation<Float> original) { return UomBridgeState.filter(this,source,original.call(target,source,amount)); }
    @WrapOperation(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;m_6515_(Lnet/minecraft/world/damagesource/DamageSource;F)F"),require=1,expect=1,allow=1)
    private float foodhealing$magic(@Coerce Object target,DamageSource source,float amount,Operation<Float> original) { return UomBridgeState.filter(this,source,original.call(target,source,amount)); }
    @Inject(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;m_6103_()F",ordinal=0),cancellable=true,require=1,expect=1,allow=1)
    private void foodhealing$beforeAbsorption(DamageSource source,float amount,CallbackInfo ci) { if (UomBridgeState.abort(this)) ci.cancel(); }
    @Inject(method="actuallyHurt0(Lnet/minecraft/world/damagesource/DamageSource;F)V",at=@At(value="INVOKE",target="Lcom/mega/uom/common/entity/boss/uom/UomWither;m_21231_()Lnet/minecraft/world/damagesource/CombatTracker;"),cancellable=true,require=1,expect=1,allow=1)
    private void foodhealing$beforeTracker(DamageSource source,float amount,CallbackInfo ci) { if (UomBridgeState.abort(this)) ci.cancel(); }
}
