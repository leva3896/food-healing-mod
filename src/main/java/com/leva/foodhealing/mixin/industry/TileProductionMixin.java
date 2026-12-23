package com.leva.foodhealing.mixin.industry;

import com.leva.foodhealing.production.industry.MekYield;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** The native machine tick supplies the correct dimension and owning controller to recipe handlers. */
@Pseudo
@Mixin(targets="mekanism.common.tile.base.TileEntityMekanism",remap=false)
public abstract class TileProductionMixin {
    @Shadow protected abstract void onUpdateServer();

    @Redirect(method="tickServer", at=@At(value="INVOKE",
            target="Lmekanism/common/tile/base/TileEntityMekanism;onUpdateServer()V"))
    private static void foodhealing$runMachine(@Coerce Object self) {
        BlockEntity previous = MekYield.enter((BlockEntity)self);
        try {
            MekYield.refill((BlockEntity)self);
            MekYield.stage();
            ((TileProductionMixin)self).onUpdateServer();
            MekYield.settle();
        } finally {
            MekYield.leave(previous);
        }
    }
}
