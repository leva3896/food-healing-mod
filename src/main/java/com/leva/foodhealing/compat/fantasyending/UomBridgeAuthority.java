package com.leva.foodhealing.compat.fantasyending;

import com.leva.foodhealing.BreakRealm;
import com.mega.uom.mixin.LivingEntityAccessor;
import com.mega.uom.mixin.SyncEntityDataAccessor;
import com.mega.uom.util.entity.EntityASMUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/** Optional exact-target binding, reached only from the FE-gated mixins. */
public final class UomBridgeAuthority {
    private UomBridgeAuthority() { }
    public static boolean eligible(Object target,Object source) {
        if (!UomBridgeShape.ready() || !(target instanceof LivingEntity living)
                || !(source instanceof DamageSource damage)
                || !target.getClass().getName().equals("com.mega.uom.common.entity.boss.uom.UomWither")) return false;
        var id=ForgeRegistries.ENTITY_TYPES.getKey(living.getType());
        if (id==null || !id.toString().equals("fantasy_ending:ultimate_order_manager")) return false;
        if (!ModList.get().getModContainerById("fantasy_ending").map(mod ->
                FantasyEndingVersions.supports(mod.getModInfo().getVersion().toString())).orElse(false)) return false;
        if (!BreakRealm.eligible(living,damage)) return false;
        // Shared eligibility established the server thread and cause/owner identity.
        // A disconnected/replaced player object or automation must not own this bridge.
        ServerPlayer player=BreakRealm.attacker(living, damage);
        return !(player instanceof FakePlayer)
                && player.server.getPlayerList().getPlayer(player.getUUID())==player;
    }
    public static UomBridgeState.Health health(Object target,float cap,boolean finalSkill) {
        LivingEntity living=(LivingEntity)target;
        float raw=living.getEntityData().get(LivingEntityAccessor.HEALTH());
        float maximum=living.getMaxHealth();
        // The FE helper reads its dead flag / max-health delta, not getHealth().
        float nativeCheck=EntityASMUtil.special_getHealth(raw,living);
        return new UomBridgeState.Health(raw,maximum,cap,living.getAbsorptionAmount(),
                Float.isFinite(nativeCheck) && nativeCheck>0,finalSkill);
    }
    public static Object owner(Object data) { return ((SyncEntityDataAccessor)data).caller(); }
    public static UomBridgeAccess.Transition transition(Object target,Object source) {
        if(!UomLowHpShape.ready() || !com.leva.foodhealing.compat.endinglibrary.TimeStopGate.supported()
                || !eligible(target,source))return null;
        var uom=(com.mega.uom.common.entity.boss.uom.UomWither)target;
        var player=BreakRealm.attacker((LivingEntity)target,(DamageSource)source);
        // Never call UOM getHealth/isAlive/isDeadOrDying here: those have native side effects.
        var goal=uom.timeStopSkillGoal;
        LivingEntity naturalTarget=((net.minecraft.world.entity.Mob)(Object)uom).getTarget();
        if(goal==null || naturalTarget!=player || player.isCreative() || player.isSpectator() || !player.isAlive())return null;
        float delta=EntityASMUtil.getHealthDelta((LivingEntity)target);
        float effectiveMaximum=((LivingEntity)target).getMaxHealth()+delta;
        if(!Float.isFinite(delta) || !Float.isFinite(effectiveMaximum) || effectiveMaximum<=0)return null;
        return new UomBridgeAccess.Transition(goal,naturalTarget,goal.attackTime);
    }
    public static boolean healthKey(Object key) { return key==LivingEntityAccessor.HEALTH(); }
    public static boolean followup() { return com.leva.foodhealing.DamageEventHandler.isPursuitDamageTransaction(); }
}
