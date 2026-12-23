package com.leva.foodhealing;

import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.IdentityHashMap;

/** Server invocation-local angle policy and ephemeral, per-player/level sound windows. */
@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID)
public final class CrossbowShotEffects {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();
    private static final IdentityHashMap<ServerPlayer, SoundWindow<ServerLevel>> SOUNDS = new IdentityHashMap<>();
    private CrossbowShotEffects() { }

    private static final class Frame {
        final ServerPlayer player;
        final ServerLevel level;
        final InteractionHand hand;
        final ItemStack weapon;
        final boolean fullAuto;
        final boolean speed;
        final boolean iframe;
        final boolean pvp;
        final boolean immunity;
        final int power;
        final java.util.UUID volley = java.util.UUID.randomUUID();
        int nativeDepth;
        Frame(ServerPlayer player, InteractionHand hand, ItemStack weapon, boolean fullAuto) {
            this.player = player; this.level = player.serverLevel(); this.hand = hand;
            this.weapon = weapon; this.fullAuto = fullAuto;
            this.power = CrossbowPower.level(weapon);
            this.immunity = player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                    .map(data -> CrossbowSettings.effective(data, CrossbowSetting.PROJECTILE_IMMUNITY)).orElse(false);
            this.iframe = player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                    .map(data -> CrossbowSettings.effective(data, CrossbowSetting.IGNORE_IFRAMES)).orElse(false);
            this.pvp = player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                    .map(data -> CrossbowSettings.effective(data, CrossbowSetting.ENHANCED_PVP)).orElse(false);
            this.speed = player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                    .map(data -> CrossbowSettings.effective(data, CrossbowSetting.PROJECTILE_SPEED)).orElse(false);
        }
    }
    public static final class Scope implements AutoCloseable {
        private final Frame previous;
        private Scope(Frame frame) { previous = CURRENT.get(); CURRENT.set(frame); }
        @Override public void close() {
            if (previous == null) CURRENT.remove(); else CURRENT.set(previous);
        }
    }
    public static Scope openManual(Level level, LivingEntity actor, InteractionHand hand, ItemStack weapon) {
        return open(level, actor, hand, weapon, false);
    }
    public static Scope openFullAuto(ServerPlayer player, InteractionHand hand, ItemStack weapon) {
        return open(player.level(), player, hand, weapon, true);
    }
    private static Scope open(Level level, LivingEntity actor, InteractionHand hand, ItemStack weapon, boolean fullAuto) {
        // Snapshot eligibility for the native volley, including its last projectile if the weapon breaks.
        boolean eligible = CURRENT.get() == null && !level.isClientSide && actor instanceof ServerPlayer player
                && player.level() == level && player.getItemInHand(hand) == weapon
                && CrossbowFullAutoController.supportedWeapon(weapon)
                && player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(CrossbowSettings::available).orElse(false)
                && (fullAuto ? CrossbowProjectileProvenance.loading(actor, weapon)
                    && CrossbowFullAutoController.enabled(player) : !CrossbowProjectileProvenance.active());
        return new Scope(eligible ? new Frame((ServerPlayer)actor, hand, weapon, fullAuto) : null);
    }
    public static void enterNative() { Frame f = CURRENT.get(); if (f != null) f.nativeDepth++; }
    public static void exitNative() { Frame f = CURRENT.get(); if (f != null) f.nativeDepth--; }
    private static Frame matching(Level level, LivingEntity actor, InteractionHand hand, ItemStack weapon) {
        Frame f = CURRENT.get();
        return f != null && f.nativeDepth == 1 && !level.isClientSide && f.level == level
                && f.player == actor && actor.level() == level && f.hand == hand && f.weapon == weapon
                && (!f.fullAuto || CrossbowProjectileProvenance.matches(level, actor, hand, weapon)) ? f : null;
    }
    public static float angle(Level level, LivingEntity actor, InteractionHand hand, ItemStack weapon, float nativeAngle) {
        return matching(level, actor, hand, weapon) == null ? nativeAngle : converge(nativeAngle);
    }
    public static float velocity(Level level, LivingEntity actor, InteractionHand hand, ItemStack weapon, ItemStack ammo, float nativeVelocity) {
        Frame f = matching(level, actor, hand, weapon);
        return f != null && f.speed && CrossbowProjectileProvenance.supportedAmmo(ammo) ? nativeVelocity * 5.0F : nativeVelocity;
    }
    public static void markSpeedSpawn(net.minecraft.world.entity.Entity entity, LivingEntity actor, InteractionHand hand, ItemStack weapon, ItemStack ammo) {
        Frame f = matching(entity.level(), actor, hand, weapon);
        if (f == null || !f.speed || !CrossbowProjectileProvenance.supportedAmmo(ammo)
                || !(entity instanceof net.minecraft.world.entity.projectile.Projectile p) || p.getOwner() != f.player) return;
        // The FullAuto marker was written immediately before this call; retain its volley.
        java.util.UUID volley = f.fullAuto ? CrossbowProjectileSpeed.marker(entity).getUUID("Volley") : f.volley;
        CrossbowProjectileSpeed.mark(entity, f.player.getUUID(), volley, f.fullAuto);
    }
    public static void markIFrameSpawn(net.minecraft.world.entity.Entity entity, LivingEntity actor, InteractionHand hand, ItemStack weapon, ItemStack ammo) {
        Frame f = matching(entity.level(), actor, hand, weapon);
        if (f != null && f.iframe && CrossbowProjectileProvenance.supportedAmmo(ammo)
                && entity instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() == f.player)
            CrossbowIFrames.mark(entity, f.player.getUUID(), f.volley, f.pvp);
    }
    public static void markPowerAndVisual(net.minecraft.world.entity.Entity entity, LivingEntity actor, InteractionHand hand, ItemStack weapon, ItemStack ammo) {
        Frame f = matching(entity.level(), actor, hand, weapon);
        if (f == null || !CrossbowProjectileProvenance.supportedAmmo(ammo) || !CrossbowPower.supported(entity)
                || !(entity instanceof net.minecraft.world.entity.projectile.Projectile p) || p.getOwner() != f.player) return;
        if (entity instanceof CrossbowArrowVisual visual) visual.foodhealing$quietTrail(true);
        CrossbowPower.mark(entity, f.player.getUUID(), f.volley, f.power, f.pvp);
    }
    public static void markImmunitySpawn(net.minecraft.world.entity.Entity entity, LivingEntity actor, InteractionHand hand, ItemStack weapon, ItemStack ammo) {
        Frame f = matching(entity.level(), actor, hand, weapon);
        if (f != null && f.immunity && CrossbowProjectileProvenance.supportedAmmo(ammo)
                && entity instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() == f.player)
            CrossbowProjectileImmunity.mark(entity, f.player.getUUID(), f.volley, f.pvp);
    }
    static float converge(float angle) { return angle == -10F ? -2F : angle == 10F ? 2F : angle; }

    public static void playShotSound(Level level, Player audienceExclusion, double x, double y, double z,
            SoundEvent sound, SoundSource source, float volume, float pitch,
            LivingEntity actor, InteractionHand hand, ItemStack weapon) {
        Frame f = matching(level, actor, hand, weapon);
        if (f != null && f.fullAuto && sound == SoundEvents.CROSSBOW_SHOOT) {
            if (!SOUNDS.computeIfAbsent(f.player, ignored -> new SoundWindow<>()).allow(f.level, f.level.getGameTime())) return;
            volume *= 0.3F;
        }
        // Presentation is downstream of native spawn/durability; it never decides volley success.
        level.playSound(audienceExclusion, x, y, z, sound, source, volume, pitch);
    }

    static final class SoundWindow<L> {
        private final IdentityHashMap<L, Long> ticks = new IdentityHashMap<>();
        boolean allow(L level, long tick) {
            Long previous = ticks.put(level, tick);
            return previous == null || previous.longValue() != tick;
        }
        void forget(L level) { ticks.remove(level); }
        int size() { return ticks.size(); }
    }
    @SubscribeEvent public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { SOUNDS.remove(event.getEntity()); }
    @SubscribeEvent public static void onClone(PlayerEvent.Clone event) { SOUNDS.remove(event.getOriginal()); }
    @SubscribeEvent public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            SOUNDS.values().forEach(window -> window.forget(level));
            SOUNDS.values().removeIf(window -> window.size() == 0);
        }
    }
    @SubscribeEvent public static void onServerStopped(ServerStoppedEvent event) { SOUNDS.clear(); CURRENT.remove(); }
}
