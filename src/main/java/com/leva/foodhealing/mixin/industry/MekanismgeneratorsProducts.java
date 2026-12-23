package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "mekanism.generators.common.content.fission.FissionReactorMultiblockData",
        "mekanism.generators.common.content.fusion.FusionReactorMultiblockData",
        "mekanism.generators.common.content.turbine.TurbineMultiblockData",
        "mekanism.generators.common.tile.TileEntityBioGenerator",
        "mekanism.generators.common.tile.TileEntityGasGenerator",
        "mekanism.generators.common.tile.TileEntityHeatGenerator",
        "mekanism.generators.common.tile.TileEntitySolarGenerator",
        "mekanism.generators.common.tile.TileEntityWindGenerator"
},remap=false)
public abstract class MekanismgeneratorsProducts {}
