package com.leva.foodhealing.network;

import com.leva.foodhealing.CrossbowSetting;
import com.leva.foodhealing.CrossbowSettings;
import com.leva.foodhealing.capability.CapabilityEvents;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Only an ID and a boolean intent. The sender's capability is the sole write target. */
public record CrossbowSettingPacket(String settingId, boolean enabled) {
    public CrossbowSettingPacket(FriendlyByteBuf buffer) {
        this(buffer.readUtf(64), ServerboundAction.readFinalFlag(buffer));
    }


    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(settingId, 64);
        buffer.writeBoolean(enabled);
    }

    // Registered with consumerMainThread. No optimistic mutation or client-supplied identity.
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        var player = ServerboundAction.currentSender(context);
        if (player != null) player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
            CrossbowSetting setting = CrossbowSetting.byId(settingId);
            if (setting != null && CrossbowSettings.canEdit(data)) data.setCrossbowPreference(setting, enabled);
            // Accepted and rejected intents converge to the same canonical snapshot path.
            CapabilityEvents.syncToClient(player);
        });
        context.setPacketHandled(true);
    }
}
