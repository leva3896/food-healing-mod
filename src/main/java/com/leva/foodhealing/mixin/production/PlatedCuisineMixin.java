package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="dev.xkmc.cuisinedelight.content.item.PlateItem",remap=false)
public abstract class PlatedCuisineMixin {
    @Inject(method="giveBack",at=@At("HEAD"))
    private void foodhealing$plate(ItemStack dish,@Coerce Object food,@Coerce Object target,CallbackInfo ci) {
        if (!dish.isEdible() || !(target instanceof StationPortions.PlatingTarget input)
                || !(input.foodhealing$customer() instanceof ServerPlayer p)) return;
        PreparedFood.storePlated(p,dish,new ItemStack((Item)(Object)this),MassProduction.shared(p.level()), "cuisinedelight:plate_cuisine");
    }
}
