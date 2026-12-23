package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowInfinity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Only the native anvil's two boolean decisions change; costs and output stay native. */
@Mixin(AnvilMenu.class)
public abstract class CrossbowAnvilMixin extends ItemCombinerMenu {
    protected CrossbowAnvilMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) { super(type,id,inventory,access); }
    @Unique private boolean foodhealing$specialPreview;
    @Inject(method="createResult",at=@At("HEAD"))
    private void foodhealing$reset(CallbackInfo ci) { foodhealing$specialPreview=false; }
    @Redirect(method="createResult",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean foodhealing$category(Enchantment enchant, ItemStack left) {
        boolean nativeResult=enchant.canEnchant(left);
        // Creative already has a native category exception; do not claim that preview.
        if (!nativeResult && !player.getAbilities().instabuild && (enchant==Enchantments.INFINITY_ARROWS || enchant==Enchantments.POWER_ARROWS)
                && left==inputSlots.getItem(0) && CrossbowInfinity.eligible(player,left)) {
            foodhealing$specialPreview=true; return true;
        }
        return nativeResult;
    }
    @Redirect(method="createResult",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/enchantment/Enchantment;isCompatibleWith(Lnet/minecraft/world/item/enchantment/Enchantment;)Z"))
    private boolean foodhealing$pair(Enchantment incoming, Enchantment existing) {
        boolean nativeResult=incoming.isCompatibleWith(existing);
        boolean pair=incoming==Enchantments.INFINITY_ARROWS && existing==Enchantments.MENDING
                || incoming==Enchantments.MENDING && existing==Enchantments.INFINITY_ARROWS;
        if (!nativeResult && pair && CrossbowInfinity.eligible(player,inputSlots.getItem(0))) {
            foodhealing$specialPreview=true; return true;
        }
        return nativeResult;
    }
    @Inject(method="mayPickup",at=@At("HEAD"),cancellable=true)
    private void foodhealing$revalidate(Player actor, boolean hasResult, CallbackInfoReturnable<Boolean> ci) {
        if (foodhealing$specialPreview && (actor!=player || !CrossbowInfinity.eligible(player,inputSlots.getItem(0)))) ci.setReturnValue(false);
    }
    /** Native clicked() checks mayPickup, but direct quickMoveStack() does not. Check before transfer. */
    @Override public ItemStack quickMoveStack(Player actor,int index) {
        if (index==getResultSlot() && foodhealing$specialPreview && !getSlot(index).mayPickup(actor)) return ItemStack.EMPTY;
        return super.quickMoveStack(actor,index);
    }
}
