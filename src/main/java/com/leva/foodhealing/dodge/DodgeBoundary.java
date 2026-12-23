package com.leva.foodhealing.dodge;

/** A move sent before the last server step can arrive just after the handoff.
 * Match only the owner's exact, already consumed positions on the same floor.
 * Once new motion starts (or the short window expires), never filter a return. */
public final class DodgeBoundary {
    // The initial ATM9 catch-up burst placed the owner six updates behind.
    // Keep a longer trail only to recognize larger, observed bursts.
    public static final int WINDOW = 8;
    private static final int MAX_STEPS = 24;
    private final double[] xs = new double[MAX_STEPS], zs = new double[MAX_STEPS];
    private int count, limit, latestSample;
    private double floor, endX, endZ;
    private long finish;
    private boolean armed;

    /** The previous server impulse may decay, stop at a wall or be fully
     * clipped on one axis. Do not retain an unrelated displacement. */
    static boolean matchesImpulse(double vx, double vz, double dx, double dz, boolean clippedX, boolean clippedZ) {
        return (dx != 0 || dz != 0) && matchesAxis(vx, dx, clippedX) && matchesAxis(vz, dz, clippedZ);
    }

    private static boolean matchesAxis(double v, double delta, boolean clipped) {
        if (delta == 0 || Math.abs(v - delta) < 1.0E-7) return true;
        // Use only the actual, shorter server move into a solid face.
        return clipped && v * delta > 0 && Math.abs(delta) < Math.abs(v);
    }

    /** Horizontal drag applied *after* a verified impulse step. A move
     * packet can report the takeoff floor again while the server's own
     * impulse is already airborne (or still show air just after landing).
     * Accept only the two ordinary drag signatures, never another force. */
    static float flatDrag(double rise, double dx, double dz, double vx, double vz) {
        float air = .91F, ground = .6F * air;
        if ((dx == 0 && dz == 0) || !Double.isFinite(rise) || rise < 0) return Float.NaN;
        boolean normal = Math.abs(vx - dx * air) < 1.0E-8 && Math.abs(vz - dz * air) < 1.0E-8;
        boolean floor = Math.abs(vx - dx * ground) < 1.0E-8 && Math.abs(vz - dz * ground) < 1.0E-8;
        return normal || floor ? (rise > 0 ? air : ground) : Float.NaN;
    }

    /** The upward component the owner actually received, including
     * ClientboundSetEntityMotionPacket precision. Only used to select
     * horizontal drag, never to move the player vertically. */
    static double launch(double velocity) {
        return (int)(Math.min(velocity, 3.9) * 8000) / 8000.0;
    }

    /** Use the speed already sent to the owner, without changing the
     * signed integer on the wire. In rare cases double division followed
     * by truncation loses a second quantum, so round back toward the
     * original value by just one ulp. Unrepresentable forces are untouched. */
    static double sharedSpeed(double velocity) {
        if (!Double.isFinite(velocity) || Math.abs(velocity) > 3.9) return velocity;
        int original = (int)(velocity * 8000);
        double rounded = original / 8000.0;
        return (int)(rounded * 8000) == original ? rounded : Math.nextAfter(rounded, velocity);
    }

    static double travelY(double velocity) {
        return Math.abs(velocity) < .003 ? 0 : velocity;
    }

    static double gravityStep(double velocity, double gravity) {
        return (travelY(velocity) - gravity) * .98F;
    }

    public boolean armed() { return armed; }

    public void clear() {
        count = 0;
        armed = false;
    }

    public void record(double x, double y, double z) {
        if (y != floor) clear();
        floor = y;
        if (count < MAX_STEPS) {
            xs[count] = x;
            zs[count++] = z;
        }
    }

    public void finish(long tick, double x, double y, double z) {
        finish = tick;
        limit = WINDOW;
        latestSample = -1;
        endX = x;
        endZ = z;
        armed = count > 0 && y == floor;
    }

    public boolean echo(long tick, double x, double y, double z, double packetX, double packetY, double packetZ) {
        if (!armed) return false;
        if (tick < finish || tick - finish >= limit || x != endX || y != floor || z != endZ || packetY != floor) {
            clear();
            return false;
        }
        if (packetX == endX && packetZ == endZ) {
            clear();
            return false;
        }
        for (int i = 0; i < count; i++) {
            if (Math.abs(packetX - xs[i]) < 1.0E-7 && Math.abs(packetZ - zs[i]) < 1.0E-7) {
                // Login catch-up can widen between successive packets. Only a
                // later point in this exact trail confirms ongoing progress.
                // Repeated axis reads, duplicates and older samples cannot
                // extend the window. Keep an absolute cap from finish.
                if (i > latestSample) {
                    latestSample = i;
                    int elapsed = (int)(tick - finish);
                    limit = Math.max(limit, Math.min(count, elapsed + (count - i) + 2));
                }
                return true;
            }
        }
        // Any other horizontal packet is ordinary movement, even a small reversal.
        clear();
        return false;
    }
}
