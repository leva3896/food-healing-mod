package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.dodge.ServerDodge;
import com.leva.foodhealing.guard.SpecialContact;
import io.github.kosianodangoo.trialmonolith.common.helper.EntityHelper;
import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="io.github.kosianodangoo.trialmonolith.common.entity.AreaAttackerEntity", remap=false)
public abstract class InvaderAreaPulseMixin {
    @Shadow private Entity internalOwner;

    @Redirect(method="activate", at=@At(value="INVOKE", target="Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"), require=1, allow=1)
    private void foodhealing$perVictim(Collection<Entity> targets, Consumer<Entity> original) {
        targets.forEach(target -> SpecialContact.areaVictim(target, internalOwner, original));
    }

    @Redirect(method="lambda$activate$1", at=@At(value="INVOKE", target="Lio/github/kosianodangoo/trialmonolith/common/helper/EntityHelper;addSoulDamage(Lnet/minecraft/world/entity/Entity;F)V"), require=1, allow=1)
    private void foodhealing$soul(Entity target, float amount) {
        SpecialContact.areaSoul(target, receiver -> EntityHelper.addSoulDamage(receiver, amount));
    }

    @Redirect(method="lambda$activate$1", at=@At(value="INVOKE", target="Lio/github/kosianodangoo/trialmonolith/common/helper/EntityHelper;addSoulDamageForce(Lnet/minecraft/world/entity/Entity;F)V"), require=1, allow=1)
    private void foodhealing$forcedSoul(Entity target, float amount) {
        SpecialContact.areaSoul(target, receiver -> EntityHelper.addSoulDamageForce(receiver, amount));
    }

    @Redirect(method="lambda$activate$1", at=@At(value="INVOKE", remap=true, target="Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require=1, allow=1)
    private boolean foodhealing$hit(Entity target, DamageSource source, float damage) {
        return SpecialContact.areaDamage(target, source, damage);
    }

    @Redirect(method="lambda$activate$1", at=@At(value="INVOKE", remap=true, target="Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"), require=1, allow=1)
    private void foodhealing$stop(Entity target, Vec3 movement) {
        SpecialContact.areaStop(target, movement);
    }

    /** The native per-victim action adds Soul, deals damage and zeros velocity, in that order. */
    @Inject(method="lambda$activate$1(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)V",
            at=@At("HEAD"), cancellable=true, require=1, allow=1)
    private void foodhealing$dodgeAreaPulse(Level level, Entity target, CallbackInfo callback) {
        if (ServerDodge.immune(target)) callback.cancel();
    }
}
