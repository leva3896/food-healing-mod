package com.leva.foodhealing.mixin.sophisticated;

import com.leva.foodhealing.compat.SophisticatedFeedingGate;
import com.leva.foodhealing.compat.sophisticated.FeedingBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper", remap = false)
public abstract class FeedingUpgradeMixin {
    @Shadow private boolean tryFeedingStack(Level level, int missing, Player player, Integer slot,
                                            ItemStack source, ITrackedContentsItemHandler inventory) { throw new AssertionError(); }

    @ModifyVariable(method = "feedPlayerAndGetHungry" + SophisticatedFeedingGate.PLAYER_LEVEL,
            at = @At("STORE"), ordinal = 0, require = 1, expect = 1, allow = 1, remap = false)
    private int foodhealing$advancedDeficit(int missing, Player player, Level level) {
        // Only the local eligibility deficit changes. Actual FoodData stays 20, yielding native cooldown100.
        return missing == 0 && FeedingBridge.fullHunger((FeedingUpgradeWrapper) (Object) this, player, level) ? 1 : missing;
    }

    @Redirect(method = "lambda$tryFeedingFoodFromStorage$2",
            at = @At(value = "INVOKE", target = "Lnet/p3pp3rf1y/sophisticatedcore/upgrades/feeding/FeedingUpgradeWrapper;tryFeedingStack" + SophisticatedFeedingGate.STACK),
            require = 1, expect = 1, allow = 1, remap = false)
    private boolean foodhealing$scope(FeedingUpgradeWrapper wrapper, Level level, int missing, Player player,
                                     Integer slot, ItemStack source, ITrackedContentsItemHandler inventory) {
        if (!FeedingBridge.backpackUpgrade(wrapper) || !FeedingBridge.eligible(player, level) || !source.isEdible())
            return tryFeedingStack(level, missing, player, slot, source, inventory);
        try (var meal = FeedingBridge.enter(wrapper, (ServerPlayer) player, slot, source, inventory)) {
            return tryFeedingStack(level, missing, player, slot, source, inventory);
        }
    }

    @Redirect(method = "tryFeedingStack" + SophisticatedFeedingGate.STACK,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_41774_(I)V"),
            require = 1, expect = 1, allow = 1, remap = false)
    private void foodhealing$beforeSourceShrink(ItemStack source, int amount) {
        if (!FeedingBridge.preserve((FeedingUpgradeWrapper) (Object) this, source)) source.shrink(amount);
    }

    @Redirect(method = "tryFeedingStack" + SophisticatedFeedingGate.STACK,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;m_5922_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"),
            require = 1, expect = 1, allow = 1, remap = false)
    private ItemStack foodhealing$nativeFinish(Item item, ItemStack copy, Level level, LivingEntity player) {
        ItemStack remainder = item.finishUsingItem(copy, level, player);
        // Effects execute once on the native single-food copy; preserved meals own no new remainder.
        return FeedingBridge.preserved((FeedingUpgradeWrapper) (Object) this) ? ItemStack.EMPTY : remainder;
    }
}
