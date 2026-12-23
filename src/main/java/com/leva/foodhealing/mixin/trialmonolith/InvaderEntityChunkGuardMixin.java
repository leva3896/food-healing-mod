package com.leva.foodhealing.mixin.trialmonolith;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Plugin adapts exactly Trial EntityMixin.setRemovedMixin's reason-bearing guard. */
@Mixin(value = Entity.class, remap = false, priority = 900)
public abstract class InvaderEntityChunkGuardMixin { }
