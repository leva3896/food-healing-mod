package com.leva.foodhealing.mixin.trialmonolith;

import com.leva.foodhealing.compat.InvaderChunkLifecycle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.LevelCallback;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PersistentEntitySectionManager.class, remap = false)
public abstract class InvaderChunkManagerMixin {
    @Redirect(method = "m_157585_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/entity/EntityAccess;m_142467_(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"),
            require = 1, expect = 1, allow = 1)
    private void foodhealing$nativeChunkDetach(EntityAccess target, Entity.RemovalReason reason) {
        InvaderChunkLifecycle.unload(target, reason, () -> target.setRemoved(reason));
    }

    @Redirect(method = "m_157580_", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/entity/LevelCallback;m_141981_(Ljava/lang/Object;)V"),
            require = 1, expect = 1, allow = 1)
    private void foodhealing$nativeTrackingEnd(LevelCallback<EntityAccess> callback, Object target) {
        EntityAccess entity = (EntityAccess) target;
        InvaderChunkLifecycle.trackingEnd(entity, () -> callback.onTrackingEnd(entity));
    }
}
