package com.leva.foodhealing.mixin;

import com.leva.foodhealing.client.ClientCrossbowInput;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
public abstract class ClientCrossbowItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void foodhealing$input(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> ci) {
        if (level.isClientSide && ClientCrossbowInput.begin(hand, player.getItemInHand(hand)))
            ci.setReturnValue(InteractionResultHolder.consume(player.getItemInHand(hand)));
    }
}
