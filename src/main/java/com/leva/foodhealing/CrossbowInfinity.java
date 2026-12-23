package com.leva.foodhealing;

import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.mixin.CrossbowItemAccess;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import java.util.UUID;

/** Current operator authority and non-consumption provenance are separate contracts. */
public final class CrossbowInfinity {
    public static final String ORIGIN="prototype_machine_crossbow_infinity";
    public static final String FIELD="InfinityNonConsumed";
    private static final String KEY=CrossbowProjectileProvenance.KEY;
    private static final ThreadLocal<Load> CURRENT=new ThreadLocal<>();
    private CrossbowInfinity() { }
    public static boolean eligible(Entity actor, ItemStack weapon) {
        return actor instanceof ServerPlayer player && !player.level().isClientSide
                && CrossbowFullAutoController.supportedWeapon(weapon)
                && player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(CrossbowSettings::available).orElse(false);
    }
    private static final class Load {
        final ServerPlayer actor; final ItemStack weapon; final UUID volley=UUID.randomUUID();
        int depth; boolean centerFree;
        Load(ServerPlayer actor,ItemStack weapon){this.actor=actor;this.weapon=weapon;}
    }
    /** Bracket both native manual release and the existing FullAuto load invoker, including exceptions. */
    public static boolean load(LivingEntity actor,ItemStack weapon) {
        Load previous=CURRENT.get();
        boolean exact=previous==null && actor instanceof ServerPlayer p && !p.level().isClientSide
                && CrossbowFullAutoController.supportedWeapon(weapon)
                && (p.getMainHandItem()==weapon || p.getOffhandItem()==weapon);
        CURRENT.set(exact?new Load((ServerPlayer)actor,weapon):null);
        try {return CrossbowItemAccess.foodhealing$tryLoadProjectiles(actor,weapon);}
        finally {if(previous==null)CURRENT.remove();else CURRENT.set(previous);}
    }
    public static void enterLoad(){Load f=CURRENT.get();if(f!=null)f.depth++;}
    public static void exitLoad(){Load f=CURRENT.get();if(f!=null)f.depth--;}
    private static Load matching(LivingEntity actor,ItemStack weapon) {
        Load f=CURRENT.get();return f!=null&&f.depth==1&&f.actor==actor&&f.weapon==weapon?f:null;
    }
    private static ItemStack freeCopy(ItemStack source,Load f) {
        ItemStack copy=source.copy();copy.setCount(1);
        CompoundTag marker=new CompoundTag();marker.putInt("Version",1);marker.putBoolean(FIELD,true);marker.putUUID("Volley",f.volley);
        copy.getOrCreateTag().put(KEY,marker);return copy;
    }
    public static ItemStack split(ItemStack source,int amount,LivingEntity actor,ItemStack weapon,boolean secondary,boolean creative) {
        Load f=matching(actor,weapon);
        if(f!=null&&!secondary&&!creative&&amount==1&&!source.isEmpty()&&source.getItem()==Items.ARROW
                &&eligible(actor,weapon)&&weapon.getEnchantmentLevel(Enchantments.INFINITY_ARROWS)>0){
            f.centerFree=true;return freeCopy(source,f);
        }
        return source.split(amount);
    }
    public static ItemStack sideCopy(ItemStack source,LivingEntity actor,ItemStack weapon,boolean secondary,boolean creative) {
        Load f=matching(actor,weapon);
        // All side copies follow the fact of this center's non-consumption, not a new permission grant.
        return f!=null&&f.centerFree&&secondary&&!creative&&source.getItem()==Items.ARROW?freeCopy(source,f):source.copy();
    }
    public static boolean validLoaded(ItemStack ammo) {
        if(ammo.isEmpty()||ammo.getItem()!=Items.ARROW||ammo.getTag()==null||!ammo.getTag().contains(KEY,Tag.TAG_COMPOUND))return false;
        CompoundTag m=ammo.getTag().getCompound(KEY);
        return m.contains("Version",Tag.TAG_INT)&&m.getInt("Version")==1&&m.contains(FIELD,Tag.TAG_BYTE)&&m.getByte(FIELD)==1&&m.hasUUID("Volley");
    }
    /** Called after existing v1/v2 spawn marking. The saved loaded fact survives any current user/toggle. */
    public static void markSpawn(Entity entity,LivingEntity actor,ItemStack weapon,ItemStack ammo) {
        if(entity.level().isClientSide||entity.getType()!=EntityType.ARROW||!(entity instanceof AbstractArrow arrow)
                ||ammo.getItem()!=Items.ARROW||ammo.getTag()==null||!ammo.getTag().contains(KEY))return;
        if(!validLoaded(ammo)){arrow.pickup=AbstractArrow.Pickup.DISALLOWED;arrow.discard();return;}
        CompoundTag m=CrossbowProjectileSpeed.marker(arrow).copy();
        if(!m.contains("Origin",Tag.TAG_STRING))m.putString("Origin",ORIGIN);
        if(!m.hasUUID("Shooter"))m.putUUID("Shooter",actor.getUUID());
        if(!m.hasUUID("Volley"))m.putUUID("Volley",ammo.getTag().getCompound(KEY).getUUID("Volley"));
        if(!m.contains("SpeedEnhanced"))m.putBoolean("SpeedEnhanced",false);
        m.putInt("Version",3);m.putBoolean(FIELD,true);m.putBoolean("CleanupArrow",true);
        arrow.getPersistentData().put(KEY,m);enforce(arrow);
    }
    public static boolean claims(AbstractArrow arrow) {
        if(arrow.level().isClientSide||arrow.getType()!=EntityType.ARROW)return false;
        CompoundTag m=CrossbowProjectileSpeed.marker(arrow);
        return m.contains(FIELD) || (m.getInt("Version")==3 && (ORIGIN.equals(m.getString("Origin"))||CrossbowProjectileSpeed.ownedOrigin(m)));
    }
    public static boolean valid(AbstractArrow arrow) {
        if(!claims(arrow))return false;
        CompoundTag m=CrossbowProjectileSpeed.marker(arrow);
        if (m.getInt("Version")==6) return CrossbowProjectileImmunity.valid(arrow) && m.getBoolean(FIELD);
        if (m.getInt("Version")==5) return CrossbowPower.valid(arrow) && m.getBoolean(FIELD);
        if (m.getInt("Version")==4) return CrossbowIFrames.valid(arrow) && m.contains(FIELD,Tag.TAG_BYTE) && m.getByte(FIELD)==1;
        boolean origin=ORIGIN.equals(m.getString("Origin"))||CrossbowProjectileSpeed.ownedOrigin(m);
        boolean speed=m.contains("SpeedEnhanced",Tag.TAG_BYTE)&&(m.getByte("SpeedEnhanced")==0||m.getByte("SpeedEnhanced")==1);
        return origin&&m.contains("Version",Tag.TAG_INT)&&m.getInt("Version")==3
                &&m.hasUUID("Shooter")&&m.hasUUID("Volley")&&m.contains(FIELD,Tag.TAG_BYTE)&&m.getByte(FIELD)==1
                &&m.contains("CleanupArrow",Tag.TAG_BYTE)&&m.getByte("CleanupArrow")==1&&speed
                &&(!m.getBoolean("SpeedEnhanced")||(CrossbowProjectileSpeed.ownedOrigin(m)&&CrossbowDamageShadow.read(m)!=null));
    }
    /** Malformed owned claims fail closed. Native pickup enum is also saved independently of ForgeData. */
    public static boolean enforce(AbstractArrow arrow) {
        if(!claims(arrow))return false;
        if(!valid(arrow)){arrow.pickup=AbstractArrow.Pickup.DISALLOWED;arrow.discard();return true;}
        arrow.pickup=AbstractArrow.Pickup.CREATIVE_ONLY;return false;
    }
}
