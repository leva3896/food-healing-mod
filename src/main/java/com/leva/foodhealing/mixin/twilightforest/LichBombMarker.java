package com.leva.foodhealing.mixin.twilightforest;

import com.leva.foodhealing.guard.LichBlastSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets="twilightforest.entity.projectile.LichBomb", remap=false)
public abstract class LichBombMarker implements LichBlastSource {}
