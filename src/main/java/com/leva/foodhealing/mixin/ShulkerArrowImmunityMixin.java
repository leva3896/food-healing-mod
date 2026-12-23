package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileImmunity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;

/** Only hurt's closed Arrow rejection operand; native peek, covered armor and post-hurt logic remain owned by Shulker. */
@Mixin(Shulker.class)
public abstract class ShulkerArrowImmunityMixin {
    @Shadow private boolean isClosed() { throw new AssertionError(); }
    @Redirect(method="hurt", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/monster/Shulker;isClosed()Z"),
            require=1, expect=1, allow=1)
    private boolean foodhealing$closedArrowRejection(Shulker shulker, DamageSource source, float amount) {
        return isClosed() && !CrossbowProjectileImmunity.consume(shulker,source);
    }
}
