package com.leva.foodhealing.compat;

import java.util.*;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/**
 * Narrow call-site allowlist. Both descriptors, operation, ordinal count and mod
 * version must match. No interception of inventory APIs, pipes, recipes or JEI.
 * Columns: caller method descriptor opcode owner name descriptor observer expectedCount.
 */
final class IndustrialSites {
    private IndustrialSites() {}
    private static final String SINK = "com/leva/foodhealing/production/industry/MekYield";
    private static final String RULES = """
        ame_dynamics/recipe/output/IngrediencChanceOutputHandler handleOutput (Lorg/cyclops/integrateddynamics/core/recipe/type/RecipeSqueezer$IngredientChance;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        ame_the_valine/recipe/EnergyOutputHandler handleOutput (Lmekanism/api/math/FloatingLong;I)V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedCrystallizer onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedElectrolyticSeparator onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 4
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedFissionReactor fission ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedFissionReactor heatCoolant ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedFusionReactor generateSteam (J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedNaquadahReactor generateSteam (J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedNeutronActivator onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedRotaryCondensentrator onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedSmelter onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/BEAppliedTEP onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/prefab/BEAppliedGasToGasMachine onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/appliedmachine/prefab/BEAppliedItemStackToItemStackMachine onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/basemachine/BEAMEAirCompressor onUpdateServer ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/block/blockentity/basemachine/BEAbstractMekanicalComposter compost ()V 182 mekanism/common/inventory/slot/OutputInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/block/blockentity/basemachine/BETickWorkFormulaicAssemblicator runCraft ()Z 182 mekanism/common/inventory/slot/OutputInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/block/blockentity/compact/BECompactFissionReactor fission ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/block/blockentity/compact/BECompactFissionReactor heatFluid ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/block/blockentity/compact/BECompactFissionReactor lambda$heatGas$4 (Lmekanism/api/chemical/gas/attribute/GasAttributes$CooledCoolant;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/block/blockentity/compact/BECompactFusionReactor generateSteam (I)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/block/blockentity/compact/BECompactMixingReactor transferHeat ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        astral_mekanism/block/blockentity/compact/BECompactNaquadahReactor generateSteam (I)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 2
        astral_mekanism/block/blockentity/elements/aekey/AEItemKeySlot$2 handleOutput (Lnet/minecraft/world/item/ItemStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/elements/aekey/MekanismKeySlot$10 handleOutput (Lmekanism/api/chemical/merged/BoxedChemicalStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/elements/aekey/MekanismKeySlot$6 handleOutput (Lmekanism/api/chemical/gas/GasStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/elements/aekey/MekanismKeySlot$7 handleOutput (Lmekanism/api/chemical/infuse/InfusionStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/elements/aekey/MekanismKeySlot$8 handleOutput (Lmekanism/api/chemical/pigment/PigmentStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/elements/aekey/MekanismKeySlot$9 handleOutput (Lmekanism/api/chemical/slurry/SlurryStack;J)V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 1
        astral_mekanism/block/blockentity/generator/BEAppliedGasBurningGenerator onUpdateServer ()V 185 appeng/api/storage/MEStorage insert (Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J network 2
        astral_mekanism/block/blockentity/generator/BEGasBurningGenerator burning ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        astral_mekanism/block/blockentity/generator/BEHeatGenerator simulate ()Lmekanism/api/heat/HeatAPI$HeatTransfer; 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        astral_mekanism/block/blockentity/normalmachine/BEEssentialFormulaicAssemblicator runCraft ()Z 182 mekanism/common/inventory/slot/OutputInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/block/blockentity/normalmachine/BEMekanicalMatterCondenser handleOutput (DLappeng/core/definitions/ItemDefinition;)V 182 mekanism/common/inventory/slot/OutputInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/generalrecipe/cachedrecipe/CropSoilCachedRecipe$HarvestEntriesOutputHandler handleOutput (Ljava/util/List;I)V 184 astral_mekanism/block/blockentity/core/BlockEntityUtils insertItem ([Lmekanism/api/inventory/IInventorySlot;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/generalrecipe/cachedrecipe/TransformCachedRecipe$TransformItemOutputHandler handleOutput (Lnet/minecraft/world/item/ItemStack;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/recipes/output/AMOutputHelper handleOutput (Lmekanism/api/chemical/IChemicalTank;Lmekanism/api/chemical/ChemicalStack;I)V 185 mekanism/api/chemical/IChemicalTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/recipes/output/AMOutputHelper handleOutput (Lmekanism/api/fluid/IExtendedFluidTank;Lnet/minecraftforge/fluids/FluidStack;I)V 185 mekanism/api/fluid/IExtendedFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; delta 1
        astral_mekanism/recipes/output/AMOutputHelper handleOutput (Lmekanism/api/inventory/IInventorySlot;Lnet/minecraft/world/item/ItemStack;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/recipes/output/IncomparableItemOutputHandler handleOutput (Lnet/minecraft/world/item/ItemStack;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        astral_mekanism/recipes/output/IncomparableReactionOutputHandler handleOutput (Lmekanism/api/recipes/PressurizedReactionRecipe$PressurizedReactionRecipeOutput;I)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        astral_mekanism/recipes/output/IncomparableReactionOutputHandler handleOutput (Lmekanism/api/recipes/PressurizedReactionRecipe$PressurizedReactionRecipeOutput;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor lambda$onUpdateServer$4 (DLmekanism/api/chemical/gas/attribute/GasAttributes$CooledCoolant;)V 182 com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor$HeatedCoolantTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor onUpdateServer ()V 182 com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor$HeatedCoolantTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor onUpdateServer ()V 182 com/CompactMekanismMachines/common/tile/TileEntityCompactFissionReactor$WasteTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/CompactMekanismMachines/common/tile/TileEntityCompactIndustrialTurbine onUpdateServer ()V 182 com/CompactMekanismMachines/common/tile/TileEntityCompactIndustrialTurbine$FluidTank setStack (Lnet/minecraftforge/fluids/FluidStack;)V condense 1
        com/CompactMekanismMachines/common/tile/TileEntityCompactIndustrialTurbine onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        com/CompactMekanismMachines/common/tile/TileEntityCompressedWindGenerator onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        com/fxd927/mekanismelements/common/tile/machine/TileEntityAirCompressor onUpdateServer ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/fxd927/mekanismelements/common/tile/machine/TileEntitySeawaterPump onUpdateServer ()V 182 mekanism/common/capabilities/fluid/BasicFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; delta 1
        com/jerry/generator_extras/common/content/reactor/NaquadahReactorMultiblockData transferHeat ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 2
        com/jerry/generator_extras/common/content/reactor/NaquadahReactorMultiblockData transferHeat ()V 185 mekanism/api/energy/IEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        com/jerry/mekanism_extras/common/tile/machine/TileEntityAdvancedElectricPump suck (Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraft/core/BlockPos;Z)V 182 mekanism/common/capabilities/fluid/BasicFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactFusionReactor transferHeat ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactFusionReactor transferHeat ()V 185 mekanism/api/energy/IEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactSPS process (J)J 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactThermoelectricBoiler lambda$onUpdateServer$4 (Lmekanism/api/chemical/gas/attribute/GasAttributes$HeatedCoolant;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactThermoelectricBoiler onUpdateServer ()V 185 mekanism/api/chemical/gas/IGasTank growStack (JLmekanism/api/Action;)J delta 1
        com/nanaios/CompactMekanismMachinesPlus/common/tile/TileEntityCompactThermoelectricBoiler onUpdateServer ()V 185 mekanism/api/chemical/gas/IGasTank setStack (Lmekanism/api/chemical/ChemicalStack;)V delta 1
        fr/iglee42/evolvedmekanism/multiblock/apt/APTMultiblockData tick (Lnet/minecraft/world/level/Level;)Z 182 mekanism/common/inventory/slot/OutputInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        mekanism/api/recipes/outputs/OutputHelper handleOutput (Lmekanism/api/chemical/IChemicalTank;Lmekanism/api/chemical/ChemicalStack;I)V 185 mekanism/api/chemical/IChemicalTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/api/recipes/outputs/OutputHelper handleOutput (Lmekanism/api/fluid/IExtendedFluidTank;Lnet/minecraftforge/fluids/FluidStack;I)V 185 mekanism/api/fluid/IExtendedFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; delta 1
        mekanism/api/recipes/outputs/OutputHelper handleOutput (Lmekanism/api/inventory/IInventorySlot;Lnet/minecraft/world/item/ItemStack;I)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; delta 1
        mekanism/common/content/boiler/BoilerMultiblockData lambda$tick$11 (Lmekanism/api/chemical/gas/attribute/GasAttributes$HeatedCoolant;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/common/content/boiler/BoilerMultiblockData tick (Lnet/minecraft/world/level/Level;)Z 185 mekanism/api/chemical/gas/IGasTank growStack (JLmekanism/api/Action;)J delta 1
        mekanism/common/content/boiler/BoilerMultiblockData tick (Lnet/minecraft/world/level/Level;)Z 185 mekanism/api/chemical/gas/IGasTank setStack (Lmekanism/api/chemical/ChemicalStack;)V delta 1
        mekanism/common/content/sps/SPSMultiblockData process (J)J 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/common/tile/base/TileEntityMekanism lambda$astral_mekanism$onUpdateServerInject$0 (Lmekanism/api/fluid/IExtendedFluidTank;)V 185 mekanism/api/fluid/IExtendedFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; supply 1
        mekanism/common/tile/base/TileEntityMekanism lambda$astral_mekanism$onUpdateServerInject$1 (Lmekanism/api/chemical/gas/IGasTank;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; supply 1
        mekanism/common/tile/base/TileEntityMekanism lambda$astral_mekanism$onUpdateServerInject$2 (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/inventory/IInventorySlot;)V 185 mekanism/api/inventory/IInventorySlot insertItem (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; supply 1
        mekanism/common/tile/laser/TileEntityLaserTractorBeam handleBreakBlock (Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V 184 mekanism/common/util/InventoryUtils insertItem (Ljava/util/List;Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; harvest 1
        mekanism/common/tile/machine/TileEntityDigitalMiner add (Ljava/util/List;)V 184 mekanism/common/util/InventoryUtils insertItem (Ljava/util/List;Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraft/world/item/ItemStack; harvest 1
        mekanism/common/tile/machine/TileEntityElectricPump suck (Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraft/core/BlockPos;Z)V 182 mekanism/common/capabilities/fluid/BasicFluidTank insert (Lnet/minecraftforge/fluids/FluidStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lnet/minecraftforge/fluids/FluidStack; delta 1
        mekanism/common/tile/machine/TileEntityFormulaicAssemblicator doSingleCraft ()Z 182 mekanism/common/tile/machine/TileEntityFormulaicAssemblicator tryMoveToOutput (Lnet/minecraft/world/item/ItemStack;Lmekanism/api/Action;)Z craft 3
        mekanism/common/tile/machine/TileEntityFuelwoodHeater onUpdateServer ()V 182 mekanism/common/capabilities/heat/BasicHeatCapacitor handleHeat (D)V heat 1
        mekanism/common/tile/machine/TileEntityOredictionificator onUpdateServer ()V 182 mekanism/common/inventory/slot/OutputInventorySlot growStack (ILmekanism/api/Action;)I convert 1
        mekanism/common/tile/machine/TileEntityOredictionificator onUpdateServer ()V 182 mekanism/common/inventory/slot/OutputInventorySlot setStack (Lnet/minecraft/world/item/ItemStack;)V convert 1
        mekanism/common/tile/machine/TileEntityResistiveHeater onUpdateServer ()V 182 mekanism/common/capabilities/heat/BasicHeatCapacitor handleHeat (D)V heat 1
        mekanism/generators/common/content/fission/FissionReactorMultiblockData burnFuel (Lnet/minecraft/world/level/Level;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/generators/common/content/fission/FissionReactorMultiblockData handleCoolant ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/generators/common/content/fission/FissionReactorMultiblockData lambda$handleCoolant$24 (DLmekanism/api/chemical/gas/attribute/GasAttributes$CooledCoolant;)V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/generators/common/content/fusion/FusionReactorMultiblockData transferHeat ()V 185 mekanism/api/chemical/gas/IGasTank insert (Lmekanism/api/chemical/ChemicalStack;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/chemical/ChemicalStack; delta 1
        mekanism/generators/common/content/fusion/FusionReactorMultiblockData transferHeat ()V 185 mekanism/api/energy/IEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        mekanism/generators/common/content/turbine/TurbineMultiblockData tick (Lnet/minecraft/world/level/Level;)Z 185 mekanism/api/energy/IEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        mekanism/generators/common/content/turbine/TurbineMultiblockData tick (Lnet/minecraft/world/level/Level;)Z 185 mekanism/api/fluid/IExtendedFluidTank setStack (Lnet/minecraftforge/fluids/FluidStack;)V condense 1
        mekanism/generators/common/tile/TileEntityBioGenerator onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 2
        mekanism/generators/common/tile/TileEntityGasGenerator onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 2
        mekanism/generators/common/tile/TileEntityHeatGenerator simulate ()Lmekanism/api/heat/HeatAPI$HeatTransfer; 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        mekanism/generators/common/tile/TileEntitySolarGenerator onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        mekanism/generators/common/tile/TileEntityWindGenerator onUpdateServer ()V 182 mekanism/common/capabilities/energy/BasicEnergyContainer insert (Lmekanism/api/math/FloatingLong;Lmekanism/api/Action;Lmekanism/api/AutomationType;)Lmekanism/api/math/FloatingLong; delta 1
        """;

    private static boolean present(String id,String allowed) {
        return FMLLoader.getLoadingModList().getMods().stream().anyMatch(mod -> mod.getModId().equals(id)
                && Arrays.asList(allowed.split(",")).contains(mod.getVersion().toString()));
    }

    static boolean allowed(String mixin) {
        String key = mixin.substring(mixin.lastIndexOf('.')+1);
        if (!key.equals("SeparatorOutputMixin") && !key.equals("WaterSourceMixin")
                && !present("mekanism","10.4.16,10.4.15")) return false;
        return switch(key) {
            case "AmeDynamicsProducts" -> present("ame_dynamics","1.0.2");
            case "AmeTheValineProducts" -> present("ame_the_valine","1.0.0");
            case "AstralMekanismProducts" -> present("astral_mekanism","1.7.17");
            case "CompactmekanismmachinesProducts" -> present("compactmekanismmachines","0.1.9");
            case "CompactmekanismmachinesplusProducts" -> present("compactmekanismmachinesplus","0.4.1");
            case "EvolvedmekanismProducts" -> present("evolvedmekanism","1.2.1-fix4");
            case "MekanismProducts" -> present("mekanism","10.4.16,10.4.15");
            case "MekanismExtrasProducts" -> present("mekanism_extras","1.20.1-1.4.6");
            case "MekanismelementsProducts" -> present("mekanismelements","2.3");
            case "MekanismgeneratorsProducts" -> present("mekanismgenerators","10.4.16,10.4.15");
            case "AstralSupplyProducts" -> present("astral_mekanism","1.7.17");
            case "TurbineVentMixin" -> present("mekanismgenerators","10.4.16,10.4.15");
            case "SeparatorOutputMixin" -> present("heavy_water_separator","1.0.0");
            case "WaterSourceMixin" -> present("mwgr","1201-1.1.7");
            case "TileProductionMixin" -> present("mekanism","10.4.16,10.4.15");
            default -> false;
        };
    }

    static void weave(ClassNode node) {
        for (String line : RULES.split("\n")) {
            if (!line.startsWith(node.name+" ")) continue;
            String[] r = line.split(" ");
            boolean supplier = r[7].equals("supply");
            var bodies = node.methods.stream().filter(m -> m.desc.equals(r[2]) && (supplier
                    ? (m.access & ACC_STATIC) != 0 && m.name.contains("$"+r[1]+"$")
                    : m.name.equals(r[1]))).toList();
            MethodNode body = bodies.size()==1 ? bodies.get(0) : null;
            var calls = new ArrayList<MethodInsnNode>();
            if (body!=null) for (var insn : body.instructions) {
                if (insn instanceof MethodInsnNode call && call.getOpcode()==Integer.parseInt(r[3])
                        && call.owner.equals(r[4]) && call.name.equals(r[5]) && call.desc.equals(r[6])) calls.add(call);
            }
            // The S3 reactor output can already be wrapped by a local optional integration.
            // Keep the redirect itself intact and sample the tank passed to that call.
            if (body!=null && calls.isEmpty() && node.name.endsWith("/FissionReactorMultiblockData")
                    && r[1].equals("burnFuel") && r[5].equals("insert")) {
                String wrapped = "(L"+r[4]+";"+r[6].substring(1);
                for (var insn:body.instructions) if (insn instanceof MethodInsnNode call
                        && call.getOpcode()==INVOKESPECIAL && call.owner.equals(node.name)
                        && call.name.startsWith("redirect$") && call.name.endsWith("$apoex_modifyReactorOutput")
                        && call.desc.equals(wrapped)) calls.add(call);
                if (calls.size()==1) { observe(body,calls.get(0),"tankArgument"); continue; }
            }
            if (supplier && calls.size()==1 && !isGenerator(calls.get(0))) calls.clear();
            if (calls.size()!=Integer.parseInt(r[8])) {
                com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] Unmatched product site {}.{} -> {}.{}",
                        node.name, r[1], r[4], r[5]);
                continue;
            }
            if (r[7].equals("convert")) {
                if (!conversionGuard(node,body)) {
                    com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] Unknown conversion path {}",node.name);
                    continue;
                }
                for (var call:calls) observe(body,call,"convert");
                continue;
            }
            if (r[7].equals("harvest") && !rememberOreDrops(node, body)) {
                com.mojang.logging.LogUtils.getLogger().warn("[FoodHealing] Unknown mining source {}",node.name);
                continue;
            }
            if (r[7].equals("craft")) {
                // First is simulation, second actual product, third crafting remainder.
                if (invokesWithAction(calls.get(0),"SIMULATE") && invokesWithAction(calls.get(1),"EXECUTE"))
                    observe(body,calls.get(1),r[7]);
            } else for (var call:calls) observe(body,call,r[7]);
        }
    }

    private static boolean conversionGuard(ClassNode node,MethodNode method) {
        String stack="Lnet/minecraft/world/item/ItemStack;";
        MethodInsnNode target=null;
        for(var insn:method.instructions) if(insn instanceof MethodInsnNode call) {
            if (call.owner.equals(SINK) && call.name.equals("conversion")) return true;
            if (call.owner.equals(node.name) && call.name.equals("getResult")
                    && call.desc.equals("("+stack+")"+stack) && call.getOpcode()==INVOKEVIRTUAL) {
                if(target!=null)return false;
                target=call;
            }
        }
        if(target==null)return false;
        int source=method.maxLocals++;
        var store=new InsnList();
        store.add(new InsnNode(DUP));
        store.add(new VarInsnNode(ASTORE,source));
        method.instructions.insertBefore(target,store);
        var compare=new InsnList();
        compare.add(new InsnNode(DUP));
        compare.add(new VarInsnNode(ALOAD,source));
        compare.add(new MethodInsnNode(INVOKESTATIC,SINK,"conversion","("+stack+stack+")V",false));
        method.instructions.insert(target,compare);
        method.maxStack += 2;
        return true;
    }

    // Preserve only the native loot roll. The tractor's later fallback collector
    // can also contain actual inventory contents, which are transfers.
    private static boolean rememberOreDrops(ClassNode node,MethodNode add) {
        boolean beam = add.name.equals("handleBreakBlock");
        var methods = node.methods.stream().filter(m -> beam ? m == add : m.name.equals("getDrops")
                && m.desc.equals("(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)Ljava/util/List;")).toList();
        if (methods.size()!=1 || (methods.get(0).access & ACC_STATIC)!=0) return false;
        var find = methods.get(0);
        var sites = new ArrayList<AbstractInsnNode>();
        for (var insn : find.instructions)
            if (beam ? insn instanceof MethodInsnNode call && call.getOpcode()==INVOKESTATIC
                    && call.owner.equals("net/minecraft/world/level/block/Block")
                    && (call.name.equals("getDrops") || call.name.equals("m_49874_"))
                    && call.desc.equals("(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;"
                    +"Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;"
                    +"Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;")
                    : insn.getOpcode()==ARETURN) sites.add(insn);
        if (sites.size()!=(beam?1:2)) return false;
        for (var site:sites) {
            var copy=new InsnList();
            copy.add(new InsnNode(DUP));
            copy.add(new VarInsnNode(ALOAD,1));
            copy.add(new MethodInsnNode(INVOKESTATIC,SINK,"oreDrops",
                    "(Ljava/util/List;Lnet/minecraft/world/level/block/state/BlockState;)V",false));
            if (beam) find.instructions.insert(site,copy); else find.instructions.insertBefore(site,copy);
        }
        find.maxStack += 2;
        return true;
    }

    private static boolean isGenerator(MethodInsnNode call) {
        var mode = call.getPrevious();
        while (mode != null && mode.getOpcode() < 0) mode = mode.getPrevious();
        if (!(mode instanceof FieldInsnNode ext) || ext.getOpcode()!=GETSTATIC
                || !ext.owner.equals("mekanism/api/AutomationType") || !ext.name.equals("EXTERNAL")) return false;
        var x=ext.getPrevious();
        while(x!=null && x.getOpcode()<0) x=x.getPrevious();
        return x instanceof FieldInsnNode act && act.getOpcode()==GETSTATIC
                && act.owner.equals("mekanism/api/Action") && act.name.equals("EXECUTE");
    }

    private static boolean invokesWithAction(MethodInsnNode call,String action) {
        var x=call.getPrevious();
        while(x!=null && x.getOpcode()<0) x=x.getPrevious();
        return x instanceof FieldInsnNode field && x.getOpcode()==GETSTATIC
                && field.owner.equals("mekanism/api/Action") && field.name.equals(action);
    }

    /** Spill the original operands and restore them verbatim. The native instruction
     * runs exactly once. Its return stays on the stack for the original consumer. */
    private static void observe(MethodNode method, MethodInsnNode call, String mode) {
        var before = new InsnList();
        var after = new InsnList();
        var args = new ArrayList<Type>();
        if (call.getOpcode()!=INVOKESTATIC) args.add(Type.getObjectType(call.owner));
        Collections.addAll(args, Type.getArgumentTypes(call.desc));
        if (args.isEmpty() || (args.get(0).getSort()!=Type.OBJECT && args.get(0).getSort()!=Type.ARRAY))
            throw new IllegalArgumentException(call.owner+"."+call.name);
        int[] regs = new int[args.size()];
        for (int i=args.size()-1; i>=0; i--) {
            var t = args.get(i);
            regs[i] = method.maxLocals;
            method.maxLocals += t.getSize();
            before.add(new VarInsnNode(t.getOpcode(ISTORE),regs[i]));
        }
        switch(mode) {
            case "harvest" -> {
                before.add(new VarInsnNode(ALOAD,regs[0]));
                before.add(new VarInsnNode(ALOAD,regs[1]));
                before.add(new MethodInsnNode(INVOKESTATIC,SINK,"harvest",
                        "(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;)V",false));
            }
            case "network" -> {
                after.add(new InsnNode(DUP2));
                for (int i:new int[]{0,1,3,4}) after.add(new VarInsnNode(ALOAD,regs[i]));
                after.add(new MethodInsnNode(INVOKESTATIC,SINK,"network",
                        "(JLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V",false));
            }
            case "condense" -> {
                // Keep the exact native call for add-ons which modify its argument or post-process it.
                before.add(new VarInsnNode(ALOAD,regs[0]));
                before.add(new MethodInsnNode(INVOKESTATIC,SINK,"condense","(Ljava/lang/Object;)V",false));
            }
            case "heat" -> {
                after.add(new VarInsnNode(ALOAD,regs[0]));
                after.add(new VarInsnNode(DLOAD,regs[1]));
                after.add(new MethodInsnNode(INVOKESTATIC,SINK,"heat","(Ljava/lang/Object;D)V",false));
            }
            case "craft", "delta", "tankArgument", "supply", "convert" -> {
                int receipt = method.maxLocals++;
                before.add(new VarInsnNode(ALOAD,regs[mode.equals("tankArgument")?1:0]));
                before.add(new MethodInsnNode(INVOKESTATIC,SINK,mode.equals("supply") || mode.equals("convert") ? mode : "before","(Ljava/lang/Object;)Ljava/lang/Object;",false));
                before.add(new VarInsnNode(ASTORE,receipt));
                after.add(new VarInsnNode(ALOAD,receipt));
                after.add(new MethodInsnNode(INVOKESTATIC,SINK,"after","(Ljava/lang/Object;)V",false));
            }
            default -> throw new IllegalArgumentException(mode);
        }
        for (int i=0;i<args.size();i++) before.add(new VarInsnNode(args.get(i).getOpcode(ILOAD),regs[i]));
        method.instructions.insertBefore(call,before);
        method.instructions.insert(call,after);
        method.maxStack += 8;
    }
}
