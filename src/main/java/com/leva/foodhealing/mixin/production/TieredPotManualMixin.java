package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.HarvestYield;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

@Pseudo
@Mixin(targets="com.ultramega.botanypotstiers.block.TieredBlockBotanyPot",remap=false)
public abstract class TieredPotManualMixin {
    @Redirect(method="m_6227_", at=@At(value="INVOKE",
            target="Lcom/ultramega/botanypotstiers/block/TieredBlockBotanyPot;m_49840_(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"))
    private void foodhealing$hand(Level world, BlockPos pos, ItemStack item) {
        HarvestYield.hand(world,pos,item);
    }

    @Inject(method="m_6227_",at=@At("HEAD"),cancellable=true)
    private void foodhealing$collect(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand,
                                      BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (hand==InteractionHand.MAIN_HAND && !player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()
                && HarvestYield.collect(world,pos,player)) cir.setReturnValue(InteractionResult.CONSUME);
    }
}
