package com.leva.foodhealing.production;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public interface PotAccess {
    Container getInventory();
    void foodhealing$delay(int remaining);
    int getGrowthTime();
    void foodhealing$growth(int value);

    interface Inventory { int getRequiredGrowthTime(); }
    interface Entry {
        float getChance();
        ItemStack getItem();
    }
}
