package com.leva.foodhealing.compat.draconicevolution;

/** Replaces only a native comparison operand, never damage, health or boss state. */
public final class ChaosGuardianCap {
    private ChaosGuardianCap() { }

    public static float limit(float original, float currentDamage, boolean qualified) {
        return qualified && (original == 100.0F || original == 500.0F)
                && Float.isFinite(currentDamage) && currentDamage > original
                && currentDamage < Float.MAX_VALUE ? currentDamage : original;
    }
}
