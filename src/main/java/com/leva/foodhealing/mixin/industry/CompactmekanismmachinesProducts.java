package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "com.CompactMekanismMachines.common.tile.TileEntityCompactFissionReactor",
        "com.CompactMekanismMachines.common.tile.TileEntityCompactIndustrialTurbine",
        "com.CompactMekanismMachines.common.tile.TileEntityCompressedWindGenerator"
},remap=false)
public abstract class CompactmekanismmachinesProducts {}
