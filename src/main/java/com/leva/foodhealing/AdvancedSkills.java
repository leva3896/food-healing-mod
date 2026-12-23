package com.leva.foodhealing;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Category membership is independent of historical prices and saved ownership. */
public final class AdvancedSkills {
    public record Stat(String id, long firstCost, long repeatCost, boolean available) {
        public long nextCost(long level) { return level == 0 ? firstCost : repeatCost; }
    }

    private static Stat stat(String path, long cost, boolean available) {
        return new Stat(FoodHealingSkillIds.id(path), cost, cost, available);
    }

    public static final List<Stat> STATS = List.of(
            stat("critical_eye", 20, true), stat("offensive_guard", 25, true),
            stat("latent_guard", 50, true), stat("challenger", 60, true),
            stat("resentment", 2, true), stat("power_pledge", 60, true),
            stat("critical_boost", 50, true), stat("mass_food_production", 100, true),
            new Stat(FoodHealingSkillIds.id("steadfast_stance"), 4000, 800, true),
            stat("gluttony", 100, true), stat("industrial_yield", 1000, true));
    private static final Map<String, Stat> BY_ID = STATS.stream()
            .collect(Collectors.toUnmodifiableMap(Stat::id, Function.identity()));

    // A finite food skill still needs an implemented purchase definition to appear or spend SP.
    public static final Set<String> FOOD = java.util.stream.Stream.of(
            "weakness_exploit", "peak_performance", "chain_attack", "reflection", "life_steal",
            "shot_boost", "recoil_reduction", "precision_shooting", "rush", "auto_guard",
            "heroic_protection", "guard_performance", "guard_up", "healing_shield", "latent_beast",
            "guts", "true_guts", "heroics", "true_heroics", "pursuit", "immovable_mastery",
            "supremacy", "evade_window")
            .map(FoodHealingSkillIds::id).collect(Collectors.toUnmodifiableSet());

    public static Stat findStat(String id) { return BY_ID.get(id); }

    private AdvancedSkills() {}
}
