package com.leva.foodhealing.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Resolve the sender on the server thread, when the queued action actually runs. */
final class ServerboundAction {
    private ServerboundAction() {}

    static void requireEnd(FriendlyByteBuf buffer) {
        if (buffer.isReadable()) throw new DecoderException("Unexpected trailing action data");
    }

    static boolean readFinalFlag(FriendlyByteBuf buffer) {
        int value = buffer.readUnsignedByte();
        if (value > 1) throw new DecoderException("Invalid action flag");
        requireEnd(buffer);
        return value == 1;
    }

    static ServerPlayer currentSender(NetworkEvent.Context context) {
        ServerPlayer sender = context.getSender();
        var connection = context.getNetworkManager();
        if (sender == null || !sender.server.isSameThread() || sender.connection == null
                || sender.connection.connection != connection || sender.connection.player != sender
                || !connection.isConnected() || sender.hasDisconnected()
                || sender.server.getPlayerList().getPlayer(sender.getUUID()) != sender) {
            return null;
        }
        return sender;
    }
}
