package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "com.nanaios.CompactMekanismMachinesPlus.common.tile.TileEntityCompactFusionReactor",
        "com.nanaios.CompactMekanismMachinesPlus.common.tile.TileEntityCompactSPS",
        "com.nanaios.CompactMekanismMachinesPlus.common.tile.TileEntityCompactThermoelectricBoiler"
},remap=false)
public abstract class CompactmekanismmachinesplusProducts {}
