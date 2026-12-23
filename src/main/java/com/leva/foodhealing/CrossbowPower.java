package com.leva.foodhealing;

import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;

/** Launch-owned Power snapshot. No item mutation, entity baseDamage mutation or extra damage call. */
public final class CrossbowPower {
    public static final String FIELD = "PowerLevel";
    public static final String ORIGIN = "prototype_machine_crossbow_power";
    private CrossbowPower() { }
    public static int level(ItemStack weapon) {
        int found = 0;
        int allowedMax = com.leva.foodhealing.compat.ApotheosisPowerCompat.allowedMax();
        for (Tag entry : weapon.getEnchantmentTags()) {
            if (!(entry instanceof CompoundTag tag) || !"minecraft:power".equals(tag.getString("id"))) continue;
            if (found != 0 || !(tag.contains("lvl", Tag.TAG_SHORT) || tag.contains("lvl", Tag.TAG_INT))) return 0;
            int raw = tag.getInt("lvl");
            if (raw < 1 || raw > allowedMax) return 0;
            found = raw;
        }
        return found;
    }
    private static boolean bool(CompoundTag m, String key) {
        return m.contains(key, Tag.TAG_BYTE) && (m.getByte(key) == 0 || m.getByte(key) == 1);
    }
    public static boolean supported(Entity e) {
        return e.getClass() == Arrow.class || e.getClass() == SpectralArrow.class || e.getClass() == FireworkRocketEntity.class;
    }
    public static boolean valid(Entity e) {
        if (!(e.level() instanceof ServerLevel) || !supported(e)) return false;
        CompoundTag m = CrossbowProjectileSpeed.marker(e);
        if (m.getInt("Version") == 6) return CrossbowProjectileImmunity.valid(e) && m.contains(FIELD, Tag.TAG_INT);
        boolean arrow = e instanceof AbstractArrow, speed = m.getBoolean("SpeedEnhanced");
        boolean origin = ORIGIN.equals(m.getString("Origin")) || CrossbowIFrames.ORIGIN.equals(m.getString("Origin"))
                || CrossbowInfinity.ORIGIN.equals(m.getString("Origin")) || CrossbowProjectileSpeed.ownedOrigin(m);
        if (!origin || !m.contains("Version", Tag.TAG_INT) || m.getInt("Version") != 5
                || !m.contains(FIELD, Tag.TAG_INT) || m.getInt(FIELD) < 1 || m.getInt(FIELD) > 127
                || !m.hasUUID("Shooter") || !m.hasUUID("Volley")
                || !bool(m, "SpeedEnhanced") || !bool(m, "CleanupArrow")
                || !bool(m, CrossbowIFrames.FLAG) || !bool(m, CrossbowIFrames.PVP)
                || (!arrow && m.getBoolean("CleanupArrow"))) return false;
        if (speed && (!CrossbowProjectileSpeed.ownedOrigin(m) || (arrow && CrossbowDamageShadow.read(m) == null))) return false;
        if (arrow && (speed || m.getBoolean(CrossbowIFrames.FLAG) || m.contains(CrossbowInfinity.FIELD)) && !m.getBoolean("CleanupArrow")) return false;
        // A live marker cannot silently replace the level captured at launch/load.
        if (e instanceof CrossbowPowerSnapshot snapshot && snapshot.foodhealing$capturedPower() >= 0
                && snapshot.foodhealing$capturedPower() != m.getInt(FIELD)) return false;
        return !m.contains(CrossbowInfinity.FIELD) || (e.getClass() == Arrow.class
                && bool(m, CrossbowInfinity.FIELD) && m.getBoolean(CrossbowInfinity.FIELD));
    }
    static void mark(Entity entity, UUID shooter, UUID volley, int level, boolean pvp) {
        if (!(entity.level() instanceof ServerLevel) || !supported(entity) || entity.isRemoved() || level < 1 || level > 127) return;
        CompoundTag m = CrossbowProjectileSpeed.marker(entity).copy();
        if (!m.contains("Origin", Tag.TAG_STRING)) m.putString("Origin", ORIGIN);
        if (!m.hasUUID("Volley")) m.putUUID("Volley", volley);
        m.putUUID("Shooter", shooter);
        if (!m.contains("SpeedEnhanced")) m.putBoolean("SpeedEnhanced", false);
        if (!m.contains("CleanupArrow")) m.putBoolean("CleanupArrow", false);
        if (!m.contains(CrossbowIFrames.FLAG)) m.putBoolean(CrossbowIFrames.FLAG, false);
        m.putBoolean(CrossbowIFrames.PVP, pvp);
        m.putInt("Version", 5); m.putInt(FIELD, level);
        entity.getPersistentData().put(CrossbowProjectileProvenance.KEY, m);
        if (entity instanceof CrossbowPowerSnapshot snapshot) snapshot.foodhealing$capturePower(level, level);
    }
    /** Validate saved structure separately from provider support; never rewrite the saved marker. */
    public static void restore(Entity entity) {
        if (!(entity instanceof CrossbowPowerSnapshot snapshot)) return;
        snapshot.foodhealing$capturePower(-1, 0);
        if (!valid(entity)) return;
        int stored = CrossbowProjectileSpeed.marker(entity).getInt(FIELD);
        int allowed = stored <= 5 ? 5 : com.leva.foodhealing.compat.ApotheosisPowerCompat.allowedMax();
        snapshot.foodhealing$capturePower(stored, stored <= allowed ? stored : 0);
    }
    public static double bonus(Projectile projectile, Entity target) {
        if (!valid(projectile) || target.level() != projectile.level()) return 0;
        CompoundTag m = CrossbowProjectileSpeed.marker(projectile);
        UUID shooter = m.getUUID("Shooter");
        Entity owner = projectile.getOwner();
        if (owner != null && (!(owner instanceof ServerPlayer) || !owner.getUUID().equals(shooter))) return 0;
        if (target instanceof Player && (!m.getBoolean(CrossbowIFrames.PVP) || !(owner instanceof ServerPlayer live)
                || live.isRemoved() || !live.isAlive() || live.level() != target.level()
                || live.server.getPlayerList().getPlayer(shooter) != live)) return 0;
        // ServerPlayer.hurt retains native PvP/team/spawn/immunity rejection after this operand.
        int effective = projectile instanceof CrossbowPowerSnapshot snapshot ? snapshot.foodhealing$effectivePower() : 0;
        return effective > 0 ? effective * 0.5D + 0.5D : 0;
    }
}
