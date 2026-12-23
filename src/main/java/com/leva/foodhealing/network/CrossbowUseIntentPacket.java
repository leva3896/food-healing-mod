package com.leva.foodhealing.network;

import com.leva.foodhealing.CrossbowFullAutoController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Sender-only hold/release; neither identity, rate, generation nor shot count is accepted. */
public record CrossbowUseIntentPacket(boolean held) {
    public CrossbowUseIntentPacket(FriendlyByteBuf buffer) { this(ServerboundAction.readFinalFlag(buffer)); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeBoolean(held); }
    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        CrossbowFullAutoController.intent(ServerboundAction.currentSender(context), held);
        context.setPacketHandled(true);
    }
}
