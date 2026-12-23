package com.leva.foodhealing.extension;

import net.minecraft.world.item.ItemStack;

public interface FoodProductionResultSlotExtension {
    long foodhealing$batch();
    void foodhealing$setBatch(long count);
    void foodhealing$setCraftingOverflow(ItemStack overflow);
}
