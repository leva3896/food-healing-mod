package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "mekanism.api.recipes.outputs.OutputHelper",
        "mekanism.common.content.boiler.BoilerMultiblockData",
        "mekanism.common.content.sps.SPSMultiblockData",
        "mekanism.common.tile.laser.TileEntityLaserTractorBeam",
        "mekanism.common.tile.machine.TileEntityDigitalMiner",
        "mekanism.common.tile.machine.TileEntityElectricPump",
        "mekanism.common.tile.machine.TileEntityFormulaicAssemblicator",
        "mekanism.common.tile.machine.TileEntityFuelwoodHeater",
        "mekanism.common.tile.machine.TileEntityOredictionificator",
        "mekanism.common.tile.machine.TileEntityResistiveHeater"
},remap=false)
public abstract class MekanismProducts {}
