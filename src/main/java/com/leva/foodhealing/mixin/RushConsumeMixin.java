package com.leva.foodhealing.mixin;

import com.leva.foodhealing.RushCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
abstract class RushConsumeMixin {
    @Redirect(method="completeUsingItem", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),require=1)
    private ItemStack foodhealing$finishMeal(ItemStack stack, Level level, LivingEntity entity) {
        UseAnim animation = stack.getUseAnimation();
        var result = stack.finishUsingItem(level, entity);
        if (entity instanceof ServerPlayer player && (animation == UseAnim.EAT || animation == UseAnim.DRINK))
            RushCombat.consumed(player);
        return result;
    }
}
