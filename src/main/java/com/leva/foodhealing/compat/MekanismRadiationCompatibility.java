package com.leva.foodhealing.compat;

import com.leva.foodhealing.PurificationMasteryController;
import com.leva.foodhealing.capability.ShokugiProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** No optional API in core signatures or static state. Server END follows all player END events. */
@Mod.EventBusSubscriber(modid = "foodhealing")
public final class MekanismRadiationCompatibility {
    private MekanismRadiationCompatibility() { }
    public static boolean eligible(ServerPlayer player) {
        var server = player.getServer();
        return server != null && server.isSameThread() && player.isAlive() && !player.isRemoved()
                && server.getPlayerList().getPlayer(player.getUUID()) == player
                && player.connection != null && player.connection.player == player
                && player.connection.connection.isConnected() && !player.hasDisconnected()
                && player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(data ->
                    // This existing schema-6 validator also retains malformed canonical input.
                    data.isCrossbowDataValid() && PurificationMasteryController.isEnabled(data)).orElse(false);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && MekanismRadiationGate.exact())
            com.leva.foodhealing.compat.mekanism.RadiationAdapter.tick(event.getServer());
    }
    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        if (MekanismRadiationGate.exact())
            com.leva.foodhealing.compat.mekanism.RadiationAdapter.close(event.getServer());
    }
}
