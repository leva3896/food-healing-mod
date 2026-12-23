package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.va11halla.casualness_delight.enity.DeepFryingPanEnity",remap=false)
public abstract class FryerFoodMixin {

    @ModifyVariable(method="cookAndOutputItems",at=@At("STORE"),index=4)
    private ItemStack foodhealing$completed(ItemStack food) {

        return StationPortions.food((BlockEntity)(Object)this,food,food.getMaxStackSize());
    }
}
