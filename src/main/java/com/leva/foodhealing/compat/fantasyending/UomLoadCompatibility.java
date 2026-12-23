package com.leva.foodhealing.compat.fantasyending;

import com.mega.uom.mixin.LivingEntityAccessor;
import com.mega.uom.util.entity.EntityASMUtil;
import com.mega.uom.util.data.LivingEntityExpandedContext;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

/** Exact optional binding for a non-final, zero-special-delta native load. */
public final class UomLoadCompatibility {
    private static final Field CONTEXT=findContext();
    private UomLoadCompatibility() { }
    private static Field findContext(){
        try {
            Field field=LivingEntity.class.getDeclaredField("uom$ecData");
            if(Modifier.isStatic(field.getModifiers())||!field.getType().getName().equals("com.mega.uom.util.data.LivingEntityExpandedContext"))return null;
            field.setAccessible(true);return field;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){return null;}
    }
    private static boolean existingLiveContext(Object target){
        if(CONTEXT==null)return false;
        try{return CONTEXT.get(target) instanceof LivingEntityExpandedContext context&&!context.isDead;}
        catch(IllegalAccessException|RuntimeException unavailable){return false;}
    }
    private static boolean identity(Object target,CompoundTag tag) {
        if(!(target instanceof LivingEntity living)||!target.getClass().getName().equals("com.mega.uom.common.entity.boss.uom.UomWither")
                ||!(living.level() instanceof ServerLevel level)||!level.getServer().isSameThread()||living.isRemoved())return false;
        var id=ForgeRegistries.ENTITY_TYPES.getKey(living.getType());
        return id!=null&&id.toString().equals("fantasy_ending:ultimate_order_manager")
                &&tag.contains("id",Tag.TAG_STRING)&&id.toString().equals(tag.getString("id"))
                &&tag.hasUUID("UUID")&&tag.getUUID("UUID").equals(living.getUUID());
    }
    static boolean supportedTag(CompoundTag tag) {
        return tag.contains("Health",Tag.TAG_FLOAT)&&Float.isFinite(tag.getFloat("Health"))&&tag.getFloat("Health")>0
                &&Float.floatToRawIntBits(tag.getFloat("Health"))!=Float.floatToRawIntBits(.3999f)
                &&tag.contains("enableFinalSkill",Tag.TAG_BYTE)&&tag.getByte("enableFinalSkill")==0
                &&tag.contains("finallyDeathTime",Tag.TAG_INT)&&tag.getInt("finallyDeathTime")==1860
                &&tag.contains("feGetHealth",Tag.TAG_FLOAT)&&Float.floatToRawIntBits(tag.getFloat("feGetHealth"))==0
                &&tag.contains("DeathTime",Tag.TAG_SHORT)&&tag.getShort("DeathTime")==0;
    }
    private static boolean current(Object target,CompoundTag tag,CompoundTag snapshot,Object data,Object level,Object server) {
        if(!UomLoadGate.supported()||!UomLoadShape.ready()||UomBridgeState.depth()!=0
                ||!identity(target,tag)||!supportedTag(tag)||!snapshot.equals(tag))return false;
        if(!(target instanceof UomLoadAccess access))return false;
        var living=(LivingEntity)target;
        // These reads do not invoke UOM getHealth/isAlive/isDeadOrDying.
        float maximum=living.getMaxHealth();
        return living.level()==level&&living.level().getServer()==server&&living.getEntityData()==data
                &&!access.foodhealing$loadFinal()&&living.deathTime==0
                // The FE public getter lazily creates state; inspect only its existing backing value.
                &&existingLiveContext(target)
                &&Float.floatToRawIntBits(EntityASMUtil.getHealthDelta(living))==0
                &&Float.isFinite(maximum)&&maximum>0&&tag.getFloat("Health")<=maximum;
    }
    public static UomLoadState.Frame open(Object target,CompoundTag tag,boolean first) {
        boolean eligible=first&&UomLoadGate.supported()&&UomLoadShape.ready()&&identity(target,tag)&&supportedTag(tag);
        CompoundTag snapshot=eligible?tag.copy():null;
        Object data=target instanceof LivingEntity living?living.getEntityData():null;
        Object level=eligible?((LivingEntity)target).level():null;
        Object server=eligible?((LivingEntity)target).level().getServer():null;
        return UomLoadState.open(target,tag,data,eligible?tag.getFloat("Health"):Float.NaN,
                UomLoadGate.hyperPresent()?1:0,eligible,()->current(target,tag,snapshot,data,level,server));
    }
    public static boolean comparison(Object data,Object key,Object value) {
        // Avoid optional entity owner reads outside a pending load frame.
        return UomLoadState.active()&&UomLoadState.comparison(UomBridgeAuthority.owner(data),data,key==LivingEntityAccessor.HEALTH(),value);
    }
}
