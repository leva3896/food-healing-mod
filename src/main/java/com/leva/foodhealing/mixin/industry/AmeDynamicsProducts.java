package com.leva.foodhealing.mixin.industry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The config plugin checks each output invocation before adding a quantity receipt. */
@Pseudo
@Mixin(targets={
        "ame_dynamics.recipe.output.IngrediencChanceOutputHandler"
},remap=false)
public abstract class AmeDynamicsProducts {}
