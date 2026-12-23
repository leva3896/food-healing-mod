package com.leva.foodhealing.mixin.turrets;
import com.leva.foodhealing.compat.turrets.TurretAuthority;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo
@Mixin(targets="com.tacz.guns.item.ModernKineticGunScriptAPI",remap=false)
public abstract class TurretBulletSpawnMixin {
    @Shadow private LivingEntity shooter;
    @Shadow private ItemStack itemStack;
    @Redirect(method="lambda$shootOnce$2",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"),require=1)
    private boolean foodhealing$nativeTurretShot(Level level,Entity bullet){return TurretAuthority.spawn(level,bullet,shooter,itemStack);}
}
