package com.leva.foodhealing.guard;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import java.util.List;

/** Vetoable effect-only shield decision. There is no numeric operand for wear, healing or reflection. */
@Cancelable
public final class ShieldEffectBlock extends Event {
    public final ServerPlayer defender;
    public final Entity projectile;
    public final LivingEntity caster;
    private ShieldEffectBlock(ServerPlayer defender, Entity projectile, LivingEntity caster) {
        this.defender=defender; this.projectile=projectile; this.caster=caster;
    }

    public static List<Entity> skullCandidates(List<Entity> selected, Entity skull, LivingEntity caster) {
        selected.removeIf(entity -> entity instanceof ServerPlayer player && block(player, skull, caster));
        return selected;
    }

    private static boolean block(ServerPlayer player, Entity skull, LivingEntity owner) {
        if (owner == null || owner == player || !owner.isAlive() || player.level() != owner.level()
                || !AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.GUARD_UP)) return false;
        var incoming = player.damageSources().indirectMagic(skull, owner);
        try (var impact = GuardImpact.enter(player, incoming, false)) {
            return AdvancedDefense.additionalBlock(player, incoming)
                    && !MinecraftForge.EVENT_BUS.post(new ShieldEffectBlock(player, skull, owner));
        }
    }
}
