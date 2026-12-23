package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.world.level.block.entity.BlockEntity;
@Pseudo
@Mixin(targets = "net.darkhax.botanypots.block.BlockEntityBotanyPot", remap = false)
public abstract class BotanyPotMixin implements PotAccess {
    @Shadow protected int growthTime;
    @Shadow protected int harvestDelay;
    public void foodhealing$delay(int remaining) {
        long rank = MassProduction.shared(((BlockEntity)(Object)this).getLevel());
        if (remaining > 0 && rank > 0 && ProductionBudget.take((BlockEntity)(Object)this))
            remaining -= (int)Math.min(remaining, 4L * Math.min(rank, remaining));
        harvestDelay = remaining;
    }
    public void foodhealing$growth(int value) { growthTime = value; }

    @Redirect(method = "tickPot", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lnet/darkhax/botanypots/block/BlockEntityBotanyPot;harvestDelay:I", ordinal = 0))
    private static void foodhealing$wait(@Coerce Object instance, int remaining) {
        ((PotAccess)instance).foodhealing$delay(remaining);
    }

    @Redirect(method = "tickPot", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.PUTFIELD,
            target = "Lnet/darkhax/botanypots/block/BlockEntityBotanyPot;growthTime:I", ordinal = 0))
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

    @Unique private HarvestYield.PotBatch foodhealing$BeforeCount;
    @Inject(method="attemptAutoHarvest", at=@At("HEAD"))
    private void foodhealing$startHarvest(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        foodhealing$BeforeCount = HarvestYield.beforePot((BlockEntity)(Object)this);
    }

    @ModifyArg(method="attemptAutoHarvest", index=1, require=0, at=@At(value="INVOKE",
            target="Lnet/darkhax/bookshelf/api/inventory/ContainerInventoryAccess;insert(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;ZZ)Lnet/minecraft/world/item/ItemStack;"))
    private net.minecraft.world.item.ItemStack foodhealing$BotanyPotMixinOffer(int slot, net.minecraft.world.item.ItemStack result,
            net.minecraft.core.Direction side, boolean execute, boolean validate) {
        if (foodhealing$BeforeCount != null) foodhealing$BeforeCount.observe(slot,result);
        return result;
    }

    @Inject(method="attemptAutoHarvest", at=@At("RETURN"))
    private void foodhealing$endHarvest(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        var previous = foodhealing$BeforeCount;
        foodhealing$BeforeCount = null;
        if (cir.getReturnValueZ()) HarvestYield.afterPot((BlockEntity)(Object)this, previous);
    }

    @Inject(method="tickPot", at=@At("HEAD"))
    private static void foodhealing$refill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
                    net.minecraft.world.level.block.state.BlockState state, @Coerce Object pot,
                    org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!level.isClientSide) HarvestYield.refillPot((BlockEntity)pot);
    }
}
