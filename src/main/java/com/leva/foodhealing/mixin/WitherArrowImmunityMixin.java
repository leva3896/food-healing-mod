package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileImmunity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Only the unique powered condition in hurt, after native general/spawn invulnerability. */
@Mixin(WitherBoss.class)
public abstract class WitherArrowImmunityMixin {
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/boss/wither/WitherBoss;isPowered()Z"),
            require=1, expect=1, allow=1)
    private boolean foodhealing$poweredArrowRejection(WitherBoss wither, DamageSource source, float amount) {
        return wither.isPowered() && !CrossbowProjectileImmunity.consume(wither,source);
    }
}
