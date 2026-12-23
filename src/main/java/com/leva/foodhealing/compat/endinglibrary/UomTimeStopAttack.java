package com.leva.foodhealing.compat.endinglibrary;

import com.leva.foodhealing.*;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.compat.fantasyending.*;
import com.mega.endinglib.util.time.TimeStopEntityData;
import com.mega.endinglib.util.time.TimeStopUtils;
import com.mega.uom.common.entity.boss.uom.UomWither;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

/** One EL decision only. Never uncancels an event or creates a damage/LOW permission. */
public final class UomTimeStopAttack {
    private static final ThreadLocal<Boolean> CHECKING=new ThreadLocal<>();
    private static final StackWalker WALKER=StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private UomTimeStopAttack(){ }

    /** nativeResult is supplied by the sole original canMove invocation. */
    public static boolean result(boolean nativeResult,Entity actual,AttackEntityEvent event){
        if(nativeResult)return true;
        if(Boolean.TRUE.equals(CHECKING.get()))return false;
        CHECKING.set(true);
        try{
            Snapshot before=inspect(actual,event);
            return before!=null&&before.same(inspect(actual,event));
        }
        catch(LinkageError|RuntimeException unavailable){return false;}
        finally{CHECKING.remove();}
    }
    private static boolean normalCall(){
        // Detect an earlier listener recursively calling Player.attack without changing ForgeHooks.
        return WALKER.walk(stream->{
            long hooks=0,attacks=0;
            for(var frame:stream.toList()){
                if(frame.getDeclaringClass()==ForgeHooks.class&&frame.getMethodName().equals("onPlayerAttackTarget"))hooks++;
                if(frame.getDeclaringClass()==Player.class&&(frame.getMethodName().equals("attack")||frame.getMethodName().equals("m_5706_")))attacks++;
            }
            return hooks==1&&attacks==1;
        });
    }
    private static boolean skills(ServerPlayer player){
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA).map(data->
                FoodHealingSkills.isCanonicalSkillEnabled(data,FoodHealingSkillIds.BREAK_REALM_MASTERY)
                &&PurificationMasteryController.isEnabled(data)).orElse(false);
    }
    private record Snapshot(Object player,Object target,Object goal,int goalTime,UomBridgeState.Health health,
                            Object context,Object state,long epoch,Object session,Object grant,long revision,Object binding){
        boolean same(Snapshot other){
            return other!=null&&player==other.player&&target==other.target&&goal==other.goal&&goalTime==other.goalTime
                    &&health.equals(other.health)&&context==other.context&&state==other.state&&epoch==other.epoch
                    &&session==other.session&&grant==other.grant&&revision==other.revision&&binding==other.binding;
        }
    }
    private static Snapshot inspect(Entity actual,AttackEntityEvent event){
        if(!UomAttackSiteContract.ready()||!UomAttackSiteContract.supported()
                ||!UomBridgeShape.ready()||!UomLowHpShape.ready()||event==null||event.isCanceled()
                ||event.getEntity()!=actual||!(actual instanceof ServerPlayer player)||player instanceof FakePlayer
                ||player.level().isClientSide()||!player.server.isSameThread()||!normalCall()
                ||player.isRemoved()||!player.isAlive()||player.isCreative()||player.isSpectator()
                ||player.server.getPlayerList().getPlayer(player.getUUID())!=player
                ||UomBridgeState.depth()!=0||DamageEventHandler.isPursuitDamageTransaction()||!skills(player))return null;
        var level=player.serverLevel();
        if(!(event.getTarget() instanceof LivingEntity target)||!target.getClass().getName().equals("com.mega.uom.common.entity.boss.uom.UomWither")
                ||target.level()!=level||target.isRemoved()||!(target instanceof UomBridgeAccess)
                ||!Ownership.UOM.equals(Ownership.type(target))||((Mob)target).getTarget()!=player
                ||level.getEntity(target.getUUID())!=target||level.getEntity(target.getId())!=target
                ||level.getEntity(player.getUUID())!=player||level.getEntity(player.getId())!=player)return null;
        var session=SessionRegistry.current(player);var grant=SessionRegistry.get(player);
        if(!SessionRegistry.eligible(player)||!SessionRegistry.matches(grant,player.connection))return null;
        var context=AuthorityContext.of(level);var state=context.states.get(level);
        if(state==null||context.closed||state.unknown||state.quiet||state.context!=context||state.level!=level
                ||context.server!=player.server||state.origins.size()!=1||!Ownership.UOM.equals(state.origins.get(target.getUUID()))
                ||!context.calls.isEmpty()||context.initialFrame!=null||!context.deserializing.isEmpty()
                ||context.engine.terminalFault||!context.engine.frames.isEmpty()||!context.engine.witnesses.isEmpty()
                ||!context.engine.stack.isEmpty()||!TimeStopUtils.isTimeStop||!TimeStopUtils.andSameDimension(level))return null;
        var binding=context.engine.bindings.get(target);
        if(binding==null||!TerminalWitness.same(binding.identity(),TerminalWitnessBridge.identity(target)))return null;
        // Read native source counts only. Do not scan isAlive/getHealth on UOMs.
        int count=0;
        for(Entity entity:level.getAllEntities())if(entity instanceof LivingEntity living&&TimeStopEntityData.getTimeStopCount(living)>0){
            if(entity!=target||entity.isRemoved())return null;
            count++;
        }
        if(count!=1)return null;
        var goal=((UomWither)(Object)target).timeStopSkillGoal;
        if(goal==null||goal.attackTime<200||goal.attackTime>480)return null;
        var h=((UomBridgeAccess)(Object)target).foodhealing$bridgeHealth();
        if(!Float.isFinite(h.raw())||h.raw()<=0||!Float.isFinite(h.maximum())||h.maximum()<=0||h.raw()>h.maximum()
                ||!Float.isFinite(h.capUpperBound())||h.capUpperBound()<=0||(double)h.raw()>(double)h.capUpperBound()+2
                ||!Float.isFinite(h.absorption())||h.absorption()<0||!h.nativeHealthPositive()||h.finalSkill())return null;
        return new Snapshot(player,target,goal,goal.attackTime,h,context,state,state.epoch,session,grant,session.revision,binding);
    }
}
