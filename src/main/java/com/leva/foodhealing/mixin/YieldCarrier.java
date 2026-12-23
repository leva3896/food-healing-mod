package com.leva.foodhealing.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Inspect Forge's existing compound without allocating a persistent tag on every unrelated machine. */
@Mixin(BlockEntity.class)
public interface YieldCarrier {
    @Accessor(value = "customPersistentData", remap = false)
    CompoundTag foodhealing$existingPersistentData();
}
