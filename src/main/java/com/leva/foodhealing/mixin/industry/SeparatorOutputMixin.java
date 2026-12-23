package com.leva.foodhealing.mixin.industry;

import com.leva.foodhealing.production.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.math.BigInteger;

@Pseudo
@Mixin(targets="com.shikateroken.heavy_water_separator.tile.TileEntityDTHWS",remap=false)
public abstract class SeparatorOutputMixin {
    @Shadow @Final public FluidTank outputTank;

    @Inject(method="tick",at=@At("HEAD"))
    private void foodhealing$refill(CallbackInfo ci) {
        var be = (BlockEntity)(Object)this;
        if (be.getLevel() instanceof ServerLevel level && YieldLedger.get(level).needed(be))
            foodhealing$pay(be,level);
    }

    @Unique private void foodhealing$pay(BlockEntity be,ServerLevel level) {
        var book = YieldLedger.get(level);
        book.flush(book.resume(be),4,(k,n) -> {
            if (!"heavy".equals(k.kind())) return BigInteger.ZERO;
            var fluid = FluidStack.loadFluidStackFromNBT(k.material().copy());
            if (fluid.isEmpty()) return BigInteger.ZERO;
            int max = Math.max(0,outputTank.getSpace());
            if (max==0) return BigInteger.ZERO;
            fluid.setAmount(n.min(BigInteger.valueOf(max)).intValueExact());
            int paid=outputTank.fill(fluid,FluidAction.EXECUTE);
            if (paid>0) be.setChanged();
            return BigInteger.valueOf(paid);
        });
    }

    @Redirect(method="tick",at=@At(value="INVOKE",ordinal=1,
            target="Lnet/minecraftforge/fluids/capability/templates/FluidTank;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int foodhealing$product(FluidTank tank, FluidStack result, FluidAction action) {
        int accepted = tank.fill(result,action);
        var be = (BlockEntity)(Object)this;
        if (accepted>0 && action.execute() && tank==outputTank && be.getLevel() instanceof ServerLevel level) {
            long rank=IndustrialYield.shared(level);
            if (rank>0) {
                var tag=new FluidStack(result,1).writeToNBT(new net.minecraft.nbt.CompoundTag());
                YieldLedger.get(level).credit(YieldLedger.Site.at(be),new YieldLedger.Product("heavy",0,tag),
                        YieldBatch.extra(BigInteger.valueOf(accepted),rank));
                foodhealing$pay(be,level);
            }
        }
        return accepted;
    }
}
