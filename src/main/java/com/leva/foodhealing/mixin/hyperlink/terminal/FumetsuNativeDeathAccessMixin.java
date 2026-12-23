package com.leva.foodhealing.mixin.hyperlink.terminal;
import com.leva.foodhealing.compat.hyperlink.FumetsuTerminalBridge;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
@Mixin(value=LivingEntity.class,remap=false,priority=600)
public abstract class FumetsuNativeDeathAccessMixin implements FumetsuTerminalBridge.NativeAccess {
 @Shadow(remap=false) protected boolean f_20890_;
 public boolean foodhealing$nativeDead(){return f_20890_;}
 @Shadow(remap=false) public int f_20919_;
 public int foodhealing$nativeDeathTime(){return f_20919_;}
}
