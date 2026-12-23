package com.leva.foodhealing.compat.sophisticated;

import com.leva.foodhealing.SatisfactionTransactions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper;

/** Synchronous native invocations only. No inventory selection, persistent state or tick task. */
public final class FeedingBridge {
    private static final ResourceLocation ADVANCED = new ResourceLocation("sophisticatedbackpacks", "advanced_feeding_upgrade");
    private static final ResourceLocation BASIC = new ResourceLocation("sophisticatedbackpacks", "feeding_upgrade");
    private static final ThreadLocal<Meal> CURRENT = new ThreadLocal<>();
    private FeedingBridge() { }
    public static boolean backpackUpgrade(FeedingUpgradeWrapper wrapper) {
        var item = wrapper.getUpgradeStack().getItem();
        return item == ForgeRegistries.ITEMS.getValue(BASIC) || item == ForgeRegistries.ITEMS.getValue(ADVANCED);
    }
    public static boolean eligible(Player player, Level level) {
        if (!(player instanceof ServerPlayer serverPlayer) || level.isClientSide() || player.level() != level) return false;
        var server = serverPlayer.getServer();
        return server != null && server.isSameThread() && player.isAlive() && !player.isRemoved()
                && server.getPlayerList().getPlayer(player.getUUID()) == player
                && serverPlayer.connection != null && serverPlayer.connection.player == player
                && serverPlayer.connection.connection.isConnected() && !serverPlayer.hasDisconnected();
    }
    public static boolean fullHunger(FeedingUpgradeWrapper wrapper, Player player, Level level) {
        return eligible(player, level) && wrapper.isEnabled()
                && wrapper.getUpgradeStack().getItem() == ForgeRegistries.ITEMS.getValue(ADVANCED)
                && wrapper.shouldFeedImmediatelyWhenHurt() && player.getFoodData().getFoodLevel() == 20
                && player.getHealth() < player.getMaxHealth() - 0.1F;
    }
    public static Meal enter(FeedingUpgradeWrapper wrapper, ServerPlayer player, Integer slot,
                             ItemStack source, ITrackedContentsItemHandler inventory) {
        return new Meal(wrapper, player, slot, source, inventory);
    }
    public static boolean preserve(FeedingUpgradeWrapper wrapper, ItemStack source) {
        Meal meal = CURRENT.get();
        if (meal == null || meal.wrapper != wrapper || meal.source != source) return false;
        meal.preserve = meal.decision.preserve();
        return meal.preserve;
    }
    public static boolean preserved(FeedingUpgradeWrapper wrapper) {
        Meal meal = CURRENT.get();
        return meal != null && meal.wrapper == wrapper && meal.preserve;
    }
    public static final class Meal implements AutoCloseable {
        private final FeedingUpgradeWrapper wrapper;
        private final ServerPlayer player;
        private final int slot;
        private final ITrackedContentsItemHandler inventory;
        private final ItemStack source;
        private final ItemStack hand;
        private final int selected;
        private final boolean wasUsing;
        private final Meal previous;
        private final SatisfactionTransactions.AutoFoodUse decision;
        private boolean preserve;
        private Meal(FeedingUpgradeWrapper wrapper, ServerPlayer player, Integer slot,
                     ItemStack source, ITrackedContentsItemHandler inventory) {
            this.wrapper = wrapper; this.player = player; this.slot = slot;
            this.inventory = inventory; this.source = source;
            selected = player.getInventory().selected; hand = player.getMainHandItem(); wasUsing = player.isUsingItem();
            previous = CURRENT.get(); decision = SatisfactionTransactions.autoFoodUse(player, source);
            CURRENT.set(this);
        }
        @Override public void close() {
            try {
                // Native code only restores on normal returns. Keep its hand substitution scoped on throws too.
                player.getInventory().items.set(selected, hand);
                if (!wasUsing && player.getUseItem() == source) player.stopUsingItem();
            } finally {
                try { decision.close(); }
                finally { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); }
            }
        }
    }
}
