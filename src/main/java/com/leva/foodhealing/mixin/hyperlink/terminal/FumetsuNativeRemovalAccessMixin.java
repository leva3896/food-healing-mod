package com.leva.foodhealing.mixin.hyperlink.terminal;
import com.leva.foodhealing.compat.hyperlink.FumetsuTerminalBridge;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.*;
@Mixin(value=Entity.class,remap=false,priority=600)
public abstract class FumetsuNativeRemovalAccessMixin implements FumetsuTerminalBridge.RemovalAccess {
 @Shadow(remap=false) private Entity.RemovalReason f_146795_;
 public Entity.RemovalReason foodhealing$nativeRemovalReason(){return f_146795_;}
}
