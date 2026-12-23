package com.leva.foodhealing.mixin;

import com.leva.foodhealing.production.YieldLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class YieldPlaceMixin {
    @Inject(method="updateCustomBlockEntityTag(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/BlockState;)Z", at=@At("RETURN"))
    private void foodhealing$placed(BlockPos pos, Level level, Player player, ItemStack item, BlockState state,
                                     CallbackInfoReturnable<Boolean> cir) {
        YieldLedger.placed(level, pos, item);
    }
}
