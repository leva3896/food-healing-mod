package com.leva.foodhealing.mixin.turrets;
import com.leva.foodhealing.compat.turrets.TurretAuthority;
import com.leva.foodhealing.weakpoint.GunContact;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo
@Mixin(targets="com.tacz.guns.entity.EntityKineticBullet",remap=false)
public abstract class TurretBulletHitMixin {
    @ModifyVariable(method="tacAttackEntity", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private float foodhealing$logicalDamage(float damage) {
        GunContact.unsplit((Projectile)(Object)this, damage);
        return damage;
    }
    @Redirect(method="tacAttackEntity",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),require=2,allow=2)
    private boolean foodhealing$turretHit(Entity target,DamageSource source,float amount){
        Projectile bullet=(Projectile)(Object)this;
        return TurretAuthority.hurt(bullet,target,source,
                ()->GunContact.component(bullet,target,source,()->target.hurt(source,amount)));
    }
}
