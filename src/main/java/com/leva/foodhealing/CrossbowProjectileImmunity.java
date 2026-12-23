package com.leva.foodhealing;

import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.*;
import java.util.UUID;

/** Independent Mob-only launch permission and one existing native Arrow hurt invocation. */
public final class CrossbowProjectileImmunity {
    public static final String FIELD = "ProjectileImmunityBypass";
    public static final String ORIGIN = "prototype_machine_crossbow_immunity";
    private static final ThreadLocal<Hit> CURRENT = new ThreadLocal<>();
    private CrossbowProjectileImmunity() { }
    private static boolean bool(CompoundTag m, String key) {
        return m.contains(key, Tag.TAG_BYTE) && (m.getByte(key) == 0 || m.getByte(key) == 1);
    }
    /** Strict v6 envelope. Existing facts retain their independent meanings, including optional Power. */
    public static boolean valid(Entity e) {
        if (!(e.level() instanceof ServerLevel) || !CrossbowPower.supported(e)) return false;
        CompoundTag m = CrossbowProjectileSpeed.marker(e);
        boolean arrow = e instanceof AbstractArrow, speed = m.getBoolean("SpeedEnhanced");
        boolean origin = ORIGIN.equals(m.getString("Origin")) || CrossbowPower.ORIGIN.equals(m.getString("Origin"))
                || CrossbowIFrames.ORIGIN.equals(m.getString("Origin")) || CrossbowInfinity.ORIGIN.equals(m.getString("Origin"))
                || CrossbowProjectileSpeed.ownedOrigin(m);
        if (!origin || !m.contains("Version", Tag.TAG_INT) || m.getInt("Version") != 6
                || !bool(m, FIELD) || !bool(m, "SpeedEnhanced") || !bool(m, "CleanupArrow")
                || !bool(m, CrossbowIFrames.FLAG) || !bool(m, CrossbowIFrames.PVP)
                || !m.hasUUID("Shooter") || !m.hasUUID("Volley") || (!arrow && m.getBoolean("CleanupArrow"))) return false;
        if (speed && (!CrossbowProjectileSpeed.ownedOrigin(m) || (arrow && CrossbowDamageShadow.read(m) == null))) return false;
        if (arrow && (speed || m.getBoolean(FIELD) || m.getBoolean(CrossbowIFrames.FLAG)
                || m.contains(CrossbowInfinity.FIELD)) && !m.getBoolean("CleanupArrow")) return false;
        if (m.contains(CrossbowInfinity.FIELD) && (e.getClass() != Arrow.class
                || !bool(m, CrossbowInfinity.FIELD) || !m.getBoolean(CrossbowInfinity.FIELD))) return false;
        if (m.contains(CrossbowPower.FIELD)) {
            if (!m.contains(CrossbowPower.FIELD, Tag.TAG_INT) || m.getInt(CrossbowPower.FIELD) < 1
                    || m.getInt(CrossbowPower.FIELD) > 127) return false;
            if (e instanceof CrossbowPowerSnapshot s && s.foodhealing$capturedPower() >= 0
                    && s.foodhealing$capturedPower() != m.getInt(CrossbowPower.FIELD)) return false;
        }
        return true;
    }
    /** Upgrade only a newly permitted shot; disabled launches keep their existing v1-v5 envelope. */
    static void mark(Entity e, UUID shooter, UUID volley, boolean pvp) {
        if (!(e.level() instanceof ServerLevel) || !CrossbowPower.supported(e) || e.isRemoved()) return;
        CompoundTag m = CrossbowProjectileSpeed.marker(e).copy();
        if (!m.contains("Origin", Tag.TAG_STRING)) m.putString("Origin", ORIGIN);
        if (!m.hasUUID("Volley")) m.putUUID("Volley", volley);
        m.putUUID("Shooter", shooter);
        if (!m.contains("SpeedEnhanced")) m.putBoolean("SpeedEnhanced", false);
        if (!m.contains(CrossbowIFrames.FLAG)) m.putBoolean(CrossbowIFrames.FLAG, false);
        m.putBoolean("CleanupArrow", e instanceof AbstractArrow);
        m.putBoolean(CrossbowIFrames.PVP, pvp);
        m.putInt("Version", 6); m.putBoolean(FIELD, true);
        e.getPersistentData().put(CrossbowProjectileProvenance.KEY, m);
    }
    private static boolean entitled(AbstractArrow arrow, Entity target, DamageSource source) {
        if (!valid(arrow) || !CrossbowProjectileSpeed.marker(arrow).getBoolean(FIELD)
                || target.level() != arrow.level() || source.getDirectEntity() != arrow || !source.is(DamageTypes.ARROW)) return false;
        UUID shooter = CrossbowProjectileSpeed.marker(arrow).getUUID("Shooter");
        Entity owner = arrow.getOwner(), cause = source.getEntity();
        if (owner != null) return owner instanceof ServerPlayer && shooter.equals(owner.getUUID()) && cause == owner;
        return cause == null || cause == arrow || (cause instanceof ServerPlayer && shooter.equals(cause.getUUID()));
    }
    private static final class Hit {
        final AbstractArrow arrow; final Entity target; final DamageSource source; boolean consumed, enderman;
        DragonForward dragonForward;
        Hit(AbstractArrow arrow, Entity target, DamageSource source) { this.arrow=arrow;this.target=target;this.source=source; }
    }
    private record DragonForward(EnderDragonPart part, EnderDragon parent, DragonPhaseInstance phase) { }
    /** Wrap the already existing native invocation once; retain the Phase8 i-frame scope unchanged. */
    public static boolean hurt(AbstractArrow arrow, Entity target, DamageSource source, float amount) {
        return hurtArrow(arrow,target,source,amount).accepted();
    }
    /** The post-hit Enderman exception changes only after this invocation actually used its permit. */
    public record ArrowHit(boolean accepted, boolean bypassedEnderman) { }
    public static ArrowHit hurtArrow(AbstractArrow arrow, Entity target, DamageSource source, float amount) {
        Hit previous = CURRENT.get();
        Hit hit = previous == null && entitled(arrow,target,source) ? new Hit(arrow,target,source) : null;
        CURRENT.set(hit);
        try {
            boolean accepted = CrossbowIFrames.hurt(arrow,target,source,amount);
            return new ArrowHit(accepted,accepted && hit != null && hit.enderman);
        }
        finally { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); }
    }
    /** Consumed only at the native family rejection operand, after its general invulnerability gate. */
    public static boolean consume(Entity target, DamageSource source) {
        Hit h=CURRENT.get();
        if (h==null || h.consumed || h.target!=target || h.source!=source || !entitled(h.arrow,target,source)) return false;
        h.consumed=true;return true;
    }
    public static boolean consumeEnderman(net.minecraft.world.entity.monster.EnderMan target, DamageSource source) {
        if (!consume(target,source)) return false;
        CURRENT.get().enderman=true;
        return true;
    }
    /** Wrap only the existing part-to-parent call, after the part's native general gate. */
    public static boolean forwardDragon(EnderDragon parent, EnderDragonPart part, DamageSource source, float amount) {
        Hit h=CURRENT.get();
        DragonForward previous=h==null?null:h.dragonForward;
        boolean eligible=h!=null && previous==null && !h.consumed && h.target==part && h.source==source
                && part.parentMob==parent && part.getParent()==parent && parent.level()==part.level()
                && entitled(h.arrow,part,source);
        if (h!=null) h.dragonForward=eligible?new DragonForward(part,parent,parent.getPhaseManager().getCurrentPhase()):null;
        try { return parent.hurt(part,source,amount); }
        finally { if (h!=null) h.dragonForward=previous; }
    }
    /** Consumed only by the zero-damage operand of native sitting-phase Arrow rejection. */
    public static boolean consumeDragon(EnderDragon parent, DragonPhaseInstance phase, DamageSource source) {
        Hit h=CURRENT.get();
        DragonForward f=h==null?null:h.dragonForward;
        if (h==null || h.consumed || f==null || h.target!=f.part || h.source!=source || f.parent!=parent
                || f.part.parentMob!=parent || f.part.getParent()!=parent || f.part.level()!=parent.level()
                || f.phase!=phase || parent.getPhaseManager().getCurrentPhase()!=phase
                || !(phase instanceof AbstractDragonSittingPhase) || !entitled(h.arrow,f.part,source)) return false;
        h.consumed=true;
        return true;
    }
}
