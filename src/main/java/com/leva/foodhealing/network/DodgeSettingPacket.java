package com.leva.foodhealing.network;

import com.leva.foodhealing.capability.CapabilityEvents;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.dodge.ServerDodge;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record DodgeSettingPacket(boolean enabled) {
    public DodgeSettingPacket(FriendlyByteBuf buf) { this(ServerboundAction.readFinalFlag(buf)); }
    public void encode(FriendlyByteBuf buf) { buf.writeBoolean(enabled); }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        var ctx = supplier.get();
        var player = ServerboundAction.currentSender(ctx);
        if (player != null) player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
            if (data.isDodgeEnabled() != enabled) {
                data.setDodgeEnabled(enabled);
                if (!enabled) ServerDodge.disable(player);
            }
            CapabilityEvents.syncToClient(player);
        });
        ctx.setPacketHandled(true);
    }
}
