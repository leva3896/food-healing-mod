package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import io.github.kosianodangoo.trialmonolith.transformer.method.EntityMethods;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "io.github.kosianodangoo.trialmonolith.common.entity.invadermonolith.InvaderMonolithEntity", remap = false)
public abstract class InvaderDeathReadsMixin {
    @Redirect(method = {"m_6667_", "m_6668_", "m_6125_"}, at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/transformer/method/EntityMethods;modifyDeadOrDying(ZLnet/minecraft/world/entity/LivingEntity;)Z"), require = 1)
    private boolean foodhealing$terminalRead(boolean original, LivingEntity target) {
        return InvaderBreakRealmAdapter.deathRead(target) || EntityMethods.modifyDeadOrDying(original, target);
    }
}
