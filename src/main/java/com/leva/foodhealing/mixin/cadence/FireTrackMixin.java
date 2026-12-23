package com.leva.foodhealing.mixin.cadence;

import com.leva.foodhealing.client.AttackPlayback;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="com.tacz.guns.api.client.animation.ObjectAnimationRunner",remap=false)
public abstract class FireTrackMixin implements AttackPlayback.Track {
    @Unique private boolean foodhealing$attack;
    public void foodhealing$attackClip(boolean value) { foodhealing$attack=value; }

    @ModifyVariable(method="updateProgress(J)V",at=@At("HEAD"),ordinal=0,argsOnly=true)
    private long foodhealing$advance(long delta) {
        return foodhealing$attack ? AttackPlayback.nanos(delta) : delta;
    }
}
