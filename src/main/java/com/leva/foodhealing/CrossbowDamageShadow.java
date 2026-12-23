package com.leva.foodhealing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

/** Damage-only velocity. Never moves, collides, spawns, or consumes randomness. */
public final class CrossbowDamageShadow {
    public static final double SCALE = 5.0D;
    private CrossbowDamageShadow() { }
    public static boolean finite(Vec3 v) {
        return v != null && Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z)
                && Double.isFinite(v.lengthSqr()) && Float.isFinite((float)v.length());
    }
    public static Vec3 initial(Vec3 physical) {
        return finite(physical) ? physical.scale(1.0D / SCALE) : null;
    }
    /** Native AbstractArrow.tick: float drag widened to double, then float 0.05 gravity.
     * The caller reads the actual native drag and gravity regime at that callsite. */
    public static Vec3 step(Vec3 shadow, double nativeDrag, boolean gravity) {
        if (!finite(shadow) || !Double.isFinite(nativeDrag)) return null;
        Vec3 next = shadow.scale(nativeDrag);
        if (gravity) next = next.subtract(0.0D, (double)0.05F, 0.0D);
        return finite(next) ? next : null;
    }
    public static Vec3 read(CompoundTag marker) {
        if (!marker.contains("DamageShadowX", Tag.TAG_DOUBLE) || !marker.contains("DamageShadowY", Tag.TAG_DOUBLE)
                || !marker.contains("DamageShadowZ", Tag.TAG_DOUBLE)) return null;
        Vec3 value = new Vec3(marker.getDouble("DamageShadowX"), marker.getDouble("DamageShadowY"), marker.getDouble("DamageShadowZ"));
        return finite(value) ? value : null;
    }
    public static void write(CompoundTag marker, Vec3 shadow) {
        if (!finite(shadow)) throw new IllegalArgumentException("Invalid crossbow damage shadow");
        marker.putDouble("DamageShadowX", shadow.x); marker.putDouble("DamageShadowY", shadow.y); marker.putDouble("DamageShadowZ", shadow.z);
    }
}
