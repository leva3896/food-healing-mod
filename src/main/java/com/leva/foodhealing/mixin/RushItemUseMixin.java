package com.leva.foodhealing.mixin;

import com.leva.foodhealing.RushCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ServerPlayerGameMode.class)
abstract class RushItemUseMixin {
    @Redirect(method="useItem", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/item/ItemStack;use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;"),require=1)
    private InteractionResultHolder<ItemStack> foodhealing$directUse(ItemStack stack, Level level, Player player, InteractionHand hand) {
        int count = stack.getCount();
        Item item = stack.getItem();
        var result = stack.use(level, player, hand);
        if (player instanceof ServerPlayer server && result.getResult().consumesAction() && !player.isUsingItem()
                && !stack.isDamageableItem() && (stack.getCount() < count || item instanceof ThrowablePotionItem
                || item instanceof EnderpearlItem || item instanceof EggItem || item instanceof SnowballItem))
            RushCombat.consumed(server);
        return result;
    }
}
