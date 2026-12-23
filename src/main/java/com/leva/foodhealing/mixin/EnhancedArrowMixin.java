package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileProvenance;
import com.leva.foodhealing.CrossbowInfinity;
import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.leva.foodhealing.CrossbowProjectileSpeed;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class EnhancedArrowMixin implements com.leva.foodhealing.CrossbowArrowVisual, com.leva.foodhealing.CrossbowPowerSnapshot {
    @Unique private int foodhealing$capturedPower = -1;
    @Unique private int foodhealing$effectivePower;
    public int foodhealing$capturedPower() { return foodhealing$capturedPower; }
    public int foodhealing$effectivePower() { return foodhealing$effectivePower; }
    public void foodhealing$capturePower(int stored, int effective) {
        foodhealing$capturedPower = stored; foodhealing$effectivePower = effective;
    }

    @Shadow private double baseDamage;
    @Unique private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> foodhealing$quietTrailData =
            net.minecraft.network.syncher.SynchedEntityData.defineId(AbstractArrow.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    @Inject(method="defineSynchedData",at=@At("TAIL"))
    private void foodhealing$defineVisual(CallbackInfo ci) {
        ((AbstractArrow)(Object)this).getEntityData().define(foodhealing$quietTrailData, false);
    }
    public boolean foodhealing$quietTrail() { return ((AbstractArrow)(Object)this).getEntityData().get(foodhealing$quietTrailData); }
    public void foodhealing$quietTrail(boolean quiet) { ((AbstractArrow)(Object)this).getEntityData().set(foodhealing$quietTrailData, quiet); }
    // Only tick's particle condition changes. Damage, native flags and saved crit stay untouched.
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;isCritArrow()Z"),require=1)
    private boolean foodhealing$flightCritParticles(AbstractArrow arrow) {
        return arrow.isCritArrow() && !foodhealing$quietTrail();
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void foodhealing$saveVisual(CompoundTag saved, CallbackInfo ci) {
        if (foodhealing$quietTrail()) saved.putBoolean(SAVE_KEY, true);
    }
    @Redirect(method="onHitEntity",at=@At(value="FIELD",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;baseDamage:D",opcode=180),require=1)
    private double foodhealing$powerBase(AbstractArrow arrow, EntityHitResult hit) {
        return baseDamage + com.leva.foodhealing.CrossbowPower.bonus(arrow, hit.getEntity());
    }

    @Shadow protected boolean inGround;
    @Unique private boolean foodhealing$hit;
    @Unique private boolean foodhealing$acceptedEnderman;
    @Unique private boolean foodhealing$noPhysics;
    @Unique private boolean foodhealing$dragObserved;
    @Unique private boolean foodhealing$gravity;
    @Unique private double foodhealing$drag;

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void foodhealing$entityImpact(EntityHitResult hit, CallbackInfo ci) {
        foodhealing$hit = true;
        foodhealing$acceptedEnderman = false;
        AbstractArrow arrow=(AbstractArrow)(Object)this;
        if (CrossbowInfinity.enforce(arrow) || CrossbowProjectileSpeed.rejectMalformed(arrow)) ci.cancel();
    }
    @Redirect(method="onHitEntity",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=1)
    private boolean foodhealing$scopedHurt(net.minecraft.world.entity.Entity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        AbstractArrow arrow=(AbstractArrow)(Object)this;
        try (var hit = Weakpoints.eligible(target)
                ? new Weakpoints.Attempt(Weakpoints.projectile(arrow,target,source),source) : null) {
            var result = com.leva.foodhealing.CrossbowProjectileImmunity.hurtArrow(arrow,target,source,amount);
            foodhealing$acceptedEnderman = result.bypassedEnderman();
            return hit == null ? result.accepted() : hit.finish(result.accepted());
        }
    }
    // Only the post-hurt early return operand. Keep the pre-hurt Enderman fire exemption intact.
    @ModifyVariable(method="onHitEntity", at=@At(value="LOAD", ordinal=0), ordinal=0,
            slice=@Slice(from=@At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z")),
            require=1, expect=1, allow=1)
    private boolean foodhealing$endermanPostHit(boolean nativeEnderman) {
        return nativeEnderman && !foodhealing$acceptedEnderman;
    }
    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void foodhealing$blockImpact(BlockHitResult hit, CallbackInfo ci) { foodhealing$hit = true; }
    @Redirect(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;length()D", ordinal = 0))
    private double foodhealing$damageSpeed(Vec3 physical) {
        Vec3 shadow = CrossbowProjectileSpeed.shadow((AbstractArrow)(Object)this);
        return shadow == null ? physical.length() : shadow.length();
    }
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 foodhealing$observeNativeDrag(Vec3 physical, double drag) {
        foodhealing$dragObserved = true; foodhealing$drag = drag;
        foodhealing$gravity = !((AbstractArrow)(Object)this).isNoGravity() && !foodhealing$noPhysics;
        return physical.scale(drag);
    }
    @Inject(method = "tick", at = @At("TAIL"))
    private void foodhealing$advanceShadow(CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (arrow.isAlive() && !foodhealing$hit && foodhealing$dragObserved)
            CrossbowProjectileSpeed.advance(arrow, foodhealing$drag, foodhealing$gravity);
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void foodhealing$readShadow(CompoundTag saved, CallbackInfo ci) {
        AbstractArrow arrow=(AbstractArrow)(Object)this;
        com.leva.foodhealing.CrossbowPower.restore(arrow);
        if (!CrossbowInfinity.enforce(arrow)) CrossbowProjectileSpeed.restoreMotion(arrow, saved);
        foodhealing$quietTrail(com.leva.foodhealing.CrossbowPower.supported(arrow) && arrow.shotFromCrossbow()
                && saved.contains(SAVE_KEY, net.minecraft.nbt.Tag.TAG_BYTE) && saved.getByte(SAVE_KEY) == 1);
    }
    @Inject(method="tryPickup",at=@At("HEAD"),cancellable=true)
    private void foodhealing$noFreePickup(Player player,CallbackInfoReturnable<Boolean> ci) {
        if (CrossbowInfinity.enforce((AbstractArrow)(Object)this)) ci.setReturnValue(false);
    }
    @Inject(method = "onHitBlock", at = @At("RETURN"))
    private void foodhealing$afterNativeImpact(BlockHitResult hit, CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        if (CrossbowProjectileProvenance.shouldClean(arrow)) arrow.discard();
    }
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void foodhealing$loadedStuckArrow(CallbackInfo ci) {
        AbstractArrow arrow = (AbstractArrow)(Object)this;
        foodhealing$hit = false; foodhealing$dragObserved = false; foodhealing$noPhysics = arrow.isNoPhysics();
        if (CrossbowInfinity.enforce(arrow) || CrossbowProjectileSpeed.rejectMalformed(arrow)) { ci.cancel(); return; }
        if (inGround && CrossbowProjectileProvenance.shouldClean(arrow)) { arrow.discard(); ci.cancel(); }
    }
}
