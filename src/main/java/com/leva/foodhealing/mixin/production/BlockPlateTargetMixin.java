package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="dev.xkmc.cuisinedelight.content.item.PlateItem$BlockTarget",remap=false)
public abstract class BlockPlateTargetMixin implements StationPortions.PlatingTarget {
    @Shadow public abstract net.minecraft.world.item.context.UseOnContext ctx();
    public Player foodhealing$customer() { return ctx().getPlayer(); }
}
