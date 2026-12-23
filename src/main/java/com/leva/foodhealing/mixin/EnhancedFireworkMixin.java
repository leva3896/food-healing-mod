package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileSpeed;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.Predicate;

/** Only owned Speed crossbow rockets use the current segment instead of native post-move lookahead. */
@Mixin(FireworkRocketEntity.class)
public abstract class EnhancedFireworkMixin extends Projectile implements com.leva.foodhealing.CrossbowPowerSnapshot {
    @Unique private int foodhealing$capturedPower = -1;
    @Unique private int foodhealing$effectivePower;
    public int foodhealing$capturedPower() { return foodhealing$capturedPower; }
    public int foodhealing$effectivePower() { return foodhealing$effectivePower; }
    public void foodhealing$capturePower(int stored, int effective) {
        foodhealing$capturedPower = stored; foodhealing$effectivePower = effective;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void foodhealing$restorePower(net.minecraft.nbt.CompoundTag saved, CallbackInfo ci) {
        com.leva.foodhealing.CrossbowPower.restore(this);
    }

    protected EnhancedFireworkMixin(net.minecraft.world.entity.EntityType<? extends Projectile> type, net.minecraft.world.level.Level level) { super(type,level); }
    @Shadow private boolean isAttachedToEntity() { throw new AssertionError(); }
    @Unique private HitResult foodhealing$currentHit;
    @Unique private Vec3 foodhealing$movement;
    @Unique private MoverType foodhealing$mover;

    @Unique private float foodhealing$explosionBase;
    // Observe the native base local without modifying it; each target decides its own Power entitlement.
    @ModifyVariable(method="dealExplosionDamage",at=@At("STORE"),ordinal=0)
    private float foodhealing$rememberBase(float base) { foodhealing$explosionBase = base; return base; }
    @Shadow private net.minecraft.world.entity.LivingEntity attachedToEntity;

    // Native attached and area paths each call LivingEntity.hurt once. Each target gets its own permit.
    @Redirect(method="dealExplosionDamage",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=2)
    private boolean foodhealing$scopedHurt(net.minecraft.world.entity.LivingEntity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        FireworkRocketEntity rocket = (FireworkRocketEntity)(Object)this;
        double bonus = com.leva.foodhealing.CrossbowPower.bonus(rocket, target);
        if (bonus > 0 && foodhealing$explosionBase > 0) {
            float base = foodhealing$explosionBase + (float)bonus;
            amount = target == attachedToEntity ? base : base * (float)Math.sqrt((5.0D - (double)rocket.distanceTo(target)) / 5.0D);
        }
        return com.leva.foodhealing.CrossbowIFrames.hurt(rocket,target,source,amount);
    }
    @Inject(method = "tick", at = @At("HEAD"))
    private void foodhealing$resetSegment(CallbackInfo ci) { foodhealing$currentHit = null; }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FireworkRocketEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void foodhealing$currentSegment(FireworkRocketEntity rocket, MoverType mover, Vec3 delta) {
        if (!CrossbowProjectileSpeed.enhanced(rocket) || !rocket.isShotAtAngle() || isAttachedToEntity() || rocket.noPhysics) {
            rocket.move(mover,delta); return;
        }
        // Native closest block/entity selection, owner predicate and 0.3F entity margin.
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(rocket, candidate -> canHitEntity(candidate));
        if (hit instanceof EntityHitResult entityHit) {
            // This native overload returns entity.position, not the selected AABB entry point.
            // Recover that point with the same native AABB.clip and exact widened float margin.
            Vec3 contact = entityHit.getEntity().getBoundingBox().inflate((double)0.3F)
                    .clip(rocket.position(),rocket.position().add(delta)).orElse(rocket.position());
            hit = new EntityHitResult(entityHit.getEntity(),contact);
        }
        foodhealing$currentHit = hit; foodhealing$movement = delta; foodhealing$mover = mover;
        if (hit.getType() == HitResult.Type.MISS) rocket.move(mover,delta);
        // A hit waits for the native Forge impact gate below before moving or dispatching.
    }
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult foodhealing$noLookahead(Entity rocket, Predicate<Entity> predicate) {
        return foodhealing$currentHit != null ? foodhealing$currentHit : ProjectileUtil.getHitResultOnMoveVector(rocket,predicate);
    }
    @Redirect(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/event/ForgeEventFactory;onProjectileImpact(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/world/phys/HitResult;)Z", remap = false))
    private boolean foodhealing$impactGate(Projectile projectile, HitResult hit) {
        boolean cancelled = ForgeEventFactory.onProjectileImpact(projectile,hit);
        if (foodhealing$currentHit == hit && hit.getType() != HitResult.Type.MISS) {
            if (cancelled) projectile.move(foodhealing$mover,foodhealing$movement);
            else projectile.setPos(hit.getLocation());
        }
        return cancelled;
    }
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void foodhealing$oneExplosion(CallbackInfo ci) {
        // Native tick can reach lifetime expiry after onHit has already exploded this tick.
        if ((CrossbowProjectileSpeed.enhanced(this) || com.leva.foodhealing.CrossbowPower.valid(this)) && isRemoved()) ci.cancel();
    }
}
