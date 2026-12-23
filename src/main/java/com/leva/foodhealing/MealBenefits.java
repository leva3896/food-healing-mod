package com.leva.foodhealing;

import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.world.entity.player.Player;
import java.math.BigInteger;

/** Scale declared nutrition at each of its three actual consumers, never by observing positive deltas. */
public final class MealBenefits {
    private static final int SCALE = SkillTuning.FOOD_DENOMINATOR;
    private MealBenefits() {}

    public static int duration(int original, int rank) {
        return original <= 0 || rank <= 0 || rank > 2 ? original : Math.max(1, original >> rank);
    }

    static long level(IShokugiData data) {
        return data != null && FoodHealingSkills.advancedUnlocked(data)
                ? data.getBaseStatPoints(FoodHealingBaseStatIds.GLUTTONY) : 0L;
    }

    static double nutrition(int amount, long level) {
        return amount * (1.0 + level / (double) SCALE);
    }

    record Portion(long units, int tenths) {}

    static Portion scale(int amount, long level, int carry) {
        if (amount <= 0 || level <= 0) return new Portion(amount, carry);
        if (level <= (Long.MAX_VALUE - carry) / amount - SCALE) {
            long n = amount * (level + SCALE) + carry;
            return new Portion(n / SCALE, (int) (n % SCALE));
        }
        var qr = BigInteger.valueOf(amount).multiply(BigInteger.valueOf(level).add(BigInteger.valueOf(SCALE)))
                .add(BigInteger.valueOf(carry)).divideAndRemainder(BigInteger.valueOf(SCALE));
        return new Portion(qr[0].min(BigInteger.valueOf(Long.MAX_VALUE)).longValue(), qr[1].intValue());
    }

    public static int hunger(Player owner, int amount) {
        if (owner == null || owner.level().isClientSide() || amount <= 0) return amount;
        IShokugiData data = owner.getCapability(ShokugiProvider.SHOKUGI_CAPA).resolve().orElse(null);
        long rank = level(data);
        if (rank == 0) return amount;
        Portion scaled = scale(amount, rank, data.hungerTenths());
        data.setHungerTenths(scaled.tenths());
        // Keep room for FoodData's vanilla addition before its cap.
        return (int) Math.min(Integer.MAX_VALUE - 20L, scaled.units());
    }

    public static boolean enriched(Player player) {
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(data -> level(data)>0).orElse(false);
    }

    static void heal(Player player, IShokugiData data, int amount, long rank) {
        double multiplier = FoodHealingConfig.COMMON.healMultiplier.get();
        double recovery = data==null ? 1.0D : FoodHealingBaseStats.recoveryMultiplier(data);
        float base = (float) Math.min(Float.MAX_VALUE, Math.max(0.0D,nutrition(amount,rank)*multiplier));
        player.heal(FoodHealingBaseStats.multiplyPositiveDamage(base,recovery));
    }

    /** Cake supplies nutrition directly and has no Forge Finish event. Do not
     * synthesize a Finish event, item return, Satisfaction or Root trigger. */
    public static void slice(Player player,int nutrition) {
        var data=player.getCapability(ShokugiProvider.SHOKUGI_CAPA).resolve().orElse(null);
        long rank=level(data);
        heal(player,data,nutrition,rank);
        experience(player,data,nutrition,rank);
    }

    static void experience(Player player, IShokugiData data, int amount, long rank) {
        if (amount <= 0 || rank == 0 || data == null) {
            ShokugiProgression.add(player, amount);
            return;
        }
        Portion scaled = scale(amount, rank, data.experienceTenths());
        long units = Math.min(scaled.units(), Long.MAX_VALUE - data.getEatCount());
        ShokugiProgression.addMeal(player, units, scaled.tenths());
    }
}
