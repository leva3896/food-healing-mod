package com.leva.foodhealing.mixin.fantasyending;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The provider's accepted Pre-event branch is instrumented by UomPulseSite. */
@Pseudo
@Mixin(targets="com.mega.uom.util.entity.EntityActuallyHurt", remap=false)
public abstract class UomPulseNumericMixin {}
