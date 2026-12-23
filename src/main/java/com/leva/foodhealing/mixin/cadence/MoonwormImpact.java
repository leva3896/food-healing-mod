package com.leva.foodhealing.mixin.cadence;

import com.leva.foodhealing.combat.ProjectileAttribution;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets="twilightforest.entity.projectile.MoonwormShot",remap=false)
abstract class MoonwormImpact {
    // Twilight 4.3.2508 releases use SRG. The original 0/1 roll and the
    // separate branch placing a worm on a helmet are left exactly as emitted.
    @Redirect(method="m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V",
            at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            require=0,allow=1)
    private boolean foodhealing$projectile(Entity target,DamageSource source,float rolled) {
        return ProjectileAttribution.hurt((Projectile)(Object)this,target,source,rolled);
    }
}
