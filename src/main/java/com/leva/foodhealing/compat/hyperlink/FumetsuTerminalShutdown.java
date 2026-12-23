package com.leva.foodhealing.compat.hyperlink;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid="foodhealing")
public final class FumetsuTerminalShutdown {
 @SubscribeEvent public static void stopped(ServerStoppedEvent event){FumetsuTerminalBridge.serverStopped(event.getServer());}
}
