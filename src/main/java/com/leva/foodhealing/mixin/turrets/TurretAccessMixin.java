package com.leva.foodhealing.mixin.turrets;
import com.leva.foodhealing.compat.turrets.TurretAccess;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
@Pseudo
@Mixin(targets="com.entropy.tacz_turrets.turret.TurretEntity",remap=false)
public abstract class TurretAccessMixin implements TurretAccess {
    @Shadow public UUID owner;
    @Shadow public abstract boolean isSentry();
    @Shadow public abstract boolean usesMagazine();
    @Shadow public abstract boolean hasInfiniteAmmo();
    @Shadow public abstract ItemStack getGunStack();
    public UUID foodhealing$owner(){return owner;}
    public boolean foodhealing$sentry(){return isSentry();}
    public boolean foodhealing$finiteMagazine(){return usesMagazine()&&!hasInfiniteAmmo();}
    public ItemStack foodhealing$gun(){return getGunStack();}
}
