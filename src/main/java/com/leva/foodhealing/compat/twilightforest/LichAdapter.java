package com.leva.foodhealing.compat.twilightforest;

import com.leva.foodhealing.BreakRealm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

/** Revalidates this hit only. No stored authority, shield mutation or repeated damage. */
public final class LichAdapter {
    public static final String TARGET = "twilightforest.entity.boss.Lich";
    private LichAdapter() { }

    public static boolean eligible(Object target, Object source, boolean clone) {
        if (clone || !LichShape.ready() || !(target instanceof LivingEntity living)
                || !(source instanceof DamageSource damage) || !target.getClass().getName().equals(TARGET)
                || !"twilightforest:lich".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(living.getType())))
                || !BreakRealm.eligible(living, damage)) return false;
        ServerPlayer player = BreakRealm.attacker(living, damage);
        return !(player instanceof FakePlayer) && player.isAlive()
                && player.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    public static int shieldOperand(Object target, Object source, boolean clone, int original, float amount) {
        // Fail closed for malformed damage, without altering native handling of that value.
        return original > 0 && Float.isFinite(amount) && amount > 0 && amount < Float.MAX_VALUE
                && eligible(target, source, clone) ? 0 : original;
    }
}
