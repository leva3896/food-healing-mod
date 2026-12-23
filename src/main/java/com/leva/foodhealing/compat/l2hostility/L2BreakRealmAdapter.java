package com.leva.foodhealing.compat.l2hostility;

import com.leva.foodhealing.BreakRealm;
import dev.xkmc.l2hostility.content.capability.mob.MobTraitCap;
import dev.xkmc.l2hostility.content.traits.base.MobTrait;
import dev.xkmc.l2hostility.init.registrate.LHTraits;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import java.util.Map;

/** Loaded only by the exact-version optional Mixin plugin. Never writes L2 state. */
public final class L2BreakRealmAdapter {
    public static final ResourceLocation UNDYING = new ResourceLocation("l2hostility", "undying");
    private static final BreakRealm CORE = new BreakRealm(Map.of(UNDYING, L2BreakRealmAdapter::matches));

    private L2BreakRealmAdapter() { }

    private static boolean matches(LivingDeathEvent event) {
        return L2HostilityCompatibility.available() && event.getEntity().getCapability(MobTraitCap.CAPABILITY)
                .map(cap -> cap.isInitialized() && cap.getTraitLevel(LHTraits.UNDYING.get()) == 1).orElse(false);
    }

    public static BreakRealm.Result death(MobTrait trait, int rank, LivingEntity target, LivingDeathEvent event) {
        if (trait != LHTraits.UNDYING.get() || rank != 1 || event.getEntity() != target) {
            trait.onDeath(rank, target, event);
            return BreakRealm.Result.UNSUPPORTED;
        }
        return CORE.run(UNDYING, event, () -> trait.onDeath(rank, target, event));
    }

    /** Called after Undying's client/source/Split/validTarget native guards. */
    public static boolean bypass(MobTrait trait, int rank, LivingEntity target, LivingDeathEvent event) {
        return trait == LHTraits.UNDYING.get() && rank == 1 && CORE.consume(UNDYING, event, target);
    }

    public static int depth() { return CORE.depth(); }
    public static int fallbackCount() { return CORE.fallbackCount(); }
}
