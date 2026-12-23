package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo
@Mixin(targets="umpaz.brewinandchewin.common.block.entity.KegBlockEntity",remap=false)
public abstract class KegDrinkMixin {
    @Shadow @Final private FluidTank fluidTank;
    @Inject(method="canFerment",at=@At("HEAD"),cancellable=true)
    private void foodhealing$ready(@Coerce Object recipe,@Coerce Object station,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> ci) {
        if (((BlockEntity)station).getPersistentData().contains(StationPortions.DRINK)) ci.setReturnValue(false);
    }
    @Inject(method="fermentingTick",at=@At("RETURN"))
    private static void foodhealing$output(net.minecraft.world.level.Level world,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,@Coerce Object station,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        StationPortions.refill((BlockEntity)station,((KegDrinkMixin)station).fluidTank);
    }
    @Inject(method={"writeMeal","writeDrink"},at=@At("RETURN"))
    private void foodhealing$pack(net.minecraft.nbt.CompoundTag tag,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.nbt.CompoundTag> ci) {
        StationPortions.pack((BlockEntity)(Object)this,ci.getReturnValue());
    }
    @Redirect(method="processFermenting",at=@At(value="INVOKE",target="Lnet/minecraftforge/fluids/capability/templates/FluidTank;setFluid(Lnet/minecraftforge/fluids/FluidStack;)V"))
    private void foodhealing$finish(FluidTank tank, FluidStack result) {
        StationPortions.finishDrink((BlockEntity)(Object)this,tank,result,"brewinandchewin:keg_pouring");
    }
}
