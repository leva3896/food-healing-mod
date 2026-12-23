package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo
@Mixin(targets="umpaz.brewinandchewin.common.crafting.KegPouringRecipe",remap=false)
public abstract class KegServingMixin implements StationPortions.Pouring {
    @Shadow public abstract net.minecraft.world.level.material.Fluid getRawFluid();
    public net.minecraft.world.level.material.Fluid foodhealing$fluid() { return getRawFluid(); }
}
