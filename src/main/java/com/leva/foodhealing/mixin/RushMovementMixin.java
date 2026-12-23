package com.leva.foodhealing.mixin;

import com.leva.foodhealing.RushCombat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Player.class)
abstract class RushMovementMixin {
    @ModifyArg(method="checkMovementStatistics", index=0,
            slice=@Slice(from=@At(value="FIELD",target="Lnet/minecraft/stats/Stats;SPRINT_ONE_CM:Lnet/minecraft/resources/ResourceLocation;"),
                         to=@At(value="FIELD",target="Lnet/minecraft/stats/Stats;CROUCH_ONE_CM:Lnet/minecraft/resources/ResourceLocation;")),
            at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"),require=1,allow=1)
    private float foodhealing$sprint(float exhaustion) {
        return RushCombat.stage((Player)(Object)this) >= 2 ? 0 : exhaustion;
    }

    @ModifyArg(method="jumpFromGround", index=0, at=@At(value="INVOKE",ordinal=0,
            target="Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"),require=1)
    private float foodhealing$sprintJump(float exhaustion) {
        return RushCombat.stage((Player)(Object)this) >= 2 ? Math.min(.05f, exhaustion) : exhaustion;
    }
}
