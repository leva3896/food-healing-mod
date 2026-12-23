package com.leva.foodhealing.production;

import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public final class StationPortions {
    public interface OvenRecipe { boolean shouldConsumeContainer(); }
    public interface PlatingTarget { net.minecraft.world.entity.player.Player foodhealing$customer(); }
    public interface Pouring {
        Fluid foodhealing$fluid();
        int getAmount();
    }
    private StationPortions() {}
    public static final String DRINK = "foodhealing:prepared_drink";
    public static void refill(BlockEntity station, FluidTank tank) {
        var data = station.getPersistentData();
        if (!data.contains(DRINK, 10)) return;
        var batch = data.getCompound(DRINK);
        var unit = FluidStack.loadFluidStackFromNBT(batch.getCompound("Unit"));
        long left = batch.getLong("Servings");
        if (unit.isEmpty() || left <= 0 || !tank.isEmpty() && !tank.getFluid().isFluidEqual(unit)) return;
        long count = Math.min(left, (tank.getCapacity() - tank.getFluidAmount()) / unit.getAmount());
        if (count <= 0) return;
        int added = (int)(count * unit.getAmount());
        unit.setAmount(tank.getFluidAmount() + added);
        tank.setFluid(unit);
        if (count == left) data.remove(DRINK);
        else batch.putLong("Servings",left-count);
        station.setChanged();
    }

    public static void pack(BlockEntity station, CompoundTag output) {
        var data=station.getPersistentData();
        if (data.contains(DRINK,10)) {
            var forge=output.getCompound("ForgeData");
            forge.put(DRINK, data.getCompound(DRINK).copy());
            output.put("ForgeData",forge);
        }
    }

    public static ItemStack food(BlockEntity station, ItemStack base, int room) {
        if (!base.isEdible() || room <= base.getCount()) return base;
        long rank = MassProduction.shared(station.getLevel());
        if (rank == 0) return base;
        return base.copyWithCount((int)Math.min(room, MassProduction.portions(base.getCount(),rank)));
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    public static void finishDrink(BlockEntity station, FluidTank tank, FluidStack result, String type) {
        long rank = MassProduction.shared(station.getLevel());
        int space = Math.max(0, tank.getCapacity() - result.getAmount());
        if (rank > 0 && !result.isEmpty()) {
            int serving = 0;
            var recipeType = net.minecraftforge.registries.ForgeRegistries.RECIPE_TYPES.getValue(new net.minecraft.resources.ResourceLocation(type));
            if (recipeType != null) for (var recipe : station.getLevel().getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType)recipeType)) {
                if (!(recipe instanceof Pouring pour) || pour.foodhealing$fluid() != result.getFluid()) continue;
                int amount = pour.getAmount();
                if (amount <= 0 || serving != 0 && serving != amount) { serving = 0; break; }
                serving = amount;
            }
            if (serving > 0) {
                result = result.copy();
                long placed = Math.min(rank, space / serving);
                result.grow((int)placed * serving);
                if (rank > placed) {
                    var batch = new CompoundTag();
                    var unit = result.copy();
                    unit.setAmount(serving);
                    batch.put("Unit", unit.writeToNBT(new CompoundTag()));
                    batch.putLong("Servings", rank - placed);
                    station.getPersistentData().put(DRINK, batch);
                    station.setChanged();
                }
            }
        }
        tank.setFluid(result);
    }
}
