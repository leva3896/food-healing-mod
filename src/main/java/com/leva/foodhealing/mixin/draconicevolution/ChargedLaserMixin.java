package com.leva.foodhealing.mixin.draconicevolution;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets="com.brandon3055.draconicevolution.entity.guardian.control.LaserBeamPhase",remap=false)
public abstract class ChargedLaserMixin {}
