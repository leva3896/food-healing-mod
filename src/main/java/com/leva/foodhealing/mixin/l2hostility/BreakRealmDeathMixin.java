package com.leva.foodhealing.mixin.l2hostility;

import com.leva.foodhealing.compat.l2hostility.L2BreakRealmAdapter;
import dev.xkmc.l2hostility.content.traits.base.MobTrait;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.xkmc.l2hostility.events.MobEvents", remap = false)
public abstract class BreakRealmDeathMixin {
    @Redirect(method = "lambda$onMobDeath$3", at = @At(value = "INVOKE", target =
            "Ldev/xkmc/l2hostility/content/traits/base/MobTrait;onDeath(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraftforge/event/entity/living/LivingDeathEvent;)V"),
            require = 1, expect = 1, allow = 1)
    private static void foodhealing$scopedDeath(MobTrait trait, int rank, LivingEntity target, LivingDeathEvent event) {
        L2BreakRealmAdapter.death(trait, rank, target, event);
    }
}
