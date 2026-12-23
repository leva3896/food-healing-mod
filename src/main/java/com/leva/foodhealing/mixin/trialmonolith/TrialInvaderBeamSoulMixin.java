package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.TrialInvaderCompatibility;
import io.github.kosianodangoo.trialmonolith.common.entity.AbstractDelayedTraceableEntity;
import com.leva.foodhealing.dodge.ServerDodge;
import io.github.kosianodangoo.trialmonolith.common.helper.EntityHelper;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = {"io.github.kosianodangoo.trialmonolith.common.entity.SmallBeamEntity",
        "io.github.kosianodangoo.trialmonolith.common.entity.HugeBeamEntity"}, remap = false)
public abstract class TrialInvaderBeamSoulMixin {
    @org.spongepowered.asm.mixin.Unique private java.util.function.Consumer<Entity> foodhealing$pending;
    @org.spongepowered.asm.mixin.Unique private Entity foodhealing$recipient;

    @org.spongepowered.asm.mixin.Unique
    private void foodhealing$soul(Entity target, java.util.function.Consumer<Entity> effect) {
        if (target instanceof net.minecraft.server.level.ServerPlayer p
                && com.leva.foodhealing.AdvancedFoodCombat.enabled(p, com.leva.foodhealing.FoodHealingSkillIds.GUARD_UP)) {
            foodhealing$recipient = target;
            foodhealing$pending = effect;
        } else effect.accept(target);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method="lambda$activate$0", at=@At("HEAD"))
    private void foodhealing$begin(net.minecraft.world.level.Level level, Entity target,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        foodhealing$recipient = null;
        foodhealing$pending = null;
    }

    @Redirect(method="lambda$activate$0", at=@At(value="INVOKE", remap=true,
            target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require=1, allow=1)
    private boolean foodhealing$numeric(Entity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        var effect = foodhealing$recipient == target ? foodhealing$pending : null;
        foodhealing$recipient = null;
        foodhealing$pending = null;
        var attack = (io.github.kosianodangoo.trialmonolith.common.entity.AbstractDelayedTraceableEntity)(Object)this;
        if (attack instanceof io.github.kosianodangoo.trialmonolith.common.entity.HugeBeamEntity
                && TrialInvaderCompatibility.blocksBeam(attack,target)) return false;
        return com.leva.foodhealing.guard.SpecialContact.hurt(target,attack.getOwner(),source,amount,effect);
    }

    @Redirect(method = "lambda$activate$0", at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/common/helper/EntityHelper;addSoulDamage(Lnet/minecraft/world/entity/Entity;F)V"),
            require = 1, expect = 1, allow = 1)
    private void foodhealing$ordinary(Entity target, float amount) {
        if (!ServerDodge.immune(target) && !TrialInvaderCompatibility.blocksBeam((AbstractDelayedTraceableEntity) (Object) this, target))
            foodhealing$soul(target, receiver -> EntityHelper.addSoulDamage(receiver, amount));
    }

    @Redirect(method = "lambda$activate$0", at = @At(value = "INVOKE", target =
            "Lio/github/kosianodangoo/trialmonolith/common/helper/EntityHelper;addSoulDamageForce(Lnet/minecraft/world/entity/Entity;F)V"),
            require = 1, expect = 1, allow = 1)
    private void foodhealing$forced(Entity target, float amount) {
        if (!ServerDodge.immune(target) && !TrialInvaderCompatibility.blocksBeam((AbstractDelayedTraceableEntity) (Object) this, target))
            foodhealing$soul(target, receiver -> EntityHelper.addSoulDamageForce(receiver, amount));
    }
}
