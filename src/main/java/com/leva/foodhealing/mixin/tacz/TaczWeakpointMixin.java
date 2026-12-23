package com.leva.foodhealing.mixin.tacz;

import com.leva.foodhealing.weakpoint.GunContact;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.util.TacHitResult;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(value=EntityKineticBullet.class,remap=false)
public abstract class TaczWeakpointMixin {
    // The native method reads this operand after Pre, before it splits the actual damage.
    @Redirect(method="onHitEntity",at=@At(value="INVOKE",target="Lcom/tacz/guns/api/event/common/EntityHurtByGunEvent$Pre;getHeadshotMultiplier()F"),require=1,allow=1)
    private float foodhealing$neutralHeadMultiplier(EntityHurtByGunEvent.Pre event) {
        return 1.0f;
    }

    @Shadow protected abstract void onHitEntity(TacHitResult hit,Vec3 start,Vec3 end);
    @Redirect(method="onBulletTick",at=@At(value="INVOKE",target="Lcom/tacz/guns/entity/EntityKineticBullet;onHitEntity(Lcom/tacz/guns/util/TacHitResult;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V"))
    private void foodhealing$contact(EntityKineticBullet bullet,TacHitResult hit,Vec3 start,Vec3 end) {
        GunContact.collide(bullet,hit.getEntity(),hit.getLocation(),hit.isHeadshot(),()->onHitEntity(hit,start,end));
    }
    @Redirect(method="onHitEntity",at=@At(value="INVOKE",target="Lcom/tacz/guns/api/event/common/EntityHurtByGunEvent$Pre;isHeadShot()Z"))
    private boolean foodhealing$nativeFlag(EntityHurtByGunEvent.Pre event) {
        boolean head=event.isHeadShot();
        GunContact.flag((Projectile)(Object)this,event.getHurtEntity(),head);
        return head;
    }
}
