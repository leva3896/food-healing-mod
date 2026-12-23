package com.leva.foodhealing.compat.draconicevolution;

import com.leva.foodhealing.BreakRealm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** No persistent or ThreadLocal permission: revalidate at each exact native cap operand. */
public final class ChaosGuardianAdapter {
    public static final String TARGET = "com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity";
    public static final String PART = "com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianPartEntity";
    private ChaosGuardianAdapter() { }

    public static boolean eligible(Object target, Object part, Object source) {
        if (!ChaosGuardianShape.ready() || !(target instanceof LivingEntity living)
                || !(source instanceof DamageSource damage) || !target.getClass().getName().equals(TARGET)
                || !(part instanceof PartEntity<?> piece) || !part.getClass().getName().equals(PART)
                || piece.getParent() != target || piece.level() != living.level() || piece.isRemoved()
                || !"draconicevolution:draconic_guardian".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(living.getType())))
                || !BreakRealm.eligible(living, damage)) return false;
        ServerPlayer player = BreakRealm.attacker(living, damage);
        return !(player instanceof FakePlayer) && player.isAlive()
                && player.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    public static float limit(Object target, Object part, Object source, float original, float currentDamage) {
        // Invalid / small operands preserve native behavior without reading canonical state.
        if (ChaosGuardianCap.limit(original, currentDamage, true) == original) return original;
        return ChaosGuardianCap.limit(original, currentDamage, eligible(target, part, source));
    }
}
