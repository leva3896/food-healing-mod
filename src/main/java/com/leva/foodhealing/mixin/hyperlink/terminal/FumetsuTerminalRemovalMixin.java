package com.leva.foodhealing.mixin.hyperlink.terminal;
import com.leva.foodhealing.compat.hyperlink.FumetsuTerminalBridge;
import net.minecraft.world.entity.Entity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(value=Entity.class,remap=false,priority=600)
public abstract class FumetsuTerminalRemovalMixin {
 @WrapMethod(method="m_142467_(Lnet/minecraft/world/entity/Entity$RemovalReason;)V")
 private void foodhealing$terminalRemoved(Entity.RemovalReason reason,Operation<Void> original){try(var call=FumetsuTerminalBridge.enterRemoval(this)){original.call(reason);if(call!=null)call.returned();}}
}
