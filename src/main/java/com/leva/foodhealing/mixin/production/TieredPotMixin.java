package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.world.level.block.entity.BlockEntity;
@Pseudo
@Mixin(targets = "com.ultramega.botanypotstiers.block.TieredBlockEntityBotanyPot", remap = false)
public abstract class TieredPotMixin {
    @Redirect(method = "tickPot", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lcom/ultramega/botanypotstiers/block/TieredBlockEntityBotanyPot;harvestDelay:I", ordinal = 0))
    private static void foodhealing$wait(@Coerce Object instance, int remaining) {
        ((PotAccess)instance).foodhealing$delay(remaining);
    }

    @Redirect(method = "tickPot", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lcom/ultramega/botanypotstiers/block/TieredBlockEntityBotanyPot;growthTime:I", ordinal = 0))
    private static void foodhealing$grow(@Coerce Object instance, int next) {
        var pot = (PotAccess)instance;
        long rank = MassProduction.shared(((BlockEntity)instance).getLevel());
        int previous = pot.getGrowthTime();
        int progress = next;
        if (rank > 0 && next > previous) {
            int required = ((PotAccess.Inventory)pot.getInventory()).getRequiredGrowthTime();
            progress = MassProduction.progress(previous, next - previous, required, rank);
        }
        pot.foodhealing$growth(progress);
    }

    @Unique private HarvestYield.PotBatch foodhealing$tieredBeforeCount;
    @Inject(method="attemptAutoHarvest", at=@At("HEAD"))
    private void foodhealing$startHarvest(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        foodhealing$tieredBeforeCount = HarvestYield.beforePot((BlockEntity)(Object)this);
    }

    @ModifyArg(method="attemptAutoHarvest", index=1, require=0, at=@At(value="INVOKE",
            target="Lnet/darkhax/bookshelf/api/inventory/ContainerInventoryAccess;insert(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;ZZ)Lnet/minecraft/world/item/ItemStack;"))
    private net.minecraft.world.item.ItemStack foodhealing$TieredPotMixinOffer(int slot, net.minecraft.world.item.ItemStack result,
            net.minecraft.core.Direction side, boolean execute, boolean validate) {
        if (foodhealing$tieredBeforeCount != null) foodhealing$tieredBeforeCount.observe(slot,result);
        return result;
    }

    @Inject(method="attemptAutoHarvest", at=@At("RETURN"))
    private void foodhealing$endHarvest(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        var previous = foodhealing$tieredBeforeCount;
        foodhealing$tieredBeforeCount = null;
        if (cir.getReturnValueZ()) HarvestYield.afterPot((BlockEntity)(Object)this, previous);
    }

    @Inject(method="tickPot", at=@At("HEAD"))
    private static void foodhealing$refill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                    net.minecraft.world.level.block.state.BlockState state, @Coerce Object pot,
                    org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!level.isClientSide) HarvestYield.refillPot((BlockEntity)pot);
    }
}
