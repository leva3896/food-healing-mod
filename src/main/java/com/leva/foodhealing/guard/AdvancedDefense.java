package com.leva.foodhealing.guard;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingBaseStats;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.weakpoint.GunContact;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="foodhealing")
public final class AdvancedDefense {
    private static final ThreadLocal<DamageSource> reflection = new ThreadLocal<>();

    private AdvancedDefense() {}
    public static boolean performance(Player p) {
        return AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.GUARD_PERFORMANCE);
    }
    public static boolean needsScope(ServerPlayer p) {
        return AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.AUTO_GUARD)
                || AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.HEROIC_PROTECTION);
    }
    private static boolean usable(ServerPlayer p, ItemStack stack) {
        return stack.canPerformAction(ToolActions.SHIELD_BLOCK) && !p.getCooldowns().isOnCooldown(stack.getItem());
    }
    public static boolean additionalBlock(ServerPlayer p, DamageSource source) {
        var impact = GuardImpact.forHit(p, source);
        if (impact == null || !p.isAlive() || source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return false;
        InteractionHand autoHand = null;
        if (!(p.isBlocking() && usable(p, p.getUseItem()))) {
            if (!AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.AUTO_GUARD)) return false;
            for (InteractionHand hand : InteractionHand.values()) {
                if (usable(p, p.getItemInHand(hand))) { autoHand = hand; break; }
            }
            if (autoHand == null) return false;
        }
        Vec3 position = SpecialContact.blockPosition(p, source);
        if (position == null) return false;
        if ((SpecialContact.needsGuardUp(p, source) || source.is(DamageTypeTags.BYPASSES_SHIELD) || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0)
                && !AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.GUARD_UP)) return false;
        if (!performance(p)) {
            Vec3 toward = position.subtract(p.position()).multiply(1,0,1);
            if (!(toward.dot(p.getViewVector(1)) > 0)) return false;
        }
        impact.automaticHand = autoHand;
        return true;
    }
    public static ItemStack equipped(ServerPlayer p, ItemStack fallback) {
        var hit = GuardImpact.forPlayer(p);
        return hit != null && hit.automaticHand != null ? p.getItemInHand(hit.automaticHand) : fallback;
    }
    // A Huge Beam uses Float.MAX_VALUE. Native 1 + floor(damage) overflows, and a raw
    // billion-point Unbreaking roll would stall the server. Bound this exceptional operand only.
    public static float durabilityInput(ServerPlayer p, float damage) {
        if (!(damage >= 64f)) return damage;
        var stack = equipped(p, p.getUseItem());
        int unbreaking = stack.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
        double budget = Math.min(1_000_000d, Math.max(64d, stack.getMaxDamage()) * (1d + unbreaking) * 8);
        return (float)Math.min(damage, budget);
    }
    public static boolean wear(ServerPlayer p, float damage) {
        var hit = GuardImpact.forPlayer(p);
        if (hit == null || hit.automaticHand == null) return false;
        wearHeld(p, hit.automaticHand, damage);
        return true;
    }
    public static void wearHeld(ServerPlayer p, InteractionHand hand, float damage) {
        var shield = p.getItemInHand(hand);
        boolean inUse = p.isUsingItem() && p.getUseItem() == shield;
        p.awardStat(Stats.ITEM_USED.get(shield.getItem()));
        if (damage >= 3) {
            ItemStack previous = shield.copy();
            shield.hurtAndBreak(1 + Mth.floor(durabilityInput(p, damage)), p, owner -> owner.broadcastBreakEvent(hand));
            if (shield.isEmpty()) {
                net.minecraftforge.event.ForgeEventFactory.onPlayerDestroyItem(p, previous, hand);
                if (inUse) p.stopUsingItem();
                p.playSound(net.minecraft.sounds.SoundEvents.SHIELD_BREAK, .8f, .8f + p.level().random.nextFloat() * .4f);
            }
        }
    }
    public static boolean disable(ServerPlayer p) {
        var hit = GuardImpact.forPlayer(p);
        if (hit == null || hit.automaticHand == null) return false;
        var shield = p.getItemInHand(hit.automaticHand);
        if (!shield.isEmpty()) {
            p.getCooldowns().addCooldown(shield.getItem(), 100);
            p.level().broadcastEntityEvent(p, (byte)30);
        }
        return true;
    }
    /** The fully charged ray writes HP directly after confirming line of sight. */
    public static float chargedLaser(Player victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer p) || !(amount > 0) || !Float.isFinite(amount)
                || !(source.getEntity() instanceof LivingEntity owner) || owner == p || owner.level() != p.level()) return amount;
        if (com.leva.foodhealing.dodge.ServerDodge.immune(p)) return 0;
        try (var impact = GuardImpact.enter(p, source, false)) {
            if (AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.GUARD_UP) && additionalBlock(p, source)) {
                var event = net.minecraftforge.common.ForgeHooks.onShieldBlock(p, source, amount);
                if (!event.isCanceled() && event.getBlockedDamage() > 0) {
                    ShieldGuard.resolve(event);
                    if (event.shieldTakesDamage())
                        wearHeld(p, impact.automaticHand != null ? impact.automaticHand : p.getUsedItemHand(), amount);
                    return Math.max(0, amount - event.getBlockedDamage());
                }
            }
            return heroic(p, source, amount, amount, 0, 0) ? 0 : amount;
        }
    }

    /** Resolve a real provider operand after its attack eligibility checks. */
    public static float blockSpecial(ServerPlayer player, DamageSource source, float amount) {
        if (!(amount > 0) || !Float.isFinite(amount) || !AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.GUARD_UP))
            return amount;
        try (var impact = GuardImpact.enter(player, source, false)) {
            if (!additionalBlock(player, source)) return amount;
            var event = net.minecraftforge.common.ForgeHooks.onShieldBlock(player, source, amount);
            if (event.isCanceled() || !(event.getBlockedDamage() > 0)) return amount;
            ShieldGuard.resolve(event);
            if (event.shieldTakesDamage())
                wearHeld(player, impact.automaticHand != null ? impact.automaticHand : player.getUsedItemHand(), event.getBlockedDamage());
            return Math.max(0, amount - event.getBlockedDamage());
        }
    }

    public static boolean withinThreshold(double damage, float maxHealth) {
        return damage > 0 && Double.isFinite(damage) && damage <= .4d * maxHealth;
    }
    static boolean heroic(ServerPlayer p, DamageSource source, float modified, float component, int immunity, float previous) {
        if (!(source.getEntity() instanceof Mob || source.getEntity() instanceof Player)
                || !AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.HEROIC_PROTECTION) || !(component > 0)) return false;
        double total = GunContact.logicalDamage(p, source, component, modified);
        // Native cooldown damage is the excess over the previous hit. Compare the full contact.
        if (immunity > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) total *= 1 + previous / (double)component;
        return withinThreshold(total, p.getMaxHealth());
    }
    public static boolean reflected(DamageSource source) { return reflection.get() == source; }

    @SubscribeEvent
    public static void guarded(GuardSuccess event) {
        var p = event.player;
        SpecialContact.guarded(event);
        MeleeEffectContact.guarded(event);
        if (event.result == GuardWindow.Result.JUST && AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.HEALING_SHIELD))
            p.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data ->
                    p.heal((float)Math.min(Float.MAX_VALUE, 50 * FoodHealingBaseStats.recoveryMultiplier(data))));
        if (!AdvancedFoodCombat.enabled(p, FoodHealingSkillIds.REFLECTION)) return;
        Entity owner = SpecialContact.owner(p, event.source);
        if (owner == null) owner = event.source.getEntity();
        if (!(owner instanceof LivingEntity attacker) || attacker == p || !attacker.isAlive() || attacker.level() != p.level()) return;
        DamageSource reflected = SpecialContact.returnSource(p, event.source);
        DamageSource parent = reflection.get();
        reflection.set(reflected);
        try {
            // Honor the attacker's existing immunity on entry. Do not let the reflected
            // contact replace the previous-hit threshold for the next real attack.
            var hurtState = (com.leva.foodhealing.mixin.RushHurtAccess)attacker;
            int immunity = attacker.invulnerableTime;
            float previousHit = hurtState.foodhealing$getLastHurt();
            try {
                attacker.hurt(reflected, event.blockedDamage);
            } finally {
                attacker.invulnerableTime = immunity;
                hurtState.foodhealing$setLastHurt(previousHit);
            }
            if (event.source.getDirectEntity() instanceof Arrow arrow && arrow.getOwner() == attacker) {
                var data = arrow.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                for (var effect : PotionUtils.getPotion(data).getEffects())
                    returnEffect(attacker, p, effect, Math.max(1, effect.getDuration() / 8));
                for (var effect : PotionUtils.getCustomEffects(data)) returnEffect(attacker, p, effect, effect.getDuration());
            }
        } finally {
            if (parent == null) reflection.remove(); else reflection.set(parent);
        }
    }
    private static void returnEffect(LivingEntity target, ServerPlayer source, MobEffectInstance effect, int duration) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL)
            target.addEffect(new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier(),
                    effect.isAmbient(), effect.isVisible(), effect.showIcon()), source);
    }
}
