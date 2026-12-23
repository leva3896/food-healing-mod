package com.leva.foodhealing.mixin.industry;

import com.leva.foodhealing.production.industry.TurbineStock;
import mekanism.api.IContentsListener;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.common.lib.multiblock.MultiblockData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mekanism.generators.common.content.turbine.TurbineMultiblockData", remap=false)
public abstract class TurbineVentMixin implements TurbineStock.Outlet {
    @Shadow public IExtendedFluidTank ventTank;
    @Unique private TurbineStock foodhealing$account;

    @Override public TurbineStock foodhealing$stock() { return foodhealing$account; }
    @Override public IExtendedFluidTank foodhealing$vent() { return ventTank; }

    @ModifyArg(method="<init>", index=3, require=0, at=@At(value="INVOKE",
            target="Lmekanism/common/capabilities/fluid/VariableCapacityFluidTank;output(Lmekanism/common/lib/multiblock/MultiblockData;Ljava/util/function/IntSupplier;Ljava/util/function/Predicate;Lmekanism/api/IContentsListener;)Lmekanism/common/capabilities/fluid/VariableCapacityFluidTank;"))
    private IContentsListener foodhealing$meter(IContentsListener original) {
        foodhealing$account = new TurbineStock();
        return () -> {
            foodhealing$account.changed((MultiblockData)(Object)this, ventTank);
            original.onContentsChanged();
        };
    }
}
