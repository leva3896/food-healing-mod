package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileImmunity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Only hurt's projectile avoidance operand; retain the native general gate, potion and teleport paths. */
@Mixin(EnderMan.class)
public abstract class EndermanArrowImmunityMixin {
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"),
            require=1, expect=1, allow=1)
    private boolean foodhealing$projectileAvoidance(DamageSource source, TagKey<DamageType> tag) {
        return source.is(tag) && !(tag == DamageTypeTags.IS_PROJECTILE
                && CrossbowProjectileImmunity.consumeEnderman((EnderMan)(Object)this,source));
    }
}
