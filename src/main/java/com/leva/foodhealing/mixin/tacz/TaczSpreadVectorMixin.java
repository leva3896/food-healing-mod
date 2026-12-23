package com.leva.foodhealing.mixin.tacz;

import com.leva.foodhealing.AdvancedFoodCombat;
import com.leva.foodhealing.FoodHealingSkillIds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.joml.Vector2d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.tacz.guns.entity.EntityKineticBullet", remap = false)
public abstract class TaczSpreadVectorMixin {
    // A gunpack can return an offset independently of the scalar inaccuracy input.
    @ModifyVariable(method = "shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFLorg/joml/Vector2d;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1, allow = 1)
    private Vector2d foodhealing$shotOffset(Vector2d offset, Entity shooter, float pitch, float yaw,
                                            float roll, float speed, Vector2d original) {
        return shooter instanceof ServerPlayer player && AdvancedFoodCombat.enabled(player, FoodHealingSkillIds.PRECISION_SHOOTING)
                ? new Vector2d() : offset;
    }
}
