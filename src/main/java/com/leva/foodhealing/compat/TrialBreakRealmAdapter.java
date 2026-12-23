package com.leva.foodhealing.compat;

import com.leva.foodhealing.BreakRealm;
import io.github.kosianodangoo.trialmonolith.common.entity.trialmonolith.TrialMonolithEntity;
import io.github.kosianodangoo.trialmonolith.common.init.TrialMonolithEntities;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Exact 1.4.9 adapter, loaded exclusively by its optional Mixin plugin. */
public final class TrialBreakRealmAdapter {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();

    private TrialBreakRealmAdapter() { }

    private static boolean matches(LivingEntity target) {
        return target.getClass() == TrialMonolithEntity.class
                && target.getType() == TrialMonolithEntities.TRIAL_MONOLITH.get();
    }

    /** The inherited native actuallyHurt runs once; every nested transaction masks its parent. */
    public static BreakRealm.Result damage(LivingEntity target, DamageSource source, Runnable original) {
        Frame previous = CURRENT.get();
        BreakRealm.Result result = !matches(target) ? BreakRealm.Result.UNSUPPORTED
                : !BreakRealm.eligible(target, source) ? BreakRealm.Result.INELIGIBLE : BreakRealm.Result.NATIVE;
        for (Frame f = previous; f != null; f = f.previous) {
            // Native Pursuit can create distinct hits during Forge callbacks, before a write
            // permission exists. Only reentry into an already permitted write is recursive.
            if (f.target == target && f.writing) result = BreakRealm.Result.RECURSION_BLOCKED;
        }
        Frame frame = new Frame(target, source, previous, result);
        CURRENT.set(frame);
        try {
            original.run();
            return frame.result;
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    /** Observe the final native tracker operand, after event processing and absorption. */
    public static void finalDamage(LivingEntity target, DamageSource source, float amount) {
        Frame f = CURRENT.get();
        if (f != null && f.target == target && f.source == source) {
            f.finalAmount = amount;
            f.captured = true;
        }
    }

    /** Delegates the native write unchanged; only this exact invocation can authorize the cap. */
    public static void writeHealth(LivingEntity target, DamageSource source, float requested) {
        Frame f = CURRENT.get();
        if (f == null || f.target != target || f.source != source || !f.captured || f.writing) {
            target.setHealth(requested);
            return;
        }
        f.requested = requested;
        f.writing = true;
        try {
            target.setHealth(requested);
        } finally {
            f.writing = false;
        }
    }

    /** Called only at Trial's single Math.max(capFloor, requestedHealth) operand. */
    public static boolean consume(LivingEntity target, float requested) {
        Frame f = CURRENT.get();
        if (f == null || f.target != target || !f.writing || f.result != BreakRealm.Result.NATIVE
                || !Float.isFinite(f.finalAmount) || f.finalAmount <= 0 || !Float.isFinite(requested)
                || Float.compare(f.requested, requested) != 0 || !BreakRealm.eligible(target, f.source)) return false;
        f.result = BreakRealm.Result.BYPASSED;
        return true;
    }

    public static int depth() {
        int count = 0;
        for (Frame f = CURRENT.get(); f != null; f = f.previous) count++;
        return count;
    }

    private static final class Frame {
        final LivingEntity target;
        final DamageSource source;
        final Frame previous;
        BreakRealm.Result result;
        float finalAmount, requested;
        boolean captured, writing;

        Frame(LivingEntity target, DamageSource source, Frame previous, BreakRealm.Result result) {
            this.target = target;
            this.source = source;
            this.previous = previous;
            this.result = result;
        }
    }
}
