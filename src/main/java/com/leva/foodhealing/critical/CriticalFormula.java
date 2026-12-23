package com.leva.foodhealing.critical;

/** Server-side preview rules. Levels are inputs from skill providers, never persistent here. */
public final class CriticalFormula {
    public record Skills(long eye, long boost, long steadfast, boolean exploit) {
        public static final Skills NONE = new Skills(0, 0, 0, false);
        public Skills {
            if (eye < 0 || boost < 0 || steadfast < 0) throw new IllegalArgumentException("Negative critical skill level");
        }
        public boolean weak(boolean mob, boolean head) { return mob && (head || steadfast > 0); }
        public double rate(boolean effectiveWeak) {
            return eye + 200.0 * steadfast + (effectiveWeak && exploit ? 50.0 : 0.0);
        }
        public double criticalMultiplier(double rate) {
            double base = 1.25 + boost * (steadfast > 0 ? 0.25 : 0.05);
            return base * (1.0 + Math.max(0.0, rate - 100.0) / 100.0);
        }
    }
    public static boolean critical(double rate, java.util.function.DoubleSupplier random) {
        return rate>=100 || (rate>0 && random.getAsDouble()*100 < rate);
    }
    public static float scale(float amount, double multiplier) {
        if (multiplier == 1 || !(amount > 0) || !Float.isFinite(amount)) return amount;
        return (float)Math.min(Float.MAX_VALUE, amount * multiplier);
    }
    /** Accounting only. An indeterminate HP or absorption change cannot
     * establish a loss for a linked hit or a heal. Never edit native life. */
    public static boolean finiteVitals(float hp, float absorption) {
        return Float.isFinite(hp) && Float.isFinite(absorption);
    }

    public static double observedLoss(float hp, float absorption, float endHp, float endAbsorption) {
        if (!finiteVitals(hp, absorption) || !finiteVitals(endHp, endAbsorption)) return 0;
        return Math.max(0d, (double)hp - endHp) + Math.max(0d, (double)absorption - endAbsorption);
    }

    private CriticalFormula() {}
}
