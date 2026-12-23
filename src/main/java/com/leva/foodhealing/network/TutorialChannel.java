package com.leva.foodhealing.network;

import com.leva.foodhealing.FoodHealingMod;
import com.leva.foodhealing.client.TutorialOverlay;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Optional presentation channel. Completion affects only the sender's own guide. */
public final class TutorialChannel {
    private static final String OPENED = "foodhealing:opened_skills_screen";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FoodHealingMod.MODID, "tutorial"), () -> "1",
            NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1"));

    private record Status(boolean pending) {}
    private record Opened() {}

    private TutorialChannel() {}

    public static void register() {
        CHANNEL.messageBuilder(Status.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> buf.writeBoolean(msg.pending()))
                .decoder(buf -> new Status(buf.readBoolean()))
                .consumerMainThread((msg, supplier) -> {
                    var origin = supplier.get().getNetworkManager();
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> TutorialOverlay.receive(origin, msg.pending()));
                }).add();
        CHANNEL.messageBuilder(Opened.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {}).decoder(buf -> {
                    ServerboundAction.requireEnd(buf);
                    return new Opened();
                })
                .consumerMainThread((msg, supplier) -> {
                    ServerPlayer player = ServerboundAction.currentSender(supplier.get());
                    if (player == null) return;
                    CompoundTag data = player.getPersistentData();
                    CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
                    if (!persisted.getBoolean(OPENED)) {
                        persisted.putBoolean(OPENED, true);
                        data.put(Player.PERSISTED_NBT_TAG, persisted);
                    }
                }).add();
    }

    public static void sendStatus(ServerPlayer player) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) {
            boolean opened = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(OPENED);
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Status(!opened));
        }
    }

    public static void reportOpened() {
        CHANNEL.sendToServer(new Opened());
    }
}
