package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "com.jerry.generator_extras.common.content.reactor.NaquadahReactorMultiblockData",
        "com.jerry.mekanism_extras.common.tile.machine.TileEntityAdvancedElectricPump"
},remap=false)
public abstract class MekanismExtrasProducts {}
