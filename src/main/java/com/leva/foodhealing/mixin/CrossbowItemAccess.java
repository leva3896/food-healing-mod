package com.leva.foodhealing.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.List;

@Mixin(CrossbowItem.class)
public interface CrossbowItemAccess {
    @Invoker("tryLoadProjectiles") static boolean foodhealing$tryLoadProjectiles(LivingEntity shooter, ItemStack weapon) { throw new AssertionError(); }
    @Invoker("getChargedProjectiles") static List<ItemStack> foodhealing$getChargedProjectiles(ItemStack weapon) { throw new AssertionError(); }
    @Invoker("getShootingPower") static float foodhealing$getShootingPower(ItemStack weapon) { throw new AssertionError(); }
}
