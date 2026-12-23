package com.leva.foodhealing.compat.turrets;

import com.leva.foodhealing.compat.AmmoConservationChance;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Exact finite-magazine turret path. Retains a real round; never refunds or creates ammunition. */
public final class TurretAmmo {
    private static final Map<LivingEntity,ItemStack> CYCLE = new WeakHashMap<>();
    private TurretAmmo() { }
    public static int level(LivingEntity shooter,ItemStack stack) {
        if (!TurretAuthority.exact(shooter) || !(stack.getItem() instanceof ModernKineticGunItem)
                || !((TurretAccess)shooter).foodhealing$finiteMagazine()) return 0;
        IGun gun=IGun.getIGunOrNull(stack);
        if(gun==null || TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).isEmpty())return 0;
        return TurretAuthority.ammoLevel(shooter,stack);
    }
    public static boolean consume(ModernKineticGunScriptAPI api,ItemStack stack) {
        LivingEntity shooter=api.getShooter();int level=level(shooter,stack);
        if(level<=0)return api.reduceAmmoOnce();
        IGun gun=IGun.getIGunOrNull(stack);Bolt bolt=api.getBolt();
        boolean chamber=gun.hasBulletInBarrel(stack)&&bolt!=Bolt.OPEN_BOLT;
        boolean feed=gun.useInventoryAmmo(stack)
                ?gun.hasInventoryAmmo(shooter,stack,api.isReloadingNeedConsumeAmmo()):gun.getCurrentAmmoCount(stack)>0;
        boolean available=bolt==Bolt.MANUAL_ACTION?chamber:bolt==Bolt.CLOSED_BOLT?chamber||feed:bolt==Bolt.OPEN_BOLT&&feed;
        if(!available || needsBolt(shooter,stack))return false;
        if(!AmmoConservationChance.preserves(level,shooter.getRandom().nextFloat()))return api.reduceAmmoOnce();
        if(bolt==Bolt.MANUAL_ACTION)CYCLE.put(shooter,stack);
        return true;
    }
    public static void prepare(LivingEntity shooter,ItemStack stack) {
        if(level(shooter,stack)<=0)return;
        IGun gun=IGun.getIGunOrNull(stack);
        if(!TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).orElseThrow().getGunData().hasHeatData())return;
        gun.setHeatAmount(stack,0F);
        gun.setOverheatLocked(stack,false);
    }
    // A pending mechanical cycle is not a skill permission: finish it even if the owner toggles OFF/logs out.
    public static boolean needsBolt(LivingEntity shooter,ItemStack stack) {
        if(!TurretAuthority.exact(shooter)||shooter.getMainHandItem()!=stack){CYCLE.remove(shooter);return false;}
        return CYCLE.get(shooter)==stack;
    }
    public static void finishBolt(LivingEntity shooter,ItemStack stack){if(CYCLE.get(shooter)==stack)CYCLE.remove(shooter);}
    public static void clear(){CYCLE.clear();}
}
