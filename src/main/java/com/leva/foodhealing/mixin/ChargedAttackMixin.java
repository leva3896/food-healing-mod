package com.leva.foodhealing.mixin;

import com.leva.foodhealing.Supremacy;
import com.leva.foodhealing.combat.WeaponPace;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class ChargedAttackMixin implements Supremacy.View, WeaponPace.Owner {
    @Unique private WeaponPace.BladeClock foodhealing$comboClock;
    public WeaponPace.BladeClock foodhealing$comboClock() {
        if (foodhealing$comboClock == null) foodhealing$comboClock = new WeaponPace.BladeClock();
        return foodhealing$comboClock;
    }
    @Unique private boolean foodhealing$remoteSupremacy;
    public boolean foodhealing$supremacy() { return foodhealing$remoteSupremacy; }
    public void foodhealing$showSupremacy(boolean on) { foodhealing$remoteSupremacy = on; }

    @Inject(method = "getAttackStrengthScale", at = @At("RETURN"), cancellable = true)
    private void foodhealing$fullyCharged(float partial, CallbackInfoReturnable<Float> cir) {
        if (Supremacy.active((Player)(Object)this)) cir.setReturnValue(1f);
    }
}
