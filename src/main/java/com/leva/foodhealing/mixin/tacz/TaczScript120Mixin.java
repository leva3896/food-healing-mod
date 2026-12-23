package com.leva.foodhealing.mixin.tacz;

import com.leva.foodhealing.compat.Tacz120Shape;
import com.leva.foodhealing.compat.tacz.TaczAmmoAdapter;
import com.leva.foodhealing.compat.turrets.TurretAuthority;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inside the native guarded supplier, after GunFireEvent; its guard and pellet loop remain intact. */
@Pseudo
@Mixin(targets = "com.tacz.guns.item.ModernKineticGunScriptAPI", remap = false)
public abstract class TaczScript120Mixin {
    @Shadow private LivingEntity shooter;
    @Shadow private ItemStack itemStack;
    @Redirect(method = Tacz120Shape.SHOT, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/item/ModernKineticGunScriptAPI;reduceAmmoOnce()Z"), require = 1)
    private boolean foodhealing$consumeShot120(ModernKineticGunScriptAPI api) {
        return TaczAmmoAdapter.consumeShot(api, itemStack);
    }
    @Redirect(method = Tacz120Shape.SHOT, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;hasHeatData()Z"), require = 1)
    private boolean foodhealing$shotHeat120(GunData data) {
        return TaczAmmoAdapter.level(shooter, itemStack) <= 0 && data.hasHeatData();
    }
    @Inject(method = "handleShootHeat", at = @At("HEAD"), cancellable = true, require = 1)
    private void foodhealing$directHeat120(CallbackInfo ci) {
        if (TaczAmmoAdapter.level(shooter, itemStack) > 0) ci.cancel();
    }
    @Redirect(method = Tacz120Shape.SHOT, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"), require = 1)
    private boolean foodhealing$nativeTurretShot120(Level level, Entity bullet) {
        return TurretAuthority.spawn(level, bullet, shooter, itemStack);
    }
}
