package com.leva.foodhealing;

/** Preview settings, shared by the logical server and presentation where appropriate. */
public final class SkillTuning {
    public static final int SUPREMACY_PERIOD = 20;
    public static final int ATTACK_NORMAL = 5;
    public static final int ATTACK_FAST = 6;
    public static final double SUPREMACY_DAMAGE = 1.2;
    public static final double ATTACK_DURATION = (double) ATTACK_NORMAL / ATTACK_FAST;
    public static final int FOOD_DENOMINATOR = 10;
    public static final boolean GENERATOR_PRODUCTS = true;
    private SkillTuning() {}
}
