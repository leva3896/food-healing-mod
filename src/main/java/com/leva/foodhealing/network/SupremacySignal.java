package com.leva.foodhealing.network;

import com.leva.foodhealing.Supremacy;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Tracking clients receive presentation state only, never another player's capability. */
public record SupremacySignal(int entity, boolean enabled) {
    public SupremacySignal(FriendlyByteBuf b) { this(b.readVarInt(), b.readBoolean()); }
    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(entity);
        b.writeBoolean(enabled);
    }
    public void handle(Supplier<NetworkEvent.Context> context) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null && level.getEntity(entity) instanceof Supremacy.View view)
            view.foodhealing$showSupremacy(enabled);
        context.get().setPacketHandled(true);
    }
}
