package com.leva.foodhealing.mixin.twilightforest;

import com.leva.foodhealing.compat.twilightforest.LichAdapter;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = LichAdapter.TARGET, remap = false)
public abstract class LichShieldMixin {
    @Shadow public abstract int getShieldStrength();
    @Shadow public abstract boolean isShadowClone();

    // Only the outer HP refusal. The native decrement and phase reads are untouched.
    @Redirect(method = "m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(value = "INVOKE", target = "Ltwilightforest/entity/boss/Lich;getShieldStrength()I", ordinal = 0),
            require = 1, expect = 1, allow = 1)
    private int foodhealing$lichShield(@Coerce Object receiver, DamageSource source, float amount) {
        int shield = getShieldStrength();
        return receiver == this ? LichAdapter.shieldOperand(this, source, isShadowClone(), shield, amount) : shield;
    }
}
