package com.leva.foodhealing.mixin.tacz;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = {"com.tacz.guns.api.item.gun.AbstractGunItem", "com.tacz.guns.item.ModernKineticGunItem"}, remap = false)
public abstract class TaczPrecisionMixin {
    @ModifyVariable(method = "doBulletSpread", at = @At("HEAD"), argsOnly = true, index = 7, require = 1, allow = 1)
    private float foodhealing$spread(float original, ShooterDataHolder holder, ItemStack stack, LivingEntity shooter,
                                     Projectile bullet, int pellet, float speed, float spread, float pitch, float yaw) {
        return shooter instanceof ServerPlayer player && AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.PRECISION_SHOOTING)
                ? 0.0f : original;
    }
}
