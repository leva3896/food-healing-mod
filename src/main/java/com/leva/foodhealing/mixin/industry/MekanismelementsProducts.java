package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "com.fxd927.mekanismelements.common.tile.machine.TileEntityAirCompressor",
        "com.fxd927.mekanismelements.common.tile.machine.TileEntitySeawaterPump"
},remap=false)
public abstract class MekanismelementsProducts {}
