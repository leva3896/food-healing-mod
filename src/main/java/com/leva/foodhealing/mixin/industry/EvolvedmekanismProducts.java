package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "fr.iglee42.evolvedmekanism.multiblock.apt.APTMultiblockData"
},remap=false)
public abstract class EvolvedmekanismProducts {}
