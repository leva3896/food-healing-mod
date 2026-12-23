package com.leva.foodhealing.compat.fastbench;

import com.leva.foodhealing.FoodProductionTransactions;
import com.leva.foodhealing.production.MassProduction;
import com.leva.foodhealing.production.PreparedFood;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.fml.ModList;

/** Leaves FastWorkbench's recipe cache and result packets in their native representation. */
public final class FastWorkbenchCrafting {
    private static final String SLOT = "dev.shadowsoffire.fastbench.util.CraftResultSlotExt";

    private FastWorkbenchCrafting() {}

    private static final class Version {
        static final boolean SUPPORTED = ModList.get().getModContainerById("fastbench")
                .map(mod -> mod.getModInfo().getVersion().toString().equals("8.0.4")).orElse(false);
    }

    public static boolean handles(Slot slot) {
        return SLOT.equals(slot.getClass().getName()) && Version.SUPPORTED;
    }

    private static long portions(Player player, ItemStack raw) {
        if (raw.isEmpty() || raw.getFoodProperties(player) == null) return raw.getCount();
        var plan = FoodProductionTransactions.planPersonalCraftingResult(player, raw);
        int base = plan.displayedResult().getCount() + plan.overflow().getCount();
        return MassProduction.portions(base, MassProduction.personal(player));
    }

    public static boolean take(AbstractContainerMenu menu, Player player, int button, ClickType type) {
        Slot slot = menu.getSlot(0);
        ItemStack base = slot.getItem().copy();
        long total = portions(player, base);
        if (total <= base.getCount() || type == ClickType.CLONE) return false;
        if (!(player instanceof ServerPlayer server)) return true;
        if (!(menu.getSlot(1).container instanceof CraftingContainer grid)
                || !(slot.container instanceof ResultContainer result)) return true;
        if (!(result.getRecipeUsed() instanceof CraftingRecipe recipe)) return true;

        boolean shift = type == ClickType.QUICK_MOVE;
        boolean hotkey = type == ClickType.SWAP && (button >= 0 && button < 9 || button == 40);
        boolean drop = type == ClickType.THROW && menu.getCarried().isEmpty();
        if (shift || hotkey || drop || type == ClickType.PICKUP) {
            for (int i = 0; i < (shift ? 64 : 1); i++) {
                // The cached slot can outlive a grid change until FastWorkbench's next update.
                if (result.getRecipeUsed() != recipe || !recipe.matches(grid, player.level())
                        || !slot.mayPickup(player) || !ItemStack.matches(base, slot.getItem())
                        || !ItemStack.matches(base, recipe.assemble(grid, player.level().registryAccess()))) break;
                total = portions(player, base);
                if (total <= base.getCount()) break;
                if (PreparedFood.pending(server)) {
                    PreparedFood.inspect(server, false);
                    break;
                }
                int direct = shift ? 0 : (int)Math.min(total, base.getMaxStackSize());
                ItemStack target = hotkey ? player.getInventory().getItem(button) : menu.getCarried();
                if (!shift && !drop && !target.isEmpty() && (!ItemStack.isSameItemSameTags(target, base)
                        || target.getCount() > base.getMaxStackSize() - direct)) break;
                if (shift && player.getInventory().items.stream().noneMatch(stack -> stack.isEmpty()
                        || ItemStack.isSameItemSameTags(stack, base) && stack.getCount() < base.getMaxStackSize())) break;

                // remove() returns a copy. onTake() pays for one recipe and returns its containers.
                ItemStack taken = slot.remove(base.getCount());
                if (!ItemStack.matches(base, taken)) break;
                slot.onTake(player, taken);
                if (hotkey) {
                    // Native recipe remainders may have occupied the hotbar cell during onTake.
                    ItemStack after = player.getInventory().getItem(button);
                    if (after.isEmpty() || ItemStack.isSameItemSameTags(after, base)
                            && after.getCount() <= base.getMaxStackSize() - direct) {
                        player.getInventory().setItem(button, base.copyWithCount(after.getCount() + direct));
                    } else direct = 0;
                }
                else if (drop) player.drop(base.copyWithCount(direct), true);
                else if (!shift) menu.setCarried(base.copyWithCount(target.getCount() + direct));
                long left = PreparedFood.insert(server, base, total - direct);
                if (left > 0) {
                    PreparedFood.store(server, base, left, recipe.getId().toString());
                    PreparedFood.inspect(server, false);
                    break;
                }
            }
        }
        menu.broadcastFullState();
        return true;
    }
}
