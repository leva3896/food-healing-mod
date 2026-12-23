package com.leva.foodhealing.mixin;

import com.leva.foodhealing.dodge.ServerDodge;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leave the packet's finite-value validation, vertical motion and look updates intact.
 * Reconcile a stale height only when it would put the player inside a step just climbed. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class DodgeTravelPacketMixin {
    @Shadow public ServerPlayer player;

    @Shadow private double firstGoodX;
    @Shadow private double firstGoodY;
    @Shadow private double firstGoodZ;

    @Inject(method="tick", at=@At(value="INVOKE", shift=At.Shift.AFTER,
            target="Lnet/minecraft/server/level/ServerPlayer;doTick()V"), require=1)
    private void foodhealing$afterPhysics(CallbackInfo ci) {
        if (ServerDodge.retainImpulse(player, firstGoodX, firstGoodY, firstGoodZ)) {
            firstGoodX = player.getX();
            firstGoodZ = player.getZ();
        }
    }

    @Inject(method="tick", at=@At(value="INVOKE", shift=At.Shift.AFTER,
            target="Lnet/minecraft/server/level/ServerPlayer;absMoveTo(DDDFF)V"), require=1)
    private void foodhealing$afterVanillaRestore(CallbackInfo ci) {
        ServerDodge.advanceTravel(player);
    }

    @Redirect(method="handleMovePlayer", at=@At(value="INVOKE", ordinal=1,
            target="Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getX(D)D"), require=1)
    private double foodhealing$dodgeX(ServerboundMovePlayerPacket packet, double fallback) {
        return ServerDodge.ownsHorizontal(player, packet) ? player.getX() : packet.getX(fallback);
    }

    @Redirect(method="handleMovePlayer", at=@At(value="INVOKE", ordinal=1,
            target="Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getY(D)D"), require=1)
    private double foodhealing$dodgeY(ServerboundMovePlayerPacket packet, double fallback) {
        return ServerDodge.reconcileStepY(player, packet.getY(fallback));
    }

    @Redirect(method="handleMovePlayer", at=@At(value="INVOKE", ordinal=1,
            target="Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getZ(D)D"), require=1)
    private double foodhealing$dodgeZ(ServerboundMovePlayerPacket packet, double fallback) {
        return ServerDodge.ownsHorizontal(player, packet) ? player.getZ() : packet.getZ(fallback);
    }
}
