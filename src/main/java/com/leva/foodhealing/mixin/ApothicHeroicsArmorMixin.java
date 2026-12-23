package com.leva.foodhealing.mixin;

import com.leva.foodhealing.HeroicsController;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Exact attributeslib 1.3.7 route, selected before optional classes are loaded. */
@Mixin(LivingEntity.class)
public abstract class ApothicHeroicsArmorMixin {
    // Float argument composition preserves fractional and above-cap effective values.
    // Apothic's required Redirect still owns the formula; these hooks do not replace it.
    // Native bypass/durability precede the call, and Heroics DR remains in its event.
    @ModifyArg(method = "getDamageAfterArmorAbsorb",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"),
            index = 1, require = 1, expect = 1, allow = 1)
    private float foodhealing$composeHeroicsArmor(float nativeArmor) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide() || !(entity instanceof Player player)) return nativeArmor;
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(data ->
                HeroicsController.armorMultiplier(player, data) == 1.0D ? nativeArmor
                        : HeroicsController.effectiveArmor(player, data)).orElse(nativeArmor);
    }

    @ModifyArg(method = "getDamageAfterArmorAbsorb",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"),
            index = 2, require = 1, expect = 1, allow = 1)
    private float foodhealing$composeHeroicsToughness(float nativeToughness) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide() || !(entity instanceof Player player)) return nativeToughness;
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(data ->
                HeroicsController.armorMultiplier(player, data) == 1.0D ? nativeToughness
                        : HeroicsController.effectiveToughness(player, data)).orElse(nativeToughness);
    }
}
