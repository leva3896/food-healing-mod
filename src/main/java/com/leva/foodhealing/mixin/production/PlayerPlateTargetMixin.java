package com.leva.foodhealing.mixin.production;
import com.leva.foodhealing.production.StationPortions;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="dev.xkmc.cuisinedelight.content.item.PlateItem$PlayerTarget",remap=false)
public abstract class PlayerPlateTargetMixin implements StationPortions.PlatingTarget {
    @Shadow public abstract net.minecraft.world.entity.player.Player player();
    public Player foodhealing$customer() { return player(); }
}
