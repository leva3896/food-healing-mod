package com.leva.foodhealing.network;

import com.leva.foodhealing.dodge.ServerDodge;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record DodgeInput(int forward, int left, boolean down) {
    public DodgeInput(FriendlyByteBuf buf) { this(buf.readByte(), buf.readByte(), ServerboundAction.readFinalFlag(buf)); }
    public void encode(FriendlyByteBuf buf) { buf.writeByte(forward); buf.writeByte(left); buf.writeBoolean(down); }
    public void handle(Supplier<NetworkEvent.Context> context) {
        var ctx = context.get();
        var sender = ServerboundAction.currentSender(ctx);
        if (sender != null && Math.abs(forward) <= 1 && Math.abs(left) <= 1)
            ServerDodge.input(sender, this);
        ctx.setPacketHandled(true);
    }
}
