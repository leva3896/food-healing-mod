package com.leva.foodhealing.mixin.hyperlink.terminal;
import org.spongepowered.asm.mixin.*;
import com.leva.foodhealing.compat.hyperlink.FumetsuRegistrationRoots;
@Mixin(targets="net.minecraft.server.level.ChunkMap",remap=false,priority=600)
public abstract class FumetsuTrackingRootsMixin implements FumetsuRegistrationRoots.TrackingAccess {
 public it.unimi.dsi.fastutil.ints.Int2ObjectMap<?> foodhealing$terminalTracking(){throw new IllegalStateException("Unbound native root");}
}
