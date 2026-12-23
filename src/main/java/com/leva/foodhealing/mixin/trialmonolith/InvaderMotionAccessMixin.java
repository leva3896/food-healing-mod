package com.leva.foodhealing.mixin.trialmonolith;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Plugin preflights and adapts each exact Trial zero-write call independently. */
@Pseudo
@Mixin(targets = {"io.github.kosianodangoo.trialmonolith.common.entity.SmallBeamEntity",
        "io.github.kosianodangoo.trialmonolith.common.entity.DamageCubeEntity"}, remap = false, priority = 900)
public abstract class InvaderMotionAccessMixin { }
