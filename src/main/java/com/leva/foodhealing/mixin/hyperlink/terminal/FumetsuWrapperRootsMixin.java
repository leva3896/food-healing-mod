package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.*;
import net.minecraft.world.level.entity.EntityLookup;
import com.leva.foodhealing.compat.hyperlink.FumetsuRegistrationRoots;
@Pseudo
@Mixin(targets="com.sakurafuld.hyperdaimc.api.mixin.EntityLookupWrapper",remap=false,priority=600)
public abstract class FumetsuWrapperRootsMixin implements FumetsuRegistrationRoots.WrapperAccess {
 @Shadow(remap=false) @Final private EntityLookup<?> o;
 public EntityLookup<?> foodhealing$terminalDelegate(){return o;}
}
