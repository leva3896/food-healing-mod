package com.leva.foodhealing.mixin.tacz;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Both query operands are patched atomically after their native predicate passes preflight. */
@Pseudo
@Mixin(targets = "com.tacz.guns.util.EntityUtil", remap = false, priority = 900)
public abstract class TaczInvaderCandidateMixin { }
