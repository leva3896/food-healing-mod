package com.leva.foodhealing;

import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import java.util.UUID;

/** Launch authority, independent of current inventory/toggles, and a single native hurt permit.
 * No additional damage call, damage type, target timer write, or event is introduced. */
public final class CrossbowIFrames {
    public static final String ORIGIN = "prototype_machine_crossbow_iframe";
    public static final String FLAG = "IFrameBypass";
    public static final String PVP = "EnhancedPvPAtLaunch";
    private static final ThreadLocal<Hit> CURRENT = new ThreadLocal<>();
    private CrossbowIFrames() { }

    private static boolean supported(Entity entity) {
        return entity.getClass() == Arrow.class || entity.getClass() == SpectralArrow.class
                || entity.getClass() == FireworkRocketEntity.class;
    }
    private static boolean bool(CompoundTag m, String key) {
        return m.contains(key, Tag.TAG_BYTE) && (m.getByte(key) == 0 || m.getByte(key) == 1);
    }
    /** Strict v4 envelope, including the older speed/free-ammo contracts. No recursion into those codecs. */
    public static boolean valid(Entity entity) {
        if (!(entity.level() instanceof ServerLevel) || !supported(entity)) return false;
        CompoundTag m = CrossbowProjectileSpeed.marker(entity);
        if (m.getInt("Version") == 6) return CrossbowProjectileImmunity.valid(entity) && m.getBoolean(FLAG);
        if (m.getInt("Version") == 5) return CrossbowPower.valid(entity) && m.getBoolean(FLAG);
        boolean arrow = entity instanceof AbstractArrow;
        boolean origin = ORIGIN.equals(m.getString("Origin")) || CrossbowProjectileSpeed.ownedOrigin(m)
                || CrossbowInfinity.ORIGIN.equals(m.getString("Origin"));
        if (!origin || !m.contains("Version", Tag.TAG_INT) || m.getInt("Version") != 4
                || !bool(m, FLAG) || !m.getBoolean(FLAG) || !bool(m, PVP)
                || !m.hasUUID("Shooter") || !m.hasUUID("Volley")
                || !bool(m, "CleanupArrow") || m.getBoolean("CleanupArrow") != arrow
                || !bool(m, "SpeedEnhanced")) return false;
        if (m.getBoolean("SpeedEnhanced") && (!CrossbowProjectileSpeed.ownedOrigin(m)
                || (arrow && CrossbowDamageShadow.read(m) == null))) return false;
        return !m.contains(CrossbowInfinity.FIELD) || (entity.getClass() == Arrow.class
                && bool(m, CrossbowInfinity.FIELD) && m.getBoolean(CrossbowInfinity.FIELD));
    }
    /** Invoked only from the exact server CrossbowShotEffects native spawn scope. */
    static void mark(Entity entity, UUID shooter, UUID volley, boolean pvp) {
        if (!(entity.level() instanceof ServerLevel) || !supported(entity) || entity.isRemoved()) return;
        CompoundTag m = CrossbowProjectileSpeed.marker(entity).copy();
        if (!m.contains("Origin", Tag.TAG_STRING)) m.putString("Origin", ORIGIN);
        if (!m.hasUUID("Volley")) m.putUUID("Volley", volley);
        m.putUUID("Shooter", shooter);
        if (!m.contains("SpeedEnhanced")) m.putBoolean("SpeedEnhanced", false);
        m.putBoolean("CleanupArrow", entity instanceof AbstractArrow);
        m.putInt("Version", 4); m.putBoolean(FLAG, true); m.putBoolean(PVP, pvp);
        entity.getPersistentData().put(CrossbowProjectileProvenance.KEY, m);
    }
    private static boolean entitled(Projectile projectile, LivingEntity target, DamageSource source) {
        if (!valid(projectile) || projectile.level() != target.level() || source.getDirectEntity() != projectile) return false;
        if (!(projectile instanceof AbstractArrow ? source.is(DamageTypes.ARROW) : source.is(DamageTypes.FIREWORKS))) return false;
        UUID shooter = CrossbowProjectileSpeed.marker(projectile).getUUID("Shooter");
        // Native ownerless Arrow uses itself as causing entity; Firework uses null.
        Entity owner = projectile.getOwner(), cause = source.getEntity();
        if (owner == null) {
            // The owner may disconnect inside Attack after native constructed the source.
            if (cause != null && cause != projectile
                    && (!(cause instanceof ServerPlayer) || !cause.getUUID().equals(shooter))) return false;
        } else if (cause != owner || !owner.getUUID().equals(shooter)) return false;
        if (!(target instanceof Player)) return true; // Persisted launch snapshot remains valid after logout.
        if (!CrossbowProjectileSpeed.marker(projectile).getBoolean(PVP)
                || !(projectile.getOwner() instanceof ServerPlayer live) || source.getEntity() != live
                || live.isRemoved() || !live.isAlive() || live.level() != target.level()
                || !live.getUUID().equals(shooter)) return false;
        return live.server.getPlayerList().getPlayer(shooter) == live;
        // ServerPlayer.hurt still performs live PvP/team/spawn/general immunity checks before the branch.
    }
    private static final class Hit {
        final ServerLevel level; final Projectile projectile; final LivingEntity target;
        final DamageSource source; final CompoundTag marker; final UUID shooter;
        final int expectedDepth; int depth; boolean consumed;
        Hit(Projectile projectile, LivingEntity target, DamageSource source) {
            this.level = (ServerLevel)projectile.level(); this.projectile = projectile;
            this.target = target; this.source = source; marker = CrossbowProjectileSpeed.marker(projectile);
            shooter = marker.getUUID("Shooter");
            expectedDepth = target instanceof ServerPlayer ? 3 : target instanceof Player ? 2 : 1;
        }
    }
    /** Replace exactly the existing native invocation. Reentrant projectile wrappers receive no permit. */
    public static boolean hurt(Projectile projectile, Entity target, DamageSource source, float amount) {
        Hit previous = CURRENT.get();
        Hit hit = previous == null && target instanceof LivingEntity living && entitled(projectile, living, source)
                ? new Hit(projectile, living, source) : null;
        CURRENT.set(hit);
        try { return target.hurt(source, amount); }
        finally { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); }
    }
    /** Count all three native layers: ServerPlayer -> Player -> LivingEntity.
     * Player's Attack event occurs before LivingEntity.hurt, so only counting LivingEntity is unsafe.
     * A caught nested exception can only fail closed; the enclosing invocation finally always restores scope. */
    public static void enterHurt() { Hit h = CURRENT.get(); if (h != null) h.depth++; }
    public static void exitHurt() { Hit h = CURRENT.get(); if (h != null) h.depth--; }
    public static void exitLivingHurt(LivingEntity target, DamageSource source, boolean accepted) {
        Hit h = CURRENT.get();
        // A same-source callback can hit a previously vulnerable target before the outer branch.
        // Its native accepted hit already spent this physical context: keep the outer native
        // lastHurt comparison rather than granting a second full hit. Rejected nested calls
        // do not steal the outer permit; different sources/targets remain independent.
        if (h != null && accepted && h.depth > h.expectedDepth && h.target == target && h.source == source)
            h.consumed = true;
        exitHurt();
    }
    public static boolean consume(LivingEntity target, DamageSource source) {
        Hit h = CURRENT.get();
        if (h == null || h.consumed || h.depth != h.expectedDepth || h.target != target || h.source != source
                || target.level() != h.level || h.projectile.level() != h.level
                || CrossbowProjectileSpeed.marker(h.projectile) != h.marker
                || !h.marker.hasUUID("Shooter") || !h.shooter.equals(h.marker.getUUID("Shooter"))
                || !entitled(h.projectile, target, source)) return false;
        h.consumed = true;
        return true;
    }
    static boolean active() { return CURRENT.get() != null; }
}
