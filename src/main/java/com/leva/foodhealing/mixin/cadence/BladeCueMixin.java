package com.leva.foodhealing.mixin.cadence;

import com.leva.foodhealing.combat.WeaponPace;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mods.flammpfeil.slashblade.registry.combo.ComboState",remap=false)
public abstract class BladeCueMixin {
    @Shadow public static long getElapsed(LivingEntity user) { throw new AssertionError(); }

    @Redirect(method="tickAction",at=@At(value="INVOKE",target="Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void foodhealing$step(Consumer<LivingEntity> event, Object target) {
        LivingEntity actor=(LivingEntity)target;
        if (actor instanceof WeaponPace.Owner owner)
            owner.foodhealing$comboClock().deliver(actor,getElapsed(actor),event);
        else event.accept(actor);
    }
}
