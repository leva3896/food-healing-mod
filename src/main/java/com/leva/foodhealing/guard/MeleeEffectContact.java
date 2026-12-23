package com.leva.foodhealing.guard;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;

public final class MeleeEffectContact {
    private record Contact(Mob attacker, ServerPlayer defender, DamageSource source) {}
    private static final ThreadLocal<Contact> active = new ThreadLocal<>();
    private MeleeEffectContact() {}

    public static boolean attack(Mob attacker, Entity victim, DamageSource source, float damage) {
        if (!(victim instanceof ServerPlayer player) || !(attacker instanceof CaveSpider || attacker instanceof WitherSkeleton || attacker instanceof Husk)
                || !AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.REFLECTION)) return victim.hurt(source,damage);
        var parent=active.get();
        active.set(new Contact(attacker,player,source));
        try { return victim.hurt(source,damage); }
        finally { if (parent==null) active.remove(); else active.set(parent); }
    }
    static void guarded(GuardSuccess guard) {
        var c=active.get();
        if (c==null || guard.player!=c.defender || guard.source!=c.source) return;
        var attacker=c.attacker;
        MobEffectInstance effect=null;
        if (attacker instanceof Husk && attacker.getMainHandItem().isEmpty())
            effect=new MobEffectInstance(MobEffects.HUNGER,140*(int)attacker.level().getCurrentDifficultyAt(attacker.blockPosition()).getEffectiveDifficulty());
        else if (attacker instanceof WitherSkeleton) effect=new MobEffectInstance(MobEffects.WITHER,200);
        else if (attacker instanceof CaveSpider) {
            var difficulty=attacker.level().getDifficulty();
            if (difficulty==Difficulty.HARD || difficulty==Difficulty.NORMAL)
                effect=new MobEffectInstance(MobEffects.POISON,difficulty==Difficulty.HARD?300:140);
        }
        if (effect!=null && effect.getDuration()>0) attacker.addEffect(effect,guard.player);
    }
}
