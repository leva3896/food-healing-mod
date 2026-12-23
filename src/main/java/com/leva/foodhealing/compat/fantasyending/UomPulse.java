package com.leva.foodhealing.compat.fantasyending;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.guard.AdvancedDefense;
import com.leva.foodhealing.guard.GuardSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** Per-iteration state. Only the exact native helper invocation can spend its guard decision. */
public final class UomPulse {
    private record Call(Object helper, DamageSource source, UomPulse pulse) {}
    private static final ThreadLocal<Call> current = new ThreadLocal<>();
    private final ServerPlayer target;
    private final LivingEntity caster;
    private final DamageSource deltaSource;
    private MobEffectInstance pending;
    private boolean defended;
    private boolean leaked;
    private boolean stoppedCall;

    public UomPulse(ServerPlayer target, LivingEntity caster, DamageSource deltaSource, MobEffectInstance effect) {
        this.target = target;
        this.caster = caster;
        this.deltaSource = deltaSource;
        this.pending = effect;
    }

    private float residual(DamageSource source, float input) {
        float left = GuardSequence.hit(target, source, () -> AdvancedDefense.blockSpecial(target, source, input));
        if (left < input) defended = true;
        if (left != 0 || !Float.isFinite(input)) {
            leaked = true;
            if (pending != null) target.addEffect(pending);
            pending = null;
        }
        return left;
    }

    public float delta(float signed) {
        if (!(signed < 0) || !Float.isFinite(signed)) {
            leaked = true;
            if (pending != null) target.addEffect(pending);
            pending = null;
            return signed;
        }
        return -residual(deltaSource, -signed);
    }

    public void numeric(Object helper, DamageSource source, Runnable original) {
        var previous = current.get();
        stoppedCall = false;
        current.set(new Call(helper, source, this));
        try { original.run(); }
        finally { if (previous == null) current.remove(); else current.set(previous); }
    }

    public static float confirmed(Object helper, DamageSource source, float input) {
        var call = current.get();
        if (call == null || call.helper != helper || call.source != source) return input;
        float left = call.pulse.residual(source, input);
        call.pulse.stoppedCall = left == 0 && input > 0;
        return left;
    }

    public static boolean matches(Object helper, DamageSource source) {
        var call = current.get();
        return call != null && call.helper == helper && call.source == source;
    }

    public static boolean blockedCall(Object helper, DamageSource source) {
        var call = current.get();
        return matches(helper, source) && call.pulse.stoppedCall;
    }

    public boolean protectedReaction() { return defended && !leaked; }

    public void finish() {
        if (pending == null) return;
        if (!protectedReaction()) target.addEffect(pending);
        else if (caster.isAlive() && AdvancedFoodCombat.enabled(target, FoodHealingSkillIds.REFLECTION))
            caster.addEffect(new MobEffectInstance(pending), target);
        pending = null;
    }
}
