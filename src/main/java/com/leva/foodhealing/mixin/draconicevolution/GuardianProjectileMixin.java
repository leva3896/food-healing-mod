package com.leva.foodhealing.mixin.draconicevolution;

import com.leva.foodhealing.guard.GuardSequence;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="com.brandon3055.draconicevolution.entity.guardian.GuardianProjectileEntity", remap=false)
public abstract class GuardianProjectileMixin {
    @Shadow private void detonate() { throw new AssertionError(); }
    @Unique private boolean foodhealing$enterBody;

    @Inject(method="detonate()V", at=@At("HEAD"), cancellable=true, require=1)
    private void foodhealing$scope(CallbackInfo ci) {
        if (foodhealing$enterBody) {
            foodhealing$enterBody = false;
            return;
        }
        GuardSequence.run(() -> {
            foodhealing$enterBody = true;
            try { detonate(); } finally { foodhealing$enterBody = false; }
        });
        ci.cancel();
    }

    @Redirect(method="detonate", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/LivingEntity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require=1, allow=1)
    private boolean foodhealing$radius(LivingEntity victim, DamageSource source, float amount) {
        return GuardSequence.hit(victim, source, () -> victim.hurt(source, amount));
    }

    @Redirect(method="detonate", at=@At(value="INVOKE", target="Lnet/minecraft/world/level/Level;m_254849_(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"), require=1, allow=1)
    private Explosion foodhealing$blast(Level level, Entity owner, double x, double y, double z,
                                        float radius, Level.ExplosionInteraction interaction) {
        var cause = owner instanceof LivingEntity living ? living : null;
        var source = level.damageSources().explosion(owner, cause);
        GuardSequence.explosion(source);
        return level.explode(owner, source, null, x, y, z, radius, false, interaction);
    }
}
