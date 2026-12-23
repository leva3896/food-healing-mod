package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import org.spongepowered.asm.mixin.*;
@Pseudo
@Mixin(targets="com.vomiter.extradelight.common.complex.workstations.oven.recipes.OvenRecipe",remap=false)
public abstract class OvenRecipeMixin implements StationPortions.OvenRecipe {}
