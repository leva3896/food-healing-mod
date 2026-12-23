package com.leva.foodhealing.mixin;

import com.leva.foodhealing.extension.FoodProductionResultSlotExtension;
import net.minecraft.network.chat.Component;
import com.leva.foodhealing.production.PreparedFood;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class MassCraftClickMixin {
    @org.spongepowered.asm.mixin.Unique private boolean foodhealing$committingFastCraft;

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void foodhealing$takeBatch(int index, int button, ClickType type, Player player, CallbackInfo ci) {
        var menu = (AbstractContainerMenu)(Object)this;
        if (index != 0 || !(menu instanceof CraftingMenu || menu instanceof InventoryMenu)) return;
        if (com.leva.foodhealing.compat.fastbench.FastWorkbenchCrafting.handles(menu.getSlot(0))) {
            if (foodhealing$committingFastCraft) {
                ci.cancel();
                return;
            }
            foodhealing$committingFastCraft = true;
            try {
                if (com.leva.foodhealing.compat.fastbench.FastWorkbenchCrafting.take(menu, player, button, type)) ci.cancel();
            } finally {
                foodhealing$committingFastCraft = false;
            }
            return;
        }
        if (!(menu.getSlot(0) instanceof FoodProductionResultSlotExtension result) || result.foodhealing$batch() == 0) return;
        ci.cancel();
        if (!(player instanceof ServerPlayer server)) return;
        Slot slot = menu.getSlot(0);
        boolean shift = type == ClickType.QUICK_MOVE;
        if (shift || type == ClickType.PICKUP) {
            ItemStack initial = slot.getItem().copy();
            for (int crafts = 0; crafts < (shift ? 64 : 1); crafts++) {
                if (PreparedFood.pending(server)) {
                    PreparedFood.inspect(server, false);
                    break;
                }
                long total = result.foodhealing$batch();
                ItemStack visible = slot.getItem();
                if (total <= 0 || visible.isEmpty() || !slot.mayPickup(player)
                        || !ItemStack.isSameItemSameTags(initial, visible)) break;
                int limit = visible.getMaxStackSize();
                ItemStack cursor = menu.getCarried();
                int toCursor = shift ? 0 : visible.getCount();
                if (!shift && !cursor.isEmpty() && (!ItemStack.isSameItemSameTags(cursor, visible)
                        || cursor.getCount() + toCursor > limit)) break;
                long remaining = total - toCursor;
                long room = 0;
                for (ItemStack stack : player.getInventory().items) {
                    if (stack.isEmpty()) room += limit;
                    else if (ItemStack.isSameItemSameTags(stack, visible)) room += limit - stack.getCount();
                }
                if (toCursor == 0 && room == 0) {
                    player.displayClientMessage(Component.translatable("message.foodhealing.batch_full"), true);
                    break;
                }
                // Reserve all output before native onTake can return recipe containers to inventory.
                ItemStack taken = slot.remove(visible.getCount());
                if (!shift) menu.setCarried(taken.copyWithCount(cursor.getCount() + toCursor));
                remaining = PreparedFood.insert(server, taken, remaining);
                if (remaining > 0) {
                    var recipe = ((ResultContainer)slot.container).getRecipeUsed();
                    PreparedFood.store(server, taken, remaining, recipe == null ? "" : recipe.getId().toString());
                    PreparedFood.inspect(server, false);
                }
                result.foodhealing$setBatch(0);
                slot.onTake(player, taken);
            }
        }
        server.containerMenu.broadcastFullState();
    }
}
