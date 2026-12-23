package com.leva.foodhealing.mixin.cadence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets={
        "mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState"
},priority=1300,remap=false)
public interface BladeSequence {}
