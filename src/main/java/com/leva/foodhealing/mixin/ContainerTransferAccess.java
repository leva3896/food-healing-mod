package com.leva.foodhealing.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerMenu.class)
public interface ContainerTransferAccess {
    @Invoker("moveItemStackTo")
    boolean foodhealing$moveIntoSlots(ItemStack stack, int start, int end, boolean reverse);
}
