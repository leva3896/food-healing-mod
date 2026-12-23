package com.leva.foodhealing.mixin;

import com.leva.foodhealing.CrossbowProjectileImmunity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Keep native ignition and all parent processing; replace only the Arrow-rejection zero. */
@Mixin(AbstractDragonSittingPhase.class)
public abstract class DragonSittingArrowImmunityMixin extends AbstractDragonPhaseInstance {
    protected DragonSittingArrowImmunityMixin(EnderDragon dragon) { super(dragon); }

    @ModifyConstant(method="onHurt", constant=@Constant(floatValue=0F), require=1, expect=1, allow=1)
    private float foodhealing$arrowRejection(float zero, DamageSource source, float amount) {
        return CrossbowProjectileImmunity.consumeDragon(dragon,(DragonPhaseInstance)(Object)this,source)?amount:zero;
    }
}
