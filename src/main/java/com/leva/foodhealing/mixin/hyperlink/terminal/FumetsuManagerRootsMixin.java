package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.*;
import com.leva.foodhealing.compat.hyperlink.FumetsuRegistrationRoots;
@Mixin(targets="net.minecraft.world.level.entity.PersistentEntitySectionManager",remap=false,priority=600)
public abstract class FumetsuManagerRootsMixin implements FumetsuRegistrationRoots.ManagerAccess {
 @Shadow(remap=false) private net.minecraft.world.level.entity.EntityLookup<?> f_157494_;
 public net.minecraft.world.level.entity.EntityLookup<?> foodhealing$terminalLookup(){return f_157494_;}
}
