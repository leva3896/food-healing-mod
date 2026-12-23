package com.leva.foodhealing;

import com.leva.foodhealing.capability.*;
import com.leva.foodhealing.compat.turrets.TurretAuthority;
import com.leva.foodhealing.guard.GuardSuccess;
import com.leva.foodhealing.guard.GuardWindow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = "foodhealing")
public final class CombatStats {
    private static final WeakHashMap<ServerPlayer, Set<Mob>> PURSUERS = new WeakHashMap<>();
    private CombatStats() {}

    public static long level(IShokugiData data, String path) {
        return data.getBaseStatPoints("foodhealing:" + path);
    }

    public static long deadline(long tick, int duration) {
        return tick > Long.MAX_VALUE - duration ? Long.MAX_VALUE : tick + duration;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void target(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getNewTarget() instanceof ServerPlayer target) {
            PURSUERS.computeIfAbsent(target, ignored -> Collections.newSetFromMap(new WeakHashMap<>())).add(mob);
        }
    }

    public static boolean challenged(ServerPlayer player, IShokugiData data) {
        if (level(data, "challenger") == 0) return false;
        var mobs = PURSUERS.get(player);
        if (mobs == null) return false;
        mobs.removeIf(mob -> !mob.isAlive() || mob.level() != player.level() || mob.getTarget() != player);
        return !mobs.isEmpty();
    }

    public static double challengerChance(ServerPlayer player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .filter(data -> challenged(player, data))
                .map(data -> level(data, "challenger") * (level(data, "steadfast_stance") > 0 ? 10.0 : 1.0))
                .orElse(0.0);
    }

    public static double remaining(long level) {
        if (level <= 99) return (100 - Math.max(0L, level)) * .01;
        long extra = level - 99;
        long decade = extra / 9;
        if (decade > 305) return Double.MIN_NORMAL;
        return Math.max(Double.MIN_NORMAL, (10 - extra % 9) * Math.pow(10.0, -3 - decade));
    }

    public static float reduce(float damage, float health, long level) {
        if (!(damage > 0) || level <= 0) return damage;
        // A positive float can still round away when subtracted from the victim's current HP.
        float step = health - Math.nextDown(health);
        return Math.min(damage, Math.max(step, FoodHealingBaseStats.multiplyPositiveDamage(damage, remaining(level))));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void outgoing(LivingHurtEvent event) {
        if (com.leva.foodhealing.guard.AdvancedDefense.reflected(event.getSource()) || event.getEntity().level().isClientSide || DamageEventHandler.isPursuitDamageTransaction()) return;
        ServerPlayer attacker = event.getSource().getEntity() instanceof ServerPlayer p ? p
                : TurretAuthority.criticalPlayer(event.getEntity(), event.getSource());
        if (attacker == null) return;
        attacker.getCapability(ShokugiProvider.SHOKUGI_CAPA).filter(FoodHealingSkills::advancedUnlocked).ifPresent(data -> {
            long stance = level(data, "steadfast_stance");
            double factor = 1 + 2.0 * stance;
            if (data.guardUntil() > attacker.level().getGameTime())
                factor *= 1 + level(data, "offensive_guard") * (stance > 0 ? .25 : .05);
            if (data.guardCount() == 6)
                factor *= 1 + level(data, "latent_guard") * (stance > 0 ? .5 : .1);
            if (challenged(attacker, data))
                factor *= 1 + level(data, "challenger") * (stance > 0 ? .5 : .1);
            if (attacker.getHealth() < attacker.getMaxHealth())
                factor *= 1 + level(data, "resentment") * .01;
            factor *= 1 + level(data, "power_pledge") * .30;
            factor *= 1 + AdvancedFoodCombat.peakLevel(data, attacker.getHealth(), attacker.getMaxHealth());
            var source = event.getSource();
            // Non-player attribution above has already verified the native turret bullet and its owner.
            if (source.getEntity() != attacker || source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile
                    && projectile.getOwner() == attacker)
                factor *= 1 + .20 * FoodHealingSkills.getEnabledLevel(data, FoodHealingSkillIds.SHOT_BOOST);
            if (factor != 1) event.setAmount(FoodHealingBaseStats.multiplyPositiveDamage(event.getAmount(), factor));
        });
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void heal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
                if (level(data, "power_pledge") > 0 && event.getAmount() > 0)
                    event.setAmount(Math.min(event.getAmount(), Math.max(0, player.getMaxHealth() * .8f - player.getHealth())));
            });
    }

    @SubscribeEvent
    public static void guarded(GuardSuccess event) {
        var player = event.player;
        player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
            RushCombat.advance(player, data, 1);
            boolean just = event.result == GuardWindow.Result.JUST;
            boolean changed = false;
            if (just && level(data, "offensive_guard") > 0) {
                data.setGuardUntil(deadline(player.level().getGameTime(), level(data, "steadfast_stance") > 0 ? 3600 : 1200));
                changed = true;
            }
            long latent = level(data, "latent_guard");
            if (latent > 0) {
                if (data.guardCount() < 6) {
                    data.setGuardCount(data.guardCount() + 1);
                    changed = true;
                } else if (just) {
                    Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
                    var inventory = player.getInventory();
                    int repair = latent > Integer.MAX_VALUE / 10L ? Integer.MAX_VALUE : (int)(latent * 10);
                    for (int i = 0; i < inventory.getContainerSize(); i++) {
                        ItemStack stack = inventory.getItem(i);
                        if (seen.add(stack) && stack.isDamageableItem() && stack.isDamaged())
                            stack.setDamageValue(Math.max(0, stack.getDamageValue() - repair));
                    }
                }
            }
            if (changed) CapabilityEvents.syncToClient(player);
        });
    }

    // Native melee and Punch apply an additional impulse after hurt has returned.
    private record Contact(int attacker, long tick, Vec3 initialVelocity) {}
    private static final WeakHashMap<ServerPlayer, Contact> CONTACTS = new WeakHashMap<>();

    public static void afterImpulse(net.minecraft.world.entity.Entity attacker, net.minecraft.world.entity.LivingEntity victim) {
        if (!(victim instanceof ServerPlayer player) || attacker == null) return;
        Contact contact = CONTACTS.remove(player);
        if (contact == null || contact.attacker != attacker.getId() || contact.tick != player.level().getGameTime()) return;
        if (player.getDeltaMovement().subtract(contact.initialVelocity).horizontalDistanceSqr() >= .25)
            player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> clearGauge(player, data));
    }

    private static void clearGauge(ServerPlayer player, IShokugiData data) {
        if (data.guardCount() == 0) return;
        data.setGuardCount(0);
        CapabilityEvents.syncToClient(player);
    }

    public static Impact beforeImpact(ServerPlayer player) {
        CONTACTS.remove(player);
        var data = player.getCapability(ShokugiProvider.SHOKUGI_CAPA).orElse(null);
        return data == null || data.guardCount() == 0 ? null :
                new Impact(data, player.getHealth(), player.getAbsorptionAmount(), player.getDeltaMovement());
    }

    public record Impact(IShokugiData data, float health, float absorption, Vec3 velocity) {
        public void finish(ServerPlayer player, DamageSource source) {
            double lost = Math.max(0, (double)health - player.getHealth()) +
                    Math.max(0, (double)absorption - player.getAbsorptionAmount());
            if (!(lost > 0)) return;
            boolean fall = source.is(DamageTypeTags.IS_FALL) && lost >= 10;
            boolean knocked = source.getDirectEntity() != null &&
                    player.getDeltaMovement().subtract(velocity).horizontalDistanceSqr() >= .25;
            if (fall || knocked) clearGauge(player, data);
            else if (source.getDirectEntity() != null && data.guardCount() > 0)
                CONTACTS.put(player, new Contact(source.getDirectEntity().getId(), player.level().getGameTime(), velocity));
        }
    }
}
