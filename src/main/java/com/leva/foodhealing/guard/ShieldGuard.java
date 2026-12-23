package com.leva.foodhealing.guard;

import com.leva.foodhealing.FoodHealingMod;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID)
public final class ShieldGuard {
    private static final Map<ServerPlayer, Use> uses = new WeakHashMap<>();
    private record Use(InteractionHand hand, ItemStack stack, GuardWindow window) {}
    private static final int CUE_INTERVAL = 3;
    private static final Map<ServerPlayer, Long> lastCue = new WeakHashMap<>();

    public static void raised(ServerPlayer p) {
        stopped(p);
        ItemStack shield = p.getUseItem();
        if (shield.canPerformAction(ToolActions.SHIELD_BLOCK) && !p.getCooldowns().isOnCooldown(shield.getItem()))
            uses.put(p, new Use(p.getUsedItemHand(), shield, new GuardWindow(p.level().getGameTime())));
    }
    public static void stopped(ServerPlayer p) { uses.remove(p); }

    private static boolean sameUse(ServerPlayer p, Use use) {
        return p.isAlive() && p.isUsingItem() && p.getUsedItemHand() == use.hand
                && p.getUseItem() == use.stack && p.getItemInHand(use.hand) == use.stack
                && !p.getCooldowns().isOnCooldown(use.stack.getItem());
    }

    public static void resolve(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled()
                || !(event.getBlockedDamage() > 0)) return;
        Use use = uses.get(p);
        GuardWindow.Result result = GuardWindow.Result.NORMAL;
        var impact = GuardImpact.forHit(p, event.getDamageSource());
        boolean performance = AdvancedDefense.performance(p);
        if (impact != null && impact.automaticHand != null) {
            if (performance) result = GuardWindow.Result.JUST;
        } else if (use != null) {
            if (sameUse(p, use)) result = use.window.blocked(p.level().getGameTime(), performance ? 20 : GuardWindow.BASE_TICKS);
            else stopped(p);
        }
        boolean steady = performance || result == GuardWindow.Result.JUST;
        if (impact != null) impact.blocked(steady);
        if (steady) event.setBlockedDamage(event.getOriginalBlockedDamage());
        if (result == GuardWindow.Result.JUST) {
            event.setShieldTakesDamage(false);
            GuardImpact.just(p, event.getDamageSource());
            cue(p);
        }
        if (event.shieldTakesDamage()) {
            var hand = impact != null && impact.automaticHand != null ? impact.automaticHand : p.getUsedItemHand();
            if (GuardSequence.deferWear(p, event.getDamageSource(), hand, event.getBlockedDamage())
                    || com.leva.foodhealing.weakpoint.GunContact.deferWear(p, event.getDamageSource(), hand, event.getOriginalBlockedDamage()))
                event.setShieldTakesDamage(false);
        }
        if (!com.leva.foodhealing.DamageEventHandler.isPursuitDamageTransaction()
                && !AdvancedDefense.reflected(event.getDamageSource())) {
            var success = new GuardSuccess(p, event.getDamageSource(), result, event.getBlockedDamage());
            if (!GuardSequence.collect(success) && !com.leva.foodhealing.weakpoint.GunContact.collect(success)) MinecraftForge.EVENT_BUS.post(success);
        }
    }

    private static void cue(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long previous = lastCue.get(p);
        if (previous != null && now >= previous && now - previous < CUE_INTERVAL) return;
        lastCue.put(p, now);
        Vec3 look = p.getLookAngle();
        Vec3 at = p.getEyePosition().add(look.scale(.62)).add(0, -.32, 0);
        p.serverLevel().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .8f, 1.65f);
        p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, .14, .10, .09, .045);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
            Use use = uses.get(p);
            if (use != null && !sameUse(p, use)) stopped(p);
        }
    }
    private static void reset(ServerPlayer p) { stopped(p); lastCue.remove(p); }
    @SubscribeEvent public static void death(LivingDeathEvent e) { if (e.getEntity() instanceof ServerPlayer p) reset(p); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) reset(p); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) reset(p); }
}

