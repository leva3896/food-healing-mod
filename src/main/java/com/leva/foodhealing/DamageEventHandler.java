package com.leva.foodhealing;

import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.critical.CriticalCombat;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.compat.LegacyProjectileCompat;
import com.leva.foodhealing.compat.SuperbWarfareCompat;
import com.leva.foodhealing.compat.TaczAmmoCompatibility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class DamageEventHandler {
    private static final ThreadLocal<Boolean> IS_PURSUIT = ThreadLocal.withInitial(() -> false);

    private record TerminalOwner(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {}
    private static final ThreadLocal<TerminalOwner> OUTER_TERMINAL = new ThreadLocal<>();

    public static boolean outerFinishesDeath(LivingEntity victim, net.minecraft.world.damagesource.DamageSource source) {
        var owner = OUTER_TERMINAL.get();
        return owner != null && owner.victim == victim && owner.source == source && victim.isDeadOrDying();
    }

    private DamageEventHandler() {
    }

    /** Read-only transaction identity for the exact optional UOM bridge. */
    public static boolean isPursuitDamageTransaction() { return IS_PURSUIT.get(); }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingHurt(LivingHurtEvent event) {
        if (com.leva.foodhealing.guard.AdvancedDefense.reflected(event.getSource()) || event.getEntity().level().isClientSide() || IS_PURSUIT.get()) {
            return;
        }
        if (!Float.isFinite(event.getAmount())) {
            CriticalCombat.allowLink(event.getEntity(), event.getSource(), event.getAmount());
        }
        if (!(event.getSource().getEntity() instanceof Player player)) {
            if (event.getAmount()>0 && com.leva.foodhealing.combat.ProjectileAttribution.empowered(
                    event.getEntity(), event.getSource())) {
                event.setAmount(FoodHealingBaseStats.multiplyPositiveDamage(event.getAmount(),SkillTuning.SUPREMACY_DAMAGE));
            }
            return;
        }

        player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
            float input = event.getAmount();
            // Restore the audited old local order for the newly connected v3 gunfire route.
            // Pending legacy remains on its existing branch below, never both branches.
            if (!data.isLegacyMigrationPending() && SuperbWarfareCompat.isSupportedGunfire(event.getSource())) {
                input = FoodHealingBaseStats.multiplyPositiveDamage(
                        input, SuperbWarfareCompat.shokugiMultiplier(data));
            }
            float amount = FoodHealingBaseStats.multiplyPositiveDamage(
                    input, FoodHealingBaseStats.outgoingDamageMultiplier(data));

            var directEntity = event.getSource().getDirectEntity();
            if (LegacyProjectileCompat.isFromOptionalMod(directEntity, "tacz")) {
                amount = FoodHealingBaseStats.multiplyPositiveDamage(
                        amount, FoodHealingBaseStats.taczDamageMultiplier(data));
                int ammoSkillLevel = player instanceof ServerPlayer && TaczAmmoCompatibility.supported()
                        ? TaczAmmoCompatibility.canonicalLevel(data) : 0;
                if (ammoSkillLevel > 0) {
                    amount = FoodHealingBaseStats.multiplyPositiveDamage(
                            amount, 1.0D + ammoSkillLevel * 0.05D);
                }
            }

            // Preserve the existing guarded pending-legacy fallback without widening it.
            if (data.isLegacyMigrationPending()
                    && LegacyProjectileCompat.isFromOptionalMod(directEntity, "superbwarfare")) {
                amount = FoodHealingBaseStats.multiplyPositiveDamage(
                        amount, legacySuperbWarfareMultiplier(data.getLegacyShokugiLevel()));
            }

            amount = FoodHealingBaseStats.multiplyPositiveDamage(
                    amount, HeroicsController.outgoingMultiplier(player, data));
            // Linked attacks reuse the committed amount through IS_PURSUIT above.
            // A cost paid to use an item (e.g. The Needle) may name its own user as the source.
            if (player != event.getEntity() && player.isAlive() && !player.isRemoved()
                    && Supremacy.eligible(data, player.getFoodData().getFoodLevel()))
                amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, SkillTuning.SUPREMACY_DAMAGE);
            event.setAmount(amount);
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        // Sample before the existing player-side damage multipliers. Do not
        // cancel the hit or alter any other mod's absorption, source or totem.
        boolean link = CriticalCombat.allowLink(entity, event.getSource(), event.getAmount());
        if (entity instanceof Player player) {
            player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
                if (FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.ACROBATICS)
                        && event.getSource().is(DamageTypes.FALL)) {
                    event.setCanceled(true);
                    return;
                }
                if (FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.FIRE_RESISTANCE)
                        && event.getSource().is(DamageTypeTags.IS_FIRE)) {
                    event.setCanceled(true);
                    return;
                }

                float amount = event.getAmount();
                if (FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.EXPLOSION_RESISTANCE)
                        && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
                    amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, 0.10D);
                }
                if (FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.FLAME_BLESSING) && player.isOnFire()) {
                    amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, 0.70D);
                }

                amount = FoodHealingBaseStats.multiplyPositiveDamage(
                        amount, FoodHealingBaseStats.normalDamageRemaining(data));
                amount = FoodHealingBaseStats.multiplyPositiveDamage(
                        amount, FoodHealingBaseStats.highDifficultyDamageRemaining(data));
                amount = FoodHealingBaseStats.multiplyPositiveDamage(
                        amount, HeroicsController.damageRemaining(player, data));
                amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, kongoDamageRemaining(player, data, event));
                if (player instanceof ServerPlayer && FoodHealingSkills.isCanonicalSkillEnabled(
                        data, FoodHealingSkillIds.IMMOVABLE_MASTERY)) {
                    amount = FoodHealingBaseStats.multiplyPositiveDamage(amount, 0.50D);
                }
                event.setAmount(amount);
            });
        }

        if (link && !event.isCanceled() && !com.leva.foodhealing.guard.AdvancedDefense.reflected(event.getSource())
                && !IS_PURSUIT.get() && !CriticalCombat.captureRepeatDamage(entity, event.getSource(), event.getAmount())
                && event.getSource().getEntity() instanceof Player attacker) {
            attacker.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
                int hits = FoodHealingSkills.getEnabledLevel(data, FoodHealingSkillIds.PURSUIT);
                if (hits > 0) {
                    repeat(entity, event.getSource(), event.getAmount(), Math.min(9, hits), true);
                }
            });
        }

        if (isRootProtectionActive(entity)) {
            float health = entity.getHealth();
            float damage = event.getAmount();
            if (health - damage <= 1.0F) {
                if (health <= 1.0F) {
                    event.setCanceled(true);
                } else {
                    event.setAmount(health - 1.0F);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (isRootProtectionActive(event.getEntity())) {
            event.setCanceled(true);
            event.getEntity().setHealth(1.0F);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        restoreRootProtectedHealth(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide()) {
            restoreRootProtectedHealth(event.player);
        }
    }

    public static int repeat(LivingEntity target, net.minecraft.world.damagesource.DamageSource source, float pursuitDamage, int hits, boolean inNativeDamage) {
        if (IS_PURSUIT.get() || !(pursuitDamage > 0) || !Float.isFinite(pursuitDamage)) return 0;
        int landed = 0;
        var accessor = (com.leva.foodhealing.mixin.RushHurtAccess)target;
        float previousHurt = accessor.foodhealing$getLastHurt();
        int originalInvulnerableTime = target.invulnerableTime;
        if (inNativeDamage) OUTER_TERMINAL.set(new TerminalOwner(target, source));
        IS_PURSUIT.set(true);
        try {
            for (int i = 0; i < hits && target.isAlive(); i++) {
                if (!CriticalCombat.allowLink(target, source, pursuitDamage)) break;
                target.invulnerableTime = 0;
                float hp = target.getHealth(), absorption = target.getAbsorptionAmount();
                if (target.hurt(source, pursuitDamage) && (target.getHealth() < hp || target.getAbsorptionAmount() < absorption))
                    landed++;
            }
        } finally {
            target.invulnerableTime = originalInvulnerableTime;
            accessor.foodhealing$setLastHurt(previousHurt);
            IS_PURSUIT.remove();
            OUTER_TERMINAL.remove();
        }
        return landed;
    }

    private static double kongoDamageRemaining(Player player, IShokugiData data, LivingDamageEvent event) {
        if (!FoodHealingSkills.isEnabled(data, FoodHealingSkillIds.KONGO)
                || event.getSource().is(DamageTypeTags.BYPASSES_EFFECTS)) {
            return 1.0D;
        }

        var resistance = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (resistance == null) {
            return 0.20D;
        }
        int amplifier = resistance.getAmplifier();
        if (amplifier >= 3) {
            return 1.0D;
        }

        double existingRemaining = 1.0D - (amplifier + 1) * 0.20D;
        return existingRemaining > 0.0D ? 0.20D / existingRemaining : 1.0D;
    }

    private static double legacySuperbWarfareMultiplier(long legacyLevel) {
        double multiplier = 1.0D + (double) legacyLevel;
        return Double.isFinite(multiplier) ? multiplier : Double.MAX_VALUE;
    }

    private static boolean isRootProtectionActive(LivingEntity entity) {
        return entity instanceof ServerPlayer player && RootController.isActive(player);
    }

    private static void restoreRootProtectedHealth(LivingEntity entity) {
        if (isRootProtectionActive(entity) && entity.getHealth() <= 0.0F) {
            entity.setHealth(1.0F);
            if (entity.deathTime > 0) {
                entity.deathTime = 0;
            }
        }
    }
}
