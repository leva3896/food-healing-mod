package com.leva.foodhealing.mixin.fantasyending;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** No injection or state change: plugin attests the actual incoming TimeStop body. */
@Pseudo
@Mixin(targets="com.mega.uom.common.entity.goals.TimeStopSkillGoal",remap=false,priority=600)
public abstract class UomLowHpGoalShapeMixin { }
