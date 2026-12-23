package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.*;
import com.leva.foodhealing.compat.hyperlink.FumetsuRegistrationRoots;
@Mixin(targets="net.minecraft.server.level.ServerLevel",remap=false,priority=600)
public abstract class FumetsuLevelRootsMixin implements FumetsuRegistrationRoots.LevelAccess {
 @Shadow(remap=false) private net.minecraft.world.level.entity.PersistentEntitySectionManager<?> f_143244_;
 public net.minecraft.world.level.entity.PersistentEntitySectionManager<?> foodhealing$terminalManager(){return f_143244_;}
}
