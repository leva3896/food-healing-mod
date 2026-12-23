package com.leva.foodhealing.mixin.cadence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets={
        "com.tacz.guns.client.gameplay.LocalPlayerShoot",
        "com.tacz.guns.client.animation.statemachine.GunAnimationStateContext",
        "com.tacz.guns.api.client.animation.AnimationController"
},priority=1300,remap=false)
public abstract class GunView {}
