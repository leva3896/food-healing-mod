package com.leva.foodhealing.mixin;

import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The 1.9.65 forced-hit entry constructs a different result without a flight collision. */
@Pseudo
@Mixin(targets = "mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword", remap = false)
public abstract class SlashBladeSwordContactMixin {
    @Unique private EntityHitResult foodhealing$flightContact;

    @Inject(method = "getRayTrace", at = @At("RETURN"))
    private void foodhealing$rememberFlight(Vec3 start, Vec3 end, CallbackInfoReturnable<EntityHitResult> result) {
        foodhealing$flightContact = result.getReturnValue();
    }

    @Redirect(method = {"m_5790_", "onHitEntity"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z", remap = true))
    private boolean foodhealing$resolveSword(Entity victim, DamageSource source, float amount, EntityHitResult result) {
        if (result != foodhealing$flightContact || !Weakpoints.eligible(victim)) return victim.hurt(source, amount);
        foodhealing$flightContact = null;
        var hit = Weakpoints.projectile((Projectile)(Object)this, victim, source);
        return Weakpoints.resolve(hit, source, () -> victim.hurt(source, amount));
    }
}
