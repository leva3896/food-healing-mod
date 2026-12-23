package com.leva.foodhealing.mixin.l2hostility;

import com.leva.foodhealing.compat.l2hostility.L2BreakRealmAdapter;
import dev.xkmc.l2hostility.content.traits.base.MobTrait;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.xkmc.l2hostility.content.traits.legendary.UndyingTrait", remap = false)
public abstract class BreakRealmUndyingMixin {
    // Skip only this trait's heal -> health restore -> death cancellation -> visual packet.
    // No general event cancellation is undone, and no health/state is written here.
    @Inject(method = "onDeath", at = @At(value = "INVOKE", target =
            "Lnet/minecraftforge/event/ForgeEventFactory;onLivingHeal(Lnet/minecraft/world/entity/LivingEntity;F)F"),
            cancellable = true, require = 1, expect = 1, allow = 1)
    private void foodhealing$undying(int rank, LivingEntity target, LivingDeathEvent event, CallbackInfo ci) {
        if (L2BreakRealmAdapter.bypass((MobTrait) (Object) this, rank, target, event)) ci.cancel();
    }
}
