package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.TrialBreakRealmAdapter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "io.github.kosianodangoo.trialmonolith.common.entity.trialmonolith.TrialMonolithEntity", remap = false)
public abstract class TrialBreakRealmCapMixin extends Monster {
    protected TrialBreakRealmCapMixin(EntityType<? extends Monster> type, Level level) { super(type, level); }

    /** Trial previously inherits this method: preserve that exact super operation and its exceptions. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        TrialBreakRealmAdapter.damage(this, source, () -> super.actuallyHurt(source, amount));
    }

    @Redirect(method = "m_21153_", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"),
            require = 1, expect = 1, allow = 1)
    private float foodhealing$trialCap(float floor, float requested) {
        return TrialBreakRealmAdapter.consume(this, requested) ? requested : Math.max(floor, requested);
    }
}
