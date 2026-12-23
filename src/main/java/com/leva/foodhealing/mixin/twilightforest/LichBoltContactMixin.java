package com.leva.foodhealing.mixin.twilightforest;

import com.leva.foodhealing.guard.SpecialContact;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "twilightforest.entity.projectile.LichBolt", remap = false)
public abstract class LichBoltContactMixin {
    @Redirect(method = "m_5790_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), require = 1)
    private boolean foodhealing$contact(Entity target, DamageSource source, float amount) {
        return SpecialContact.lichProjectile(target, (Projectile)(Object)this, source, amount);
    }
}
