package com.leva.foodhealing.mixin;

import com.leva.foodhealing.Supremacy;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LivingEntity.class)
abstract class AttackSwingMixin {
    @Unique private Supremacy.Rhythm foodhealing$rhythm;
    @Unique private boolean foodhealing$newSwing;
    @Unique private int foodhealing$swingDuration;

    // Only accepted swings reach this write. An item that handled the swing is untouched.
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V",
            at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/entity/LivingEntity;swingTime:I"), require = 1, allow = 1)
    private void foodhealing$begin(InteractionHand hand, boolean notify, CallbackInfo ci) {
        foodhealing$newSwing = Supremacy.active((LivingEntity)(Object)this);
        foodhealing$swingDuration = 0;
    }

    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void foodhealing$duration(CallbackInfoReturnable<Integer> cir) {
        if (!foodhealing$newSwing && foodhealing$swingDuration == 0) return;
        if (!Supremacy.active((LivingEntity)(Object)this)) {
            foodhealing$newSwing = false;
            foodhealing$swingDuration = 0;
            return;
        }
        if (foodhealing$newSwing) {
            if (foodhealing$rhythm == null) foodhealing$rhythm = new Supremacy.Rhythm();
            foodhealing$swingDuration = foodhealing$rhythm.shorten(cir.getReturnValue());
            foodhealing$newSwing = false;
        }
        if (foodhealing$swingDuration > 0) cir.setReturnValue(foodhealing$swingDuration);
    }
}
