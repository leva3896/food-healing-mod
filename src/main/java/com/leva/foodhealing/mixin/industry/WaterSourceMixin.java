package com.leva.foodhealing.mixin.industry;

import com.leva.foodhealing.production.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import java.math.BigInteger;

/** Infinite MWGR sources already offer Integer.MAX_VALUE per side. Settle older
 * receipts against the next actual demand. Passive drains are withdrawals only. */
@Pseudo
@Mixin(targets="com.github.misosoupTgit.mwgr.block.FluidGeneratorBlockEntity",remap=false)
public abstract class WaterSourceMixin {
    @Redirect(method="lambda$serverTick$1",at=@At(value="INVOKE",
            target="Lnet/minecraftforge/fluids/capability/IFluidHandler;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int foodhealing$source(IFluidHandler destination, FluidStack fluid,IFluidHandler.FluidAction action) {
        int sent = destination.fill(fluid,action);
        var be = (BlockEntity)(Object)this;
        if (sent>0 && action.execute() && be.getLevel() instanceof ServerLevel level) {
            long rank=IndustrialYield.shared(level);
            var book=YieldLedger.get(level);
            if (rank==0 && book.empty()) return sent;
            var site=book.resume(be);
            var type = new YieldLedger.Product("source",0,new FluidStack(fluid,1).writeToNBT(new net.minecraft.nbt.CompoundTag()));
            int[] made = {sent};
            book.flush(site,2,(k,n) -> {
                if (!type.equals(k)) return BigInteger.ZERO;
                var used=n.min(BigInteger.valueOf(made[0]));
                made[0]-=used.intValueExact();
                return used;
            });
            book.credit(site,type,YieldBatch.extra(BigInteger.valueOf(made[0]),rank));
        }
        return sent;
    }
}
