package com.leva.foodhealing.compat.turrets;

import com.leva.foodhealing.*;
import com.leva.foodhealing.capability.*;
import com.leva.foodhealing.compat.TaczAmmoCompatibility;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Sidecar evidence only: never replaces the native bullet owner or DamageSource. */
public final class TurretAuthority {
    private static final Map<Projectile,TurretShotProof> SHOTS=new WeakHashMap<>();
    private static final java.util.Set<Projectile> MAGIC_SHOTS=java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static final ThreadLocal<Hit> HIT=new ThreadLocal<>();
    private TurretAuthority() { }
    public static boolean exact(Entity entity) {
        return entity instanceof TurretAccess && entity.getClass().getName().equals("com.entropy.tacz_turrets.turret.TurretEntity")
                && "tacz_turrets:turret".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType())));
    }
    public static ServerPlayer owner(Entity entity) {
        if(!exact(entity) || !(entity.level() instanceof ServerLevel level) || entity.isRemoved()
                || !entity.isAlive() || !level.getServer().isSameThread()
                || level.getEntity(entity.getUUID())!=entity) return null;
        TurretAccess access=(TurretAccess)entity;
        if(access.foodhealing$sentry() || access.foodhealing$owner()==null) return null;
        ServerPlayer p=level.getServer().getPlayerList().getPlayer(access.foodhealing$owner());
        return p!=null && !(p instanceof FakePlayer) && p.level()==level && p.server==level.getServer()
                && p.isAlive() && !p.isRemoved() && p.connection!=null && p.connection.player==p
                && p.connection.isAcceptingMessages() && !p.hasDisconnected() ? p:null;
    }
    private static TurretShotProof.Identity identity(Entity turret,ServerPlayer p){
        return new TurretShotProof.Identity(p.server,turret.level(),turret,turret.getUUID(),p,p.getUUID(),p.connection);
    }
    private static TurretShotProof.Skills skills(ServerPlayer p){
        var data=p.getCapability(ShokugiProvider.SHOKUGI_CAPA).orElse(null);
        if(data==null || data.isLegacyMigrationPending() || data.getAcquiredSkills().entrySet().stream().anyMatch(e->{
            var d=FoodHealingSkills.definitions().get(e.getKey());return d==null || e.getValue()==null || e.getValue()<1 || e.getValue()>d.maxLevel();
        }) || data.getBaseStats().entrySet().stream().anyMatch(e->!FoodHealingBaseStatIds.ALL.contains(e.getKey())
                || e.getValue()==null || e.getValue()<0))return null;
        return new TurretShotProof.Skills(FoodHealingBaseStats.outgoingDamageMultiplier(data),
                FoodHealingBaseStats.taczDamageMultiplier(data),TaczAmmoCompatibility.canonicalLevel(data),
                FoodHealingSkills.isCanonicalSkillEnabled(data,FoodHealingSkillIds.BREAK_REALM_MASTERY),
                RushCombat.enabled(data), RushCombat.multiplier(data), RushCombat.hits(data).pursuit(), RushCombat.hits(data).wolf());
    }
    public static int ammoLevel(Entity turret,ItemStack gun){
        ServerPlayer p=owner(turret);
        if(p==null || ((TurretAccess)turret).foodhealing$gun()!=gun || ((LivingEntity)turret).getMainHandItem()!=gun)return 0;
        var skills=skills(p);return skills==null?0:skills.ammo();
    }
    /** Called exactly at native script addFreshEntity, after ammo validation and native bullet construction. */
    public static boolean spawn(Level level,Entity bullet,LivingEntity shooter,ItemStack stack){
        TurretShotProof receipt=null;
        if(bullet instanceof Projectile projectile && bullet.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")
                && projectile.getOwner()==shooter && bullet.level()==level && shooter.level()==level){
            ServerPlayer p=owner(shooter);
            if(p!=null && ((TurretAccess)shooter).foodhealing$gun()==stack && shooter.getMainHandItem()==stack){
                var s=skills(p);if(s!=null && s.valid())receipt=new TurretShotProof(identity(shooter,p),s);
            }
        }
        boolean result=level.addFreshEntity(bullet);
        if(result && receipt!=null){
            Projectile projectile=(Projectile)bullet;
            SHOTS.put(projectile,receipt);
            if(RagnarokMagicShot.marked(projectile,stack))MAGIC_SHOTS.add(projectile);
        }
        return result;
    }
    private static final class Hit {
        final Hit previous;final Projectile bullet;final Entity target;final DamageSource source;
        boolean multiplied;
        Hit(Projectile b,Entity t,DamageSource s){previous=HIT.get();bullet=b;target=t;source=s;}
    }
    /** One original native call; exceptions always clear the sidecar. No event replay/uncancel. */
    public static boolean hurt(Projectile bullet,Entity target,DamageSource source,BooleanSupplier original){
        Hit hit=new Hit(bullet,target,source);HIT.set(hit);
        try{return original.getAsBoolean();}
        finally{if(hit.previous==null)HIT.remove();else HIT.set(hit.previous);}
    }
    private record Resolved(ServerPlayer player,TurretShotProof.Skills skills) { }
    private static Resolved resolve(LivingEntity target,DamageSource source){
        Hit h=HIT.get();if(h==null || h.source!=source || target.isRemoved() || target.level().isClientSide()
                || !(h.target==target || h.target instanceof PartEntity<?> part && part.getParent()==target)
                || h.bullet.level()!=target.level() || h.bullet.isRemoved())return null;
        Entity turret=h.bullet.getOwner();if(turret==null || source.getEntity()!=turret
                || !(source.getDirectEntity()==h.bullet || source.getDirectEntity()==turret))return null;
        String key=source.typeHolder().unwrapKey().map(k->k.location().toString()).orElse("");
        if(!key.equals("tacz:bullet")&&!key.equals("tacz:bullet_ignore_armor")
                &&!key.equals("tacz:bullet_void")&&!key.equals("tacz:bullet_void_ignore_armor")
                && !(key.equals("minecraft:indirect_magic") && source.getDirectEntity()==h.bullet
                    && MAGIC_SHOTS.contains(h.bullet)))return null;
        ServerPlayer p=owner(turret);TurretShotProof receipt=SHOTS.get(h.bullet);
        if(p==null || receipt==null || target.level()!=p.level())return null;
        var s=receipt.resolve(identity(turret,p),skills(p));return s==null?null:new Resolved(p,s);
    }
    public static TurretShotProof.Skills hitSkills(LivingEntity target, DamageSource source) {
        var resolved = resolve(target, source);
        return resolved == null ? null : resolved.skills;
    }
    public static ServerPlayer criticalPlayer(LivingEntity target,DamageSource source){
        var proof=resolve(target,source);return proof==null?null:proof.player;
    }
    public static ServerPlayer breakRealmPlayer(LivingEntity target,DamageSource source){
        var r=resolve(target,source);return r!=null&&r.skills.realm()?r.player:null;
    }
    /** Pre-contact native bullet filtering only; the damage scope must still independently validate the hit. */
    public static ServerPlayer projectileOwner(Projectile bullet){
        if(bullet.isRemoved() || !(bullet.level() instanceof ServerLevel level) || !level.getServer().isSameThread()
                || level.getEntity(bullet.getUUID())!=bullet)return null;
        Entity turret=bullet.getOwner();ServerPlayer p=owner(turret);var receipt=SHOTS.get(bullet);
        if(p==null || receipt==null || p.level()!=level)return null;
        var s=receipt.resolve(identity(turret,p),skills(p));return s!=null&&s.realm()?p:null;
    }
    @SubscribeEvent public static void damage(LivingHurtEvent event){
        if(event.isCanceled() || event.getSource().getEntity() instanceof ServerPlayer)return;
        var r=resolve(event.getEntity(),event.getSource());Hit h=HIT.get();
        if(r==null || h.multiplied)return;
        h.multiplied=true;
        float a=FoodHealingBaseStats.multiplyPositiveDamage(event.getAmount(),r.skills.base());
        a=FoodHealingBaseStats.multiplyPositiveDamage(a,r.skills.tacz());
        a=FoodHealingBaseStats.multiplyPositiveDamage(a,1+r.skills.ammo()*.05);
        event.setAmount(a);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){SHOTS.clear();MAGIC_SHOTS.clear();HIT.remove();if(TaczAmmoCompatibility.supported())TurretAmmo.clear();}
    @SubscribeEvent public static void leaving(net.minecraftforge.event.entity.EntityLeaveLevelEvent event){
        if(!event.getLevel().isClientSide() && event.getEntity() instanceof Projectile p){SHOTS.remove(p);MAGIC_SHOTS.remove(p);}
    }
}
