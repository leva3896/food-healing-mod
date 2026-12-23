package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.MassProduction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity", remap = false)
public abstract class CookingBatchMixin {
    @Shadow @Final private ItemStackHandler inventory;
    @Shadow private ItemStack mealContainerStack;
    @Unique private static final String BATCH = "foodhealing:prepared_servings";
    @Unique private BlockEntity foodhealing$pot() { return (BlockEntity)(Object)this; }

    @ModifyVariable(method = "canCook", at = @At("STORE"), ordinal = 0)
    private ItemStack foodhealing$check(ItemStack base) {
        if (base.isEmpty()) return base;
        if (foodhealing$pot().getPersistentData().contains(BATCH)) return ItemStack.EMPTY;
        long rank = MassProduction.shared(foodhealing$pot().getLevel());
        if (rank == 0) return base;
        ItemStack meal = inventory.getStackInSlot(6);
        if (!meal.isEmpty() && meal.getCount() >= meal.getMaxStackSize()) return ItemStack.EMPTY;
        return base;
    }

    @ModifyVariable(method = "processCooking", at = @At("STORE"), ordinal = 0)
    private ItemStack foodhealing$complete(ItemStack base) {
        long rank = MassProduction.shared(foodhealing$pot().getLevel());
        if (base.isEmpty() || rank == 0) return base;
        long total = MassProduction.portions(base.getCount(), rank); // canCook approved this same tick
        int room = base.getMaxStackSize() - inventory.getStackInSlot(6).getCount();
        int first = (int)Math.min(room, total);
        if (total > first) {
            CompoundTag batch = new CompoundTag();
            batch.put("Meal", base.copyWithCount(1).serializeNBT());
            batch.put("Container", mealContainerStack.serializeNBT());
            batch.putLong("Count", total - first);
            foodhealing$pot().getPersistentData().put(BATCH, batch);
        }
        return base.copyWithCount(first);
    }

    @Unique private static boolean foodhealing$refill(CompoundTag data, ItemStackHandler inventory) {
        if (!data.contains(BATCH)) return false;
        var batch = data.getCompound(BATCH);
        var unit = ItemStack.of(batch.getCompound("Meal"));
        long remaining = batch.getLong("Count");
        if (unit.isEmpty() || remaining <= 0) return false;
        var meal = inventory.getStackInSlot(6);
        if (!meal.isEmpty() && !ItemStack.isSameItemSameTags(unit, meal)) return false;
        int inserted = (int)Math.min(remaining, unit.getMaxStackSize() - meal.getCount());
        if (inserted <= 0) return false;
        inventory.setStackInSlot(6, unit.copyWithCount(meal.getCount() + inserted));
        if (inserted == remaining) data.remove(BATCH);
        else batch.putLong("Count", remaining - inserted);
        return true;
    }
    @Inject(method = "cookingTick", at = @At("RETURN"))
    private static void foodhealing$restock(Level level, BlockPos pos, BlockState state, @Coerce Object target, CallbackInfo ci) {
        var pot = (CookingBatchMixin)target;
        var data = pot.foodhealing$pot().getPersistentData();
        if (!data.contains(BATCH)) return;
        var batch = data.getCompound(BATCH);
        if (foodhealing$refill(data, pot.inventory)) {
            pot.mealContainerStack = ItemStack.of(batch.getCompound("Container"));
            pot.foodhealing$pot().setChanged();
        }
    }
    @Inject(method = "writeMeal", at = @At("RETURN"))
    private void foodhealing$pack(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        var data = foodhealing$pot().getPersistentData();
        if (data.contains(BATCH)) {
            CompoundTag packed = cir.getReturnValue();
            var forge = packed.getCompound("ForgeData");
            forge.put(BATCH, data.getCompound(BATCH).copy());
            packed.put("ForgeData", forge);
            // The last serving can be removed by a player between block ticks.
            var contents = new ItemStackHandler(9);
            if (packed.contains("Inventory")) contents.deserializeNBT(packed.getCompound("Inventory"));
            var container = data.getCompound(BATCH).getCompound("Container").copy();
            if (foodhealing$refill(forge, contents)) {
                packed.put("Inventory", contents.serializeNBT());
                packed.put("Container", container);
            }
        }
    }
    @Inject(method = "takeServingFromItem", at = @At("RETURN"))
    private static void foodhealing$servePacked(ItemStack pot, CallbackInfo ci) {
        var packed = pot.getTagElement("BlockEntityTag");
        if (packed == null || !packed.getCompound("ForgeData").contains(BATCH)) return;
        var contents = new ItemStackHandler(9);
        contents.deserializeNBT(packed.getCompound("Inventory"));
        if (foodhealing$refill(packed.getCompound("ForgeData"), contents))
            packed.put("Inventory", contents.serializeNBT());
    }
}
