package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Inspect only the three merged AME supply callbacks, after the add-on has contributed them. */
@Pseudo
@Mixin(targets="mekanism.common.tile.base.TileEntityMekanism", priority=450, remap=false)
public abstract class AstralSupplyProducts {}
