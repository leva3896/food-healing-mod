package com.leva.foodhealing;

import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.mixin.CrossbowItemAccess;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Runtime-only sessions, created exclusively by a legitimate server CrossbowItem.use. */
@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID)
public final class CrossbowFullAutoController {
    public static final int INPUT_TIMEOUT_TICKS = 12;
    private static final Map<ServerPlayer, Session> SESSIONS = new IdentityHashMap<>();
    // A stopped hold cannot fall through into a charged vanilla shot. Release removes this latch.
    private static final Set<ServerPlayer> BLOCKED = Collections.newSetFromMap(new IdentityHashMap<>());
    private CrossbowFullAutoController() { }
    private static final class Session {
        final ServerPlayer player;
        final ServerLevel level;
        final InteractionHand hand;
        final ItemStack weapon;
        final int slot;
        final UUID generation = UUID.randomUUID();
        final CrossbowShotClock clock = new CrossbowShotClock();
        long lastInput, lastTick, validTicks, volleys;
        boolean confirmed;
        Session(ServerPlayer player, InteractionHand hand, ItemStack weapon, long now) {
            this.player = player; level = player.serverLevel(); this.hand = hand; this.weapon = weapon;
            slot = player.getInventory().selected; lastInput = now; lastTick = now;
        }
    }
    public static boolean supportedWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.CROSSBOW) && stack.getItem().getClass() == CrossbowItem.class;
    }
    public static boolean enabled(Player player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> CrossbowSettings.effective(data, CrossbowSetting.FULL_AUTO)).orElse(false);
    }
    private static boolean usable(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected()
                && player.connection != null && player.connection.isAcceptingMessages()
                && player.containerMenu == player.inventoryMenu && !player.isUsingItem();
    }
    private static boolean valid(Session s) {
        return usable(s.player) && enabled(s.player) && s.player.serverLevel() == s.level
                && s.player.getInventory().selected == s.slot && s.player.getItemInHand(s.hand) == s.weapon
                && supportedWeapon(s.weapon) && !s.player.getCooldowns().isOnCooldown(s.weapon.getItem());
    }
    public static boolean onUse(ServerPlayer player, InteractionHand hand, ItemStack weapon) {
        if (!supportedWeapon(weapon)) return false;
        if (BLOCKED.contains(player)) {
            Session s = SESSIONS.get(player);
            if (s != null && (s.hand != hand || s.weapon != weapon || !valid(s))) stop(player, "repeated-use-invalid");
            return true;
        }
        if (!enabled(player)) return false;
        BLOCKED.add(player);
        if (usable(player) && !player.getCooldowns().isOnCooldown(weapon.getItem()))
            SESSIONS.put(player, new Session(player, hand, weapon, player.serverLevel().getGameTime()));
        return true;
    }
    public static void intent(ServerPlayer player, boolean held) {
        if (player != null) intent(player, held, player.serverLevel().getGameTime());
    }
    static void intent(ServerPlayer player, boolean held, long now) {
        if (!held) { stop(player, "released"); BLOCKED.remove(player); return; }
        Session s = SESSIONS.get(player);
        if (s == null) return; // Input alone never starts or revives a session.
        if (!valid(s) || now < s.lastInput || now - s.lastInput >= INPUT_TIMEOUT_TICKS) {
            stop(player, "invalid-input-or-expired"); return;
        }
        s.lastInput = now; s.confirmed = true;
    }
    static void tick(ServerPlayer player, long now) {
        Session s = SESSIONS.get(player);
        if (s == null || now == s.lastTick) return;
        if (!valid(s) || now < s.lastTick || now - s.lastInput >= INPUT_TIMEOUT_TICKS) {
            stop(player, "invalid-or-expired"); return;
        }
        int level = CrossbowQuickCharge.read(s.weapon);
        if (!CrossbowShotClock.supportedLevel(level)) { stop(player, "unsupported-quick-charge"); return; }
        s.lastTick = now;
        if (!s.confirmed) return;
        s.validTicks++;
        int due = s.clock.tick(level,Supremacy.active(player)); // Exactly one addition per valid tick, even when multiple volleys are due.
        for (int i = 0; i < due; i++) {
            if (SESSIONS.get(player) != s) { s.clock.reset(); return; }
            if (!valid(s) || !CrossbowShotClock.supportedLevel(CrossbowQuickCharge.read(s.weapon))) {
                stop(player, "invalid-before-volley"); return;
            }
            boolean fired = fire(s);
            // Native events can release/replace the session. Never continue or stop a replacement session.
            if (SESSIONS.get(player) != s) { s.clock.reset(); return; }
            if (!fired) { stop(player, "shot-refused"); return; }
            s.volleys++;
            if (!valid(s) || !CrossbowShotClock.supportedLevel(CrossbowQuickCharge.read(s.weapon))
                    || !CrossbowProjectileProvenance.supportedAmmo(player.getProjectile(s.weapon))) {
                stop(player, "weapon-ammo-or-level-ended"); return;
            }
        }
    }
    private static boolean fire(Session s) {
        List<ItemStack> loaded = CrossbowItemAccess.foodhealing$getChargedProjectiles(s.weapon);
        if (CrossbowItem.isCharged(s.weapon)) {
            if ((loaded.size() != 1 && loaded.size() != 3) || loaded.stream().anyMatch(a -> !CrossbowProjectileProvenance.supportedAmmo(a))) return false;
        } else {
            if (!loaded.isEmpty() || !CrossbowProjectileProvenance.supportedAmmo(s.player.getProjectile(s.weapon))) return false;
            try (var ignored = CrossbowProjectileProvenance.open(s.player, s.hand, s.weapon)) {
                if (!CrossbowInfinity.load(s.player, s.weapon)) return false;
            }
            CrossbowItem.setCharged(s.weapon, true);
        }
        try (var ignored = CrossbowProjectileProvenance.open(s.player, s.hand, s.weapon);
             var effects = CrossbowShotEffects.openFullAuto(s.player, s.hand, s.weapon)) {
            CrossbowItem.performShooting(s.level, s.player, s.hand, s.weapon,
                    CrossbowItemAccess.foodhealing$getShootingPower(s.weapon), 1.0F);
        }
        // Forge ArrowLoose cancellation leaves the native loaded list untouched. Retain it; never refund.
        if (!CrossbowItemAccess.foodhealing$getChargedProjectiles(s.weapon).isEmpty()) return false;
        CrossbowItem.setCharged(s.weapon, false);
        return true;
    }
    private static void stop(ServerPlayer player, String reason) {
        Session s = SESSIONS.remove(player);
        if (s != null) {
            LogUtils.getLogger().debug("FH_CROSSBOW_STOP generation={} ticks={} volleys={} reason={}",
                    s.generation, s.validTicks, s.volleys, reason);
            s.clock.reset();
        }
    }
    static boolean active(ServerPlayer player) { return SESSIONS.containsKey(player); }
    static long volleys(ServerPlayer player) { Session s = SESSIONS.get(player); return s == null ? 0 : s.volleys; }
    static int credit(ServerPlayer player) { Session s = SESSIONS.get(player); return s == null ? 0 : s.clock.credit(); }
    @SubscribeEvent public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player)
            tick(player, player.serverLevel().getGameTime());
    }
    @SubscribeEvent public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stop(player, "death");
    }
    @SubscribeEvent public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { stop(player, "logout"); BLOCKED.remove(player); }
    }
    @SubscribeEvent public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stop(player, "dimension");
    }
    @SubscribeEvent public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer old && event.getEntity() instanceof ServerPlayer player) {
            boolean blocked = BLOCKED.remove(old); stop(old, "clone");
            if (blocked) BLOCKED.add(player);
        }
    }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) stop(player, "respawn");
    }
    @SubscribeEvent public static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.values().forEach(s -> s.clock.reset()); SESSIONS.clear(); BLOCKED.clear();
    }
}
