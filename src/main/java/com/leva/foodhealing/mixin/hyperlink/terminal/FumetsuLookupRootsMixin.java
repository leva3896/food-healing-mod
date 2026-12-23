package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.*;
import com.leva.foodhealing.compat.hyperlink.FumetsuRegistrationRoots;
@Mixin(targets="net.minecraft.world.level.entity.EntityLookup",remap=false,priority=600)
public abstract class FumetsuLookupRootsMixin implements FumetsuRegistrationRoots.LookupAccess {
 // Hyperlink adds these fields during the same Mixin pass; bind only after merge.
 public java.util.Map<?,?> foodhealing$terminalUuids(){throw new IllegalStateException("Unbound native root");}
 public it.unimi.dsi.fastutil.ints.Int2ObjectMap<?> foodhealing$terminalIds(){throw new IllegalStateException("Unbound native root");}
}
