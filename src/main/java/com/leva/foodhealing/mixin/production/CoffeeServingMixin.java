package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.MassProduction;
import com.leva.foodhealing.production.PreparedFood;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets={"club.someoneice.cofe_delight.common.block.CoffeeMokaPot",
        "club.someoneice.cofe_delight.common.block.CoffeeCuccumelaPot",
        "club.someoneice.cofe_delight.common.block.CoffeeTurkeyPot"},remap=false)
public abstract class CoffeeServingMixin {
    @Group(name="serve",min=1,max=1)
    @Redirect(method="m_6227_",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;m_36356_(Lnet/minecraft/world/item/ItemStack;)Z"),require=0)
    private boolean foodhealing$mapped(Player player, ItemStack drink) { return foodhealing$serve(player,drink); }
    @Group(name="serve",min=1,max=1)
    @Redirect(method="use",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;addItem(Lnet/minecraft/world/item/ItemStack;)Z"),require=0)
    private boolean foodhealing$named(Player player, ItemStack drink) { return foodhealing$serve(player,drink); }
    @Unique private boolean foodhealing$serve(Player player, ItemStack drink) {
        ItemStack unit=drink.copyWithCount(1);
        boolean success=player.addItem(drink);
        if(success && player instanceof ServerPlayer server) {
            var resultId=ForgeRegistries.ITEMS.getKey(unit.getItem());
            if(resultId==null || !resultId.getNamespace().equals("coffee_delight")) return success;
            String variant=resultId.getPath();
            if(!variant.startsWith("cup_") && !variant.startsWith("mug_")) return success;
            var cup=ForgeRegistries.ITEMS.getValue(new ResourceLocation("coffee_delight",variant.startsWith("cup_")?"coffee_cup":"coffee_mug"));
            if(cup!=null) PreparedFood.storePlated(server,unit,new ItemStack(cup),MassProduction.shared(server.level()),"coffee_delight:coffee_pot");
        }
        return success;
    }
}
