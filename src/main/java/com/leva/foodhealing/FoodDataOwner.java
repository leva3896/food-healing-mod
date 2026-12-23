package com.leva.foodhealing;
import net.minecraft.world.entity.player.Player;
/** Runtime-only owner binding; never serialized. */
public interface FoodDataOwner {
    void foodhealing$bind(Player player);
    void foodhealing$consumeSlice(Player player,int nutrition,float saturation);
}

