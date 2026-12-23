package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedCrystallizer",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedElectrolyticSeparator",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedFissionReactor",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedFusionReactor",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedNaquadahReactor",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedNeutronActivator",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedRotaryCondensentrator",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedSmelter",
        "astral_mekanism.block.blockentity.appliedmachine.BEAppliedTEP",
        "astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedGasToGasMachine",
        "astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedItemStackToItemStackMachine",
        "astral_mekanism.block.blockentity.basemachine.BEAMEAirCompressor",
        "astral_mekanism.block.blockentity.basemachine.BEAbstractMekanicalComposter",
        "astral_mekanism.block.blockentity.basemachine.BETickWorkFormulaicAssemblicator",
        "astral_mekanism.block.blockentity.compact.BECompactFissionReactor",
        "astral_mekanism.block.blockentity.compact.BECompactFusionReactor",
        "astral_mekanism.block.blockentity.compact.BECompactMixingReactor",
        "astral_mekanism.block.blockentity.compact.BECompactNaquadahReactor",
        "astral_mekanism.block.blockentity.elements.aekey.AEItemKeySlot$2",
        "astral_mekanism.block.blockentity.elements.aekey.MekanismKeySlot$10",
        "astral_mekanism.block.blockentity.elements.aekey.MekanismKeySlot$6",
        "astral_mekanism.block.blockentity.elements.aekey.MekanismKeySlot$7",
        "astral_mekanism.block.blockentity.elements.aekey.MekanismKeySlot$8",
        "astral_mekanism.block.blockentity.elements.aekey.MekanismKeySlot$9",
        "astral_mekanism.block.blockentity.generator.BEAppliedGasBurningGenerator",
        "astral_mekanism.block.blockentity.generator.BEGasBurningGenerator",
        "astral_mekanism.block.blockentity.generator.BEHeatGenerator",
        "astral_mekanism.block.blockentity.normalmachine.BEEssentialFormulaicAssemblicator",
        "astral_mekanism.block.blockentity.normalmachine.BEMekanicalMatterCondenser",
        "astral_mekanism.generalrecipe.cachedrecipe.CropSoilCachedRecipe$HarvestEntriesOutputHandler",
        "astral_mekanism.generalrecipe.cachedrecipe.TransformCachedRecipe$TransformItemOutputHandler",
        "astral_mekanism.recipes.output.AMOutputHelper",
        "astral_mekanism.recipes.output.IncomparableItemOutputHandler",
        "astral_mekanism.recipes.output.IncomparableReactionOutputHandler"
},remap=false)
public abstract class AstralMekanismProducts {}
