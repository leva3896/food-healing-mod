package com.leva.foodhealing.mixin.cadence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets={
        "com.tacz.guns.compat.playeranimator.animation.AnimationManager"
},priority=1300,remap=false)
public abstract class GunThird {}
