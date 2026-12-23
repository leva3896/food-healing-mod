package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets = "net.darkhax.botanypots.block.inv.BotanyPotContainer", remap = false)
public abstract class PotInventoryMixin implements PotAccess.Inventory {

}
