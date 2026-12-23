package com.leva.foodhealing.compat;

import com.leva.foodhealing.BreakRealm;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.InvaderServerConfig;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.compat.l2hostility.InvaderL2Scale;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.registries.ForgeRegistries;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/** Exact-artifact, server-owned native transaction. No optional classes or replay operations. */
public final class InvaderBreakRealmAdapter {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();
    private static final Logger LOGGER = LogUtils.getLogger();
    // Server-thread only, weak keys: diagnostics neither mutate the entity nor retain unloaded entities.
    private static final Set<LivingEntity> WARNED = Collections.newSetFromMap(new WeakHashMap<>());
    private InvaderBreakRealmAdapter() { }

    public static boolean exact(Entity target) {
        return target.getClass().getName().equals("io.github.kosianodangoo.trialmonolith.common.entity.invadermonolith.InvaderMonolithEntity")
                && InvaderArtifactGate.trial()
                && "the_trial_monolith:invader_monolith".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(target.getType())));
    }
    private static boolean server(LivingEntity target) {
        return !target.level().isClientSide() && target.getServer() != null && target.getServer().isSameThread();
    }
    /** Null means absent OR malformed. Callers must test presence before initializing. */
    public static InvaderLedger ledger(LivingEntity target) {
        var data = target.getPersistentData();
        return data.contains(InvaderLedger.KEY, Tag.TAG_COMPOUND)
                ? InvaderLedger.read(data.getCompound(InvaderLedger.KEY), target.getUUID()) : null;
    }
    private static boolean available(LivingEntity target) {
        if (!target.getPersistentData().contains(InvaderLedger.KEY)) return true;
        var value = ledger(target);
        if (value == null) diagnostic(target, "malformed or unsupported saved ledger; retained unchanged");
        return value != null && value.state() == InvaderLedger.State.ACTIVE;
    }
    private static void diagnostic(LivingEntity target, String reason) {
        if (WARNED.add(target)) LOGGER.warn("[FoodHealing] Invader Break Realm refused for {}: {}", target.getUUID(), reason);
    }
    private static Frame frame(LivingEntity target) {
        Frame f = CURRENT.get();
        return f != null && f.target == target ? f : null;
    }
    public static boolean scope(LivingEntity target, DamageSource source) {
        Frame f = frame(target);
        return f != null && f.source == source && server(target);
    }
    public static boolean hurt(LivingEntity target, DamageSource source, float amount, BooleanSupplier original) {
        if (!exact(target) || !server(target) || !Float.isFinite(amount) || amount < 0 || amount == Float.MAX_VALUE
                || !available(target) || !BreakRealm.eligible(target, source)) return false;
        Frame previous = CURRENT.get();
        // Native Pursuit reuses its DamageSource for distinct nested hits before capture.
        // Each invocation gets a frame; an already captured write permission cannot reenter.
        for (Frame f = previous; f != null; f = f.previous)
            if (f.target == target && f.captured) return false;
        Frame f = new Frame(target, source, previous);
        CURRENT.set(f);
        try { return original.getAsBoolean(); }
        finally { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); }
    }
    public static void body(LivingEntity target, DamageSource source, Runnable original) {
        Frame f = frame(target);
        if (!scope(target, source) || f.bodyEntered) return;
        f.bodyEntered = true;
        f.bodyActive = true;
        try { original.run(); } finally { f.bodyActive = false; }
    }
    /** The unchanged operand passed to native CombatTracker.recordDamage after absorption. */
    public static void postAbsorption(LivingEntity target, DamageSource source, float amount) {
        Frame f = frame(target);
        if (!scope(target, source) || !f.bodyActive || f.captured) return;
        f.captured = true;
        f.amount = amount;
        if (!Float.isFinite(amount) || amount <= 0 || amount == Float.MAX_VALUE || !available(target)) return;
        if (!target.getPersistentData().contains(InvaderLedger.KEY)) {
            var scale = InvaderL2Scale.read(target);
            if (scale != null) f.initial = InvaderLedger.create(target.getUUID(), InvaderServerConfig.base(), scale.identity(), scale.scale());
            if (f.initial == null) diagnostic(target, "invalid applied L2 level modifier or non-finite capacity; no ledger initialized");
        }
    }
    /** Consumes only the native HP-write callsite; never intercepts arbitrary setHealth calls. */
    public static boolean writeHealth(LivingEntity target, DamageSource source) {
        Frame f = frame(target);
        if (!scope(target, source) || !f.bodyActive) return false;
        if (f.written) return true;
        f.written = true;
        if (!f.captured || !Float.isFinite(f.amount) || f.amount <= 0 || f.amount == Float.MAX_VALUE) return true;
        InvaderLedger value = target.getPersistentData().contains(InvaderLedger.KEY) ? ledger(target) : f.initial;
        if (value == null || value.state() != InvaderLedger.State.ACTIVE) return true;
        InvaderLedger next = value.debit(f.amount, BreakRealm.attacker(target, f.source).getUUID());
        if (next == null || !next.valid()) { diagnostic(target, "invalid compensated debit; ledger retained unchanged"); return true; }
        target.getPersistentData().put(InvaderLedger.KEY, next.save());
        f.reserved = next.state() == InvaderLedger.State.RESERVED;
        return true;
    }
    public static boolean virtual(LivingEntity target) { return frame(target) != null && server(target); }
    /** Local reads only. No native getter, attribute, HP or Soul state is changed. */
    public static float health(LivingEntity target) {
        Frame f = frame(target);
        var value = ledger(target);
        if (value == null && f != null) value = f.initial;
        return value == null ? Float.MAX_VALUE : (float) Math.min(Float.MAX_VALUE, value.remaining());
    }
    public static boolean reservedHere(LivingEntity target) {
        Frame f = frame(target);
        return f != null && f.reserved && server(target);
    }
    public static boolean accepted(LivingEntity target) {
        if (!exact(target) || !server(target)) return false;
        var value = ledger(target);
        return value != null && value.state() == InvaderLedger.State.ACCEPTED;
    }
    public static boolean terminal(LivingEntity target) {
        if (!exact(target) || !server(target)) return false;
        var value = ledger(target);
        return value != null && value.state() != InvaderLedger.State.ACTIVE;
    }
    /** Only native hurt's lethal branch can attempt death, with its unchanged source. */
    public static boolean beginDeath(LivingEntity target, DamageSource source) {
        if (!scope(target, source) || !reservedHere(target)) return false;
        var value = ledger(target);
        if (value == null || value.state() != InvaderLedger.State.RESERVED || value.attempted()) return false;
        target.getPersistentData().put(InvaderLedger.KEY, value.attempt().save());
        return true;
    }
    public static boolean deathScope(LivingEntity target, DamageSource source) {
        if (!scope(target, source) || !reservedHere(target)) return false;
        var value = ledger(target);
        return value != null && value.state() == InvaderLedger.State.RESERVED && value.attempted();
    }
    /** Observes the final Forge cancellation; never changes it or retries a veto. */
    public static void deathResult(LivingEntity target, DamageSource source, boolean canceled) {
        if (deathScope(target, source)) target.getPersistentData().put(InvaderLedger.KEY, ledger(target).deathResult(canceled).save());
    }
    public static boolean deathRead(LivingEntity target) {
        var value = ledger(target);
        return accepted(target) || (reservedHere(target) && value != null && value.state() == InvaderLedger.State.RESERVED && value.attempted());
    }
    /** Preliminary candidate permission; native hurt repeats source and canonical authority validation. */
    public static boolean arrow(AbstractArrow arrow, Entity target) {
        if (!(target instanceof LivingEntity living) || !exact(target) || !server(living) || !available(living)
                || target.level() != arrow.level() || target.isRemoved() || !(arrow.getOwner() instanceof ServerPlayer player)
                || player.level() != target.level() || player.isRemoved()) return false;
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> FoodHealingSkills.isCanonicalSkillEnabled(data, FoodHealingSkillIds.BREAK_REALM_MASTERY)).orElse(false);
    }
    public static int depth() {
        int depth = 0;
        for (Frame f = CURRENT.get(); f != null; f = f.previous) depth++;
        return depth;
    }
    private static final class Frame {
        final LivingEntity target;
        final DamageSource source;
        final Frame previous;
        boolean bodyEntered, bodyActive, captured, written, reserved;
        float amount;
        InvaderLedger initial;
        Frame(LivingEntity target, DamageSource source, Frame previous) {
            this.target = target; this.source = source; this.previous = previous;
        }
    }
}
