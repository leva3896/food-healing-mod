package com.leva.foodhealing.network;

import com.leva.foodhealing.FoodHealingMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.Connection;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "17";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(FoodHealingMod.MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );

    // Capability only, never a client-supplied speed or a new play payload.
    private static final ResourceLocation ROLL_PACE = new ResourceLocation(FoodHealingMod.MODID, "roll_pace");
    private static final String PACE_VERSION = "1";

    static {
        NetworkRegistry.newSimpleChannel(ROLL_PACE, () -> PACE_VERSION,
                NetworkRegistry.acceptMissingOr(PACE_VERSION), NetworkRegistry.acceptMissingOr(PACE_VERSION));
    }

    public static boolean hasRollPace(Connection connection) {
        if (connection.isMemoryConnection()) return true;
        // isRemotePresent also accepts the play-stage registration list. That list
        // can echo the server's own channels, even from a legacy Forge client.
        // Only trust the version the peer actually offered during the FML login.
        var peer = NetworkHooks.getConnectionData(connection);
        return peer != null && PACE_VERSION.equals(peer.getChannels().get(ROLL_PACE));
    }

    public static void register() {
        int id = 0;
        INSTANCE.messageBuilder(ShokugiSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ShokugiSyncPacket::encode).decoder(ShokugiSyncPacket::new)
                .consumerNetworkThread(ShokugiSyncPacket::handle).add();
        INSTANCE.messageBuilder(FoodDiversitySyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FoodDiversitySyncPacket::encode).decoder(FoodDiversitySyncPacket::new)
                .consumerNetworkThread(FoodDiversitySyncPacket::handle).add();
        INSTANCE.messageBuilder(PurchaseSkillPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PurchaseSkillPacket::encode).decoder(PurchaseSkillPacket::new)
                .consumerMainThread(PurchaseSkillPacket::handle).add();
        INSTANCE.messageBuilder(PurchaseBaseStatPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PurchaseBaseStatPacket::encode).decoder(PurchaseBaseStatPacket::new)
                .consumerMainThread(PurchaseBaseStatPacket::handle).add();
        INSTANCE.messageBuilder(ToggleSkillPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleSkillPacket::encode).decoder(ToggleSkillPacket::new)
                .consumerMainThread(ToggleSkillPacket::handle).add();
        INSTANCE.messageBuilder(SatisfactionDecisionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SatisfactionDecisionPacket::encode).decoder(SatisfactionDecisionPacket::new)
                .consumerMainThread(SatisfactionDecisionPacket::handle).add();
        INSTANCE.messageBuilder(TaczBoltStatePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TaczBoltStatePacket::encode).decoder(TaczBoltStatePacket::new)
                .consumerMainThread(TaczBoltStatePacket::handle).add();
        INSTANCE.messageBuilder(TimeStopLeasePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TimeStopLeasePacket::encode).decoder(TimeStopLeasePacket::new)
                .consumerNetworkThread(TimeStopLeasePacket::handle).add();
        INSTANCE.messageBuilder(CrossbowSettingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CrossbowSettingPacket::encode).decoder(CrossbowSettingPacket::new)
                .consumerMainThread(CrossbowSettingPacket::handle).add();
        INSTANCE.messageBuilder(CrossbowUseIntentPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CrossbowUseIntentPacket::encode).decoder(CrossbowUseIntentPacket::new)
                .consumerMainThread(CrossbowUseIntentPacket::handle).add();
        INSTANCE.messageBuilder(DodgeInput.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DodgeInput::encode).decoder(DodgeInput::new).consumerMainThread(DodgeInput::handle).add();
        INSTANCE.messageBuilder(DodgeMotion.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DodgeMotion::encode).decoder(DodgeMotion::new).consumerMainThread(DodgeMotion::handle).add();
        INSTANCE.messageBuilder(DodgeSettingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DodgeSettingPacket::encode).decoder(DodgeSettingPacket::new)
                .consumerMainThread(DodgeSettingPacket::handle).add();
        INSTANCE.messageBuilder(SupremacySignal.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SupremacySignal::encode).decoder(SupremacySignal::new)
                .consumerMainThread(SupremacySignal::handle).add();
    }
}
