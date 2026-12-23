package com.leva.foodhealing.mixin.cadence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets={
        "mods.flammpfeil.slashblade.compat.playerAnim.PlayerAnimationOverrider"
},priority=1300,remap=false)
public abstract class BladeRender {}
