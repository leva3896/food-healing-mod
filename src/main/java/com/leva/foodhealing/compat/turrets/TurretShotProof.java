package com.leva.foodhealing.compat.turrets;

import java.util.UUID;

/** Non-persistent evidence of a native shot. Identity changes revoke, never transfer, a shot. */
public final class TurretShotProof {
    public record Identity(Object server, Object level, Object turret, UUID turretId,
                           Object player, UUID owner, Object connection) {
        public boolean complete() {
            return server != null && level != null && turret != null && turretId != null
                    && player != null && owner != null && connection != null;
        }
    }
    public record Skills(double base, double tacz, int ammo, boolean realm, boolean rush, int rushMultiplier,
                         int pursuit, boolean wolf) {
        public Skills(double base, double tacz, int ammo, boolean realm) {
            this(base, tacz, ammo, realm, false, 1, 0, false);
        }
        public boolean valid() {
            return Double.isFinite(base) && base >= 1 && Double.isFinite(tacz) && tacz >= 1
                    && ammo >= 0 && ammo <= 10;
        }
    }
    private final Identity fired;
    private final Skills skills;
    public TurretShotProof(Identity fired, Skills skills) {
        if (fired == null || !fired.complete() || skills == null || !skills.valid())
            throw new IllegalArgumentException("Invalid turret shot evidence");
        this.fired = fired; this.skills = skills;
    }
    public Skills resolve(Identity now, Skills current) {
        if (now == null || !now.complete() || current == null || !current.valid()
                || fired.server != now.server || fired.level != now.level || fired.turret != now.turret
                || !fired.turretId.equals(now.turretId) || fired.player != now.player
                || !fired.owner.equals(now.owner) || fired.connection != now.connection) return null;
        // Upgrades made while a projectile is in flight cannot retroactively empower it.
        return new Skills(Math.min(skills.base,current.base),Math.min(skills.tacz,current.tacz),
                Math.min(skills.ammo,current.ammo),skills.realm && current.realm, skills.rush && current.rush,
                Math.min(skills.rushMultiplier, current.rushMultiplier), Math.min(skills.pursuit, current.pursuit),
                skills.wolf && current.wolf);
    }
}
