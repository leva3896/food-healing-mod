package com.leva.foodhealing.mixin;

import java.util.List;
import com.leva.foodhealing.production.YieldLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class YieldDropMixin {
    @Inject(method="getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;", at=@At("RETURN"))
    private static void foodhealing$mined(BlockState state, ServerLevel level, BlockPos pos, BlockEntity be,
                                          Entity entity, ItemStack tool, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (be != null && be.isRemoved()) YieldLedger.markDrop(level, be, cir.getReturnValue());
    }

    @Inject(method="getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)Ljava/util/List;", at=@At("RETURN"))
    private static void foodhealing$removed(BlockState state, ServerLevel level, BlockPos pos, BlockEntity be,
                                            CallbackInfoReturnable<List<ItemStack>> cir) {
        if (be != null && be.isRemoved()) YieldLedger.markDrop(level, be, cir.getReturnValue());
    }
}
