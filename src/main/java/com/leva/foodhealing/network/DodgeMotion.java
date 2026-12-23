package com.leva.foodhealing.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record DodgeMotion(int entity, long start, int forward, int left, float yaw, double x, double z, boolean sprint, boolean releasePose) {
    public DodgeMotion(FriendlyByteBuf b) { this(b.readVarInt(), b.readLong(), b.readByte(), b.readByte(), b.readFloat(), b.readDouble(), b.readDouble(), b.readBoolean(), b.readBoolean()); }
    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(entity); b.writeLong(start); b.writeByte(forward); b.writeByte(left); b.writeFloat(yaw);
        b.writeDouble(x); b.writeDouble(z); b.writeBoolean(sprint); b.writeBoolean(releasePose);
    }
    public void handle(Supplier<NetworkEvent.Context> context) {
        com.leva.foodhealing.client.ClientDodge.accept(this);
        context.get().setPacketHandled(true);
    }
}
