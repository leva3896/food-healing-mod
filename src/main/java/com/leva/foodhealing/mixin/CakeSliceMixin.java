package com.leva.foodhealing.mixin;

import com.leva.foodhealing.FoodDataOwner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** This one vanilla call is an actual bite. Generic FoodData.eat(int,float) can
 * also be used by hunger effects, and must remain outside the meal multiplier. */
@Mixin(CakeBlock.class)
abstract class CakeSliceMixin {
    @Redirect(method="eat",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V"),require=0,allow=1)
    private static void foodhealing$slice(FoodData food,int amount,float saturation,LevelAccessor level,
                                            BlockPos pos,BlockState state,Player player) {
        ((FoodDataOwner)food).foodhealing$consumeSlice(player,amount,saturation);
    }
}
