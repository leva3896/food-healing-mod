package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = Projectile.class, remap = false)
public abstract class InvaderArrowEligibilityMixin {
    @Redirect(method = "m_5603_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;m_271807_()Z"), require = 1, expect = 1, allow = 1)
    private boolean foodhealing$candidate(Entity target) {
        return ((Object) this instanceof AbstractArrow arrow && InvaderBreakRealmAdapter.arrow(arrow, target)) || target.canBeHitByProjectile();
    }
}
