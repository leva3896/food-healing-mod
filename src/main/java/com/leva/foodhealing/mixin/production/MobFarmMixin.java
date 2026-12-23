package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo
@Mixin(targets = "de.markusbordihn.easymobfarm.block.entity.MobFarmBlockEntity", remap = false)
public abstract class MobFarmMixin {
    @Shadow private int farmProgress;
    @Shadow @Final private int processingDelay;
    @Unique private long foodhealing$lastAdvance = Long.MIN_VALUE;
    @Redirect(method = "serverTick", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETFIELD,
            target = "Lde/markusbordihn/easymobfarm/block/entity/MobFarmBlockEntity;processingDelay:I"))
    private static int foodhealing$phase(@Coerce Object farm) {
        var entity = (BlockEntity)farm;
        int phase = ((MobFarmMixin)farm).processingDelay;
        long rank = MassProduction.shared(entity.getLevel());
        if (rank >= 100 && ProductionBudget.take(entity)) return (int)(entity.getLevel().getGameTime() % 20);
        return phase;
    }
    @Inject(method = "getEffectiveFarmProgressionSpeed", at = @At("RETURN"), cancellable = true)
    private static void foodhealing$speed(@Coerce Object farm, java.util.List<?> upgrades, CallbackInfoReturnable<Integer> cir) {
        var entity = (BlockEntity)farm;
        int previous = ((MobFarmMixin)farm).farmProgress;
        int step = cir.getReturnValue();
        long rank = MassProduction.shared(entity.getLevel());
        if (rank <= 0 || step <= 0) return;
        var state = (MobFarmMixin)farm;
        long now = entity.getLevel().getGameTime();
        long elapsed = state.foodhealing$lastAdvance == Long.MIN_VALUE ? 20 : Math.max(1, Math.min(20, now - state.foodhealing$lastAdvance));
        state.foodhealing$lastAdvance = now;
        int increase = MassProduction.progress(previous, step, Integer.MAX_VALUE, rank) - previous;
        if (rank >= 100 && elapsed < 20) increase = (int)((long)increase * elapsed / 20);
        cir.setReturnValue(increase);
    }

    @Shadow public abstract int getNumberOfOutputSlots();
    @Shadow private void storeItemInOutputSlot(net.minecraft.world.item.ItemStack item) { throw new AssertionError(); }

    @Redirect(method="handleLootDrops", at=@At(value="INVOKE",
            target="Lde/markusbordihn/easymobfarm/block/entity/MobFarmBlockEntity;storeItemInOutputSlot(Lnet/minecraft/world/item/ItemStack;)V"))
    private void foodhealing$rolled(@Coerce Object farm, net.minecraft.world.item.ItemStack item) {
        // Post-filter, post-lucky-roll, once per real drop. Buffer drains never pass this site.
        if (HarvestYield.deferFarm((BlockEntity)farm,item,getNumberOfOutputSlots())) return;
        var committed = item.copy();
        storeItemInOutputSlot(item);
        HarvestYield.farm((BlockEntity)farm, committed);
    }

    @Inject(method="serverTick", at=@At("RETURN"))
    private static void foodhealing$refill(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state, @Coerce Object farm,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        HarvestYield.refillFarm((BlockEntity)farm, ((MobFarmMixin)farm).getNumberOfOutputSlots());
    }
}
