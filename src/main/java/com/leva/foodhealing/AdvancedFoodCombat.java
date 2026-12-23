package com.leva.foodhealing;

import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.critical.CriticalCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = "foodhealing")
public final class AdvancedFoodCombat {
    private static final WeakHashMap<ServerPlayer, Chain> CHAINS = new WeakHashMap<>();
    private AdvancedFoodCombat() {}

    public record Chain(int hits, long lastHit) {
        public boolean active(long now) { return now >= lastHit && now - lastHit < 100; }
        public int bonus(long now) { return active(now) ? (hits >= 5 ? 50 : 25) : 0; }
        public Chain next(long now) { return new Chain(active(now) ? Math.min(5, hits + 1) : 1, now); }
    }

    public static boolean enabled(Player player, String id) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(FoodHealingSkills::advancedUnlocked)
                .map(data -> FoodHealingSkills.isEnabled(data, id)).orElse(false);
    }

    static int peakLevel(IShokugiData data, float hp, float maxHP) {
        return maxHP > 0 && hp >= maxHP * .4d
                ? FoodHealingSkills.getEnabledLevel(data, FoodHealingSkillIds.PEAK_PERFORMANCE) : 0;
    }

    public static float incoming(ServerPlayer player, IShokugiData data, float amount) {
        if (FoodHealingSkills.advancedUnlocked(data) && peakLevel(data, player.getHealth(), player.getMaxHealth()) > 0)
            amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, .6);
        return CombatStats.challenged(player, data) ? CombatStats.reduce(amount,
                player.getAbsorptionAmount() > 0 ? player.getAbsorptionAmount() : player.getHealth(),
                CombatStats.level(data, "challenger")) : amount;
    }

    public static Chain chain(ServerPlayer player) {
        Chain chain = CHAINS.get(player);
        if (chain != null && !chain.active(player.level().getGameTime())) {
            clear(player);
            return null;
        }
        return chain;
    }

    public static void clear(ServerPlayer player) { CHAINS.remove(player); }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getOriginal() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void gather(CriticalCombat.Gather event) {
        if (enabled(event.attacker, FoodHealingSkillIds.CHAIN_ATTACK)) {
            Chain previous = chain(event.attacker);
            if (previous != null) event.additionalChance += previous.bonus(event.attacker.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void landed(CriticalCombat.Landed event) {
        ServerPlayer player = event.result.attacker();
        if (!player.isAlive() || player.hasDisconnected()) return;
        player.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(FoodHealingSkills::advancedUnlocked).ifPresent(data -> {
            if (event.rushEligible) RushCombat.advance(player, data, event.effectiveHits);
            if (FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.CHAIN_ATTACK)) {
                long now = player.level().getGameTime();
                CHAINS.compute(player, (ignored, previous) -> previous == null ? new Chain(1, now) : previous.next(now));
            }
            int rank = FoodHealingSkills.getEnabledLevel(data, FoodHealingSkillIds.LIFE_STEAL);
            if (rank > 0 && event.result.target() instanceof Mob && event.actualLoss > 0) {
                double heal = event.actualLoss * (.05 * rank) * FoodHealingBaseStats.recoveryMultiplier(data);
                player.heal((float)Math.min(Float.MAX_VALUE, heal));
            }
        });
    }
}
