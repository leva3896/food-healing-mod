package com.leva.foodhealing.mixin.draconicevolution;

import com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianPartEntity;
import com.leva.foodhealing.compat.draconicevolution.ChaosGuardianAdapter;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = ChaosGuardianAdapter.TARGET, remap = false)
public abstract class ChaosGuardianCapMixin {
    @ModifyConstant(method = "attackEntityPartFrom(Lcom/brandon3055/draconicevolution/entity/guardian/DraconicGuardianPartEntity;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            constant = { @Constant(floatValue = 500.0F), @Constant(floatValue = 100.0F) },
            require = 4, expect = 4, allow = 4)
    private float foodhealing$chaosCap(float original,
            DraconicGuardianPartEntity part, DamageSource source, float currentDamage) {
        return ChaosGuardianAdapter.limit(this, part, source, original, currentDamage);
    }
}
