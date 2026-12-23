package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderBreakRealmAdapter;
import io.github.kosianodangoo.trialmonolith.transformer.method.EntityMethods;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Bridges exact transformed native callsites, without modifying the external transformer/helper. */
@Mixin(value = LivingEntity.class, remap = false)
public abstract class InvaderLivingReadsMixin {
    @Redirect(method = {"m_6469_", "m_6475_"}, at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/transformer/method/EntityMethods;modifyHealth(FLnet/minecraft/world/entity/LivingEntity;)F"), require = 1)
    private float foodhealing$health(float original, LivingEntity target) {
        return InvaderBreakRealmAdapter.virtual(target) ? InvaderBreakRealmAdapter.health(target) : EntityMethods.modifyHealth(original, target);
    }
    @Redirect(method = "m_6469_", at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/transformer/method/EntityMethods;modifyDeadOrDying(ZLnet/minecraft/world/entity/LivingEntity;)Z"), require = 1)
    private boolean foodhealing$damageDead(boolean original, LivingEntity target) {
        return InvaderBreakRealmAdapter.virtual(target) ? InvaderBreakRealmAdapter.reservedHere(target) : EntityMethods.modifyDeadOrDying(original, target);
    }
    @Redirect(method = "m_6075_", at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/transformer/method/EntityMethods;modifyDeadOrDying(ZLnet/minecraft/world/entity/LivingEntity;)Z"), require = 1)
    private boolean foodhealing$tickDead(boolean original, LivingEntity target) {
        return InvaderBreakRealmAdapter.accepted(target) || EntityMethods.modifyDeadOrDying(original, target);
    }
}
