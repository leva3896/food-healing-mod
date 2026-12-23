package com.leva.foodhealing.mixin.cadence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets={
        "com.tacz.guns.resource.pojo.data.gun.GunData",
        "com.tacz.guns.entity.shooter.LivingEntityShoot",
        "com.tacz.guns.entity.shooter.LivingEntityMelee",
        "com.tacz.guns.item.ModernKineticGunScriptAPI"
},priority=1300,remap=false)
public abstract class GunCycle {}
