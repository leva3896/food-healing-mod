package com.leva.foodhealing.mixin.trialmonolith;

import org.spongepowered.asm.mixin.Mixin;

/** Plugin adapts exactly Trial CallbackMixin.onRemoveMixin's reason-bearing guard. */
@Mixin(targets = "net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback", remap = false, priority = 900)
public abstract class InvaderSectionChunkGuardMixin { }
