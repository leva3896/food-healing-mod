package com.leva.foodhealing.mixin;

import com.leva.foodhealing.weakpoint.Weakpoints;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets="net.minecraft.server.network.ServerGamePacketListenerImpl$1")
public abstract class WeakpointAttackPacketMixin {
    @Redirect(method="onAttack",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerPlayer;attack(Lnet/minecraft/world/entity/Entity;)V"))
    private void foodhealing$directAttack(ServerPlayer attacker, Entity target) {
        Weakpoints.attack(attacker,target);
    }
}
