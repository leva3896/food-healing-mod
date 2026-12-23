package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.vomiter.extradelight.common.complex.workstations.oven.OvenBlockEntity",remap=false)
public abstract class OvenFoodMixin {
    @Shadow @Final private ItemStackHandler inventory;


    @ModifyVariable(method="processCooking",at=@At(value="STORE"),index=4)
    private ItemStack foodhealing$baked(ItemStack result, @Coerce Object recipe, @Coerce Object oven) {
        // A vessel charged once by this recipe must not become additional filled containers.
        if (((StationPortions.OvenRecipe)recipe).shouldConsumeContainer() || result.hasCraftingRemainingItem()) return result;
        int limit=Math.min(result.getMaxStackSize(),inventory.getSlotLimit(11));
        return StationPortions.food((BlockEntity)(Object)this,result,limit-inventory.getStackInSlot(11).getCount());
    }
}
