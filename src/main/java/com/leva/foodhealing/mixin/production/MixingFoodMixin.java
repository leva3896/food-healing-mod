package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.vomiter.extradelight.common.complex.workstations.mixingbowl.MixingBowlBlockEntity",remap=false)
public abstract class MixingFoodMixin {
    @Shadow private ItemStack containerItem;
    @ModifyVariable(method="mix",at=@At("STORE"),index=3)
    private ItemStack foodhealing$completed(ItemStack food) {
        if (!containerItem.isEmpty()) return food;
        return StationPortions.food((BlockEntity)(Object)this,food,food.getMaxStackSize());
    }
}
