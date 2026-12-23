package com.leva.foodhealing.mixin.hyperlink.terminal;
import com.leva.foodhealing.compat.hyperlink.FumetsuTerminalBridge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.*;
@Pseudo @Mixin(targets="com.sakurafuld.hyperdaimc.content.hyper.fumetsu.FumetsuEntity",remap=false,priority=600)
public abstract class FumetsuTerminalLifecycleMixin {
 @WrapMethod(method="m_6667_(Lnet/minecraft/world/damagesource/DamageSource;)V")
 private void foodhealing$terminalDeath(DamageSource source,Operation<Void> original){
  if(FumetsuTerminalBridge.terminalKnown(this))return;
  try(var call=FumetsuTerminalBridge.enterNativeDeath(this,source)){original.call(source);if(call!=null)call.returned();}
 }
 @WrapMethod(method="fumetsuTick()V")
 private void foodhealing$terminalLoadBeforeTick(Operation<Void> original){FumetsuTerminalBridge.finishLoad(this);original.call();}
 @WrapMethod(method="m_7380_(Lnet/minecraft/nbt/CompoundTag;)V")
 private void foodhealing$terminalSave(CompoundTag tag,Operation<Void> original){original.call(tag);FumetsuTerminalBridge.save(this,tag);}
 @WrapMethod(method="m_7378_(Lnet/minecraft/nbt/CompoundTag;)V")
 private void foodhealing$terminalLoad(CompoundTag tag,Operation<Void> original){FumetsuTerminalBridge.load(this,tag);original.call(tag);}
}
