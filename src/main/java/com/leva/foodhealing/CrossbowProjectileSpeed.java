package com.leva.foodhealing;

import net.minecraft.nbt.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/** Server-owned projectile snapshot, independent of player state after launch. */
public final class CrossbowProjectileSpeed {
    public static final String MANUAL_ORIGIN = "prototype_machine_crossbow_manual_speed";
    public static final String AUTO_ORIGIN = "prototype_machine_crossbow_full_auto";
    private CrossbowProjectileSpeed() { }
    public static CompoundTag marker(Entity entity) { return entity.getPersistentData().getCompound(CrossbowProjectileProvenance.KEY); }
    private static boolean supported(Entity entity) {
        return entity.getType() == EntityType.ARROW || entity.getType() == EntityType.SPECTRAL_ARROW || entity.getType() == EntityType.FIREWORK_ROCKET;
    }
    public static boolean ownedOrigin(CompoundTag tag) {
        return MANUAL_ORIGIN.equals(tag.getString("Origin")) || AUTO_ORIGIN.equals(tag.getString("Origin"));
    }
    /** Recognize owned malformed speed claims too: never fall back to physical kinetic damage. */
    public static boolean claimsSpeed(Entity entity) {
        CompoundTag tag = marker(entity);
        return !entity.level().isClientSide && supported(entity) && ownedOrigin(tag)
                && tag.contains("SpeedEnhanced", Tag.TAG_BYTE) && tag.getByte("SpeedEnhanced") == 1;
    }
    public static boolean enhanced(Entity entity) {
        CompoundTag tag = marker(entity);
        return claimsSpeed(entity) && tag.contains("Version", Tag.TAG_INT)
                && (tag.getInt("Version") == 2 || (tag.getInt("Version") == 3 && entity instanceof AbstractArrow arrow && CrossbowInfinity.valid(arrow))
                    || (tag.getInt("Version") == 4 && CrossbowIFrames.valid(entity))
                    || (tag.getInt("Version") == 5 && CrossbowPower.valid(entity))
                    || (tag.getInt("Version") == 6 && CrossbowProjectileImmunity.valid(entity)))
                && tag.hasUUID("Shooter") && tag.hasUUID("Volley")
                && (!(entity instanceof AbstractArrow) || CrossbowDamageShadow.read(tag) != null);
    }
    public static Vec3 shadow(AbstractArrow arrow) { return enhanced(arrow) ? CrossbowDamageShadow.read(marker(arrow)) : null; }
    public static boolean rejectMalformed(AbstractArrow arrow) {
        if (claimsSpeed(arrow) && !enhanced(arrow)) { arrow.discard(); return true; }
        return false;
    }
    /** Called only by the exact native Crossbow spawn transaction, after native shoot noise. */
    public static void mark(Entity entity, UUID shooter, UUID volley, boolean fullAuto) {
        if (entity.level().isClientSide || !supported(entity)) return;
        CompoundTag tag = new CompoundTag(); tag.putInt("Version", 2);
        tag.putString("Origin", fullAuto ? AUTO_ORIGIN : MANUAL_ORIGIN);
        tag.putUUID("Shooter", shooter); tag.putUUID("Volley", volley);
        tag.putBoolean("SpeedEnhanced", true); tag.putBoolean("CleanupArrow", entity instanceof AbstractArrow);
        if (entity instanceof AbstractArrow) {
            Vec3 shadow = CrossbowDamageShadow.initial(entity.getDeltaMovement());
            if (shadow != null) CrossbowDamageShadow.write(tag, shadow);
        }
        entity.getPersistentData().put(CrossbowProjectileProvenance.KEY, tag);
        if (entity instanceof AbstractArrow arrow) rejectMalformed(arrow);
    }
    public static void advance(AbstractArrow arrow, double drag, boolean gravity) {
        if (!enhanced(arrow)) return;
        Vec3 next = CrossbowDamageShadow.step(shadow(arrow), drag, gravity);
        if (next == null) arrow.discard(); else CrossbowDamageShadow.write(marker(arrow), next);
    }
    /** Entity.load clamps each native Motion component above 10 to zero. Restore only a
     * valid owned speed arrow's finite saved Motion, after ForgeData has been loaded. */
    public static void restoreMotion(AbstractArrow arrow, CompoundTag saved) {
        if (rejectMalformed(arrow) || !enhanced(arrow)) return;
        ListTag motion = saved.getList("Motion", Tag.TAG_DOUBLE);
        Vec3 value = motion.size() == 3 ? new Vec3(motion.getDouble(0), motion.getDouble(1), motion.getDouble(2)) : null;
        if (CrossbowDamageShadow.finite(value)) arrow.setDeltaMovement(value); else arrow.discard();
    }
}
