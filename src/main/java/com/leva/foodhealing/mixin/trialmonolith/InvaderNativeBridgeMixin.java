package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import com.leva.foodhealing.compat.InvaderChunkLifecycle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "io.github.kosianodangoo.trialmonolith.common.entity.invadermonolith.InvaderMonolithEntity", remap = false)
public abstract class InvaderNativeBridgeMixin extends Monster {
    protected InvaderNativeBridgeMixin(EntityType<? extends Monster> type, Level level) { super(type, level); }
    @Inject(method = "m_6469_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> ci) {
        ci.setReturnValue(InvaderBreakRealmAdapter.hurt(this, source, amount, () -> super.hurt(source, amount)));
    }
    @Inject(method = "m_6475_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$body(DamageSource source, float amount, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.scope(this, source)) {
            InvaderBreakRealmAdapter.body(this, source, () -> super.actuallyHurt(source, amount));
            ci.cancel();
        }
    }
    @Inject(method = "m_6667_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$death(DamageSource source, CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.terminal(this) && !InvaderBreakRealmAdapter.beginDeath(this, source)) ci.cancel();
    }
    @Inject(method = "m_142687_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$nativeRemoval(Entity.RemovalReason reason, CallbackInfo ci) {
        if (reason == Entity.RemovalReason.KILLED && InvaderBreakRealmAdapter.accepted(this)) {
            super.remove(reason); ci.cancel();
        }
    }
    @Inject(method = "onRemovedFromWorld", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$removedHook(CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.accepted(this) || InvaderChunkLifecycle.permitsTrackingEnd(this)) {
            super.onRemovedFromWorld(); ci.cancel();
        }
    }
    @Inject(method = "m_21525_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$terminalAi(CallbackInfoReturnable<Boolean> ci) {
        if (InvaderBreakRealmAdapter.accepted(this)) ci.setReturnValue(true);
    }
    @Inject(method = "m_8119_", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$terminalTick(CallbackInfo ci) {
        if (InvaderBreakRealmAdapter.accepted(this)) { super.tick(); ci.cancel(); }
    }
}
