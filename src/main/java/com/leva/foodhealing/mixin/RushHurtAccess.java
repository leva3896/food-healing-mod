package com.leva.foodhealing.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface RushHurtAccess {
    @Accessor("lastHurt") float foodhealing$getLastHurt();
    @Accessor("lastHurt") void foodhealing$setLastHurt(float value);
}
