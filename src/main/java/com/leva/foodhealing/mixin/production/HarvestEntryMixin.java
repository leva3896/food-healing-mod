package com.leva.foodhealing.mixin.production;

import com.leva.foodhealing.production.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets = "net.darkhax.botanypots.data.recipes.crop.HarvestEntry", remap = false)
public abstract class HarvestEntryMixin implements PotAccess.Entry {

}
