package com.leva.foodhealing.client;

import com.leva.foodhealing.CrossbowFullAutoController;
import com.leva.foodhealing.FoodHealingMod;
import com.leva.foodhealing.network.CrossbowUseIntentPacket;
import com.leva.foodhealing.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Uses the rebindable Use mapping. All shot authority remains on the server. */
@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID, value = Dist.CLIENT)
public final class ClientCrossbowInput {
    private static LocalPlayer actor;
    private static ClientLevel world;
    private static InteractionHand hand;
    private static int slot, keepalive;
    private static boolean blocked;
    private ClientCrossbowInput() { }
    public static boolean begin(InteractionHand usedHand, ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (!CrossbowFullAutoController.supportedWeapon(stack)) return false;
        if (blocked) return true;
        if (mc.player == null || mc.level == null || mc.screen != null || !mc.isWindowActive()
                || !mc.options.keyUse.isDown() || !CrossbowFullAutoController.enabled(mc.player)) return false;
        actor = mc.player; world = mc.level; hand = usedHand; slot = actor.getInventory().selected;
        keepalive = 0; blocked = true;
        // Send at END: the vanilla use packet is sent only AFTER Item.use returns.
        return true;
    }
    @SubscribeEvent public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && blocked) { event.setCanceled(true); event.setSwingHand(false); }
    }
    @SubscribeEvent public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        boolean down = mc.options.keyUse.isDown();
        boolean valid = actor != null && actor == mc.player && world == mc.level && mc.screen == null
                && mc.isWindowActive() && actor.isAlive() && !actor.isSpectator()
                && actor.getInventory().selected == slot
                && CrossbowFullAutoController.supportedWeapon(actor.getItemInHand(hand))
                && CrossbowFullAutoController.enabled(actor);
        if (actor != null && (!down || !valid)) {
            if (mc.getConnection() != null) PacketHandler.INSTANCE.sendToServer(new CrossbowUseIntentPacket(false));
            actor = null; world = null; hand = null; keepalive = 0;
        }
        if (!down) blocked = false;
        if (valid && down && actor != null && keepalive-- <= 0) {
            PacketHandler.INSTANCE.sendToServer(new CrossbowUseIntentPacket(true)); keepalive = 3;
        }
    }
}
