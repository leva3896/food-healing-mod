package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileImmunity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Associate identities only within the one native forward; no extra damage call or part lookup. */
@Mixin(EnderDragonPart.class)
public abstract class DragonPartImmunityScopeMixin {
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;hurt(Lnet/minecraft/world/entity/boss/EnderDragonPart;Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            require=1, expect=1, allow=1)
    private boolean foodhealing$nativeForward(EnderDragon parent, EnderDragonPart part, DamageSource source, float amount) {
        return CrossbowProjectileImmunity.forwardDragon(parent,part,source,amount);
    }
}
