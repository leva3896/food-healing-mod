package com.leva.foodhealing.client;

import com.leva.foodhealing.dodge.DodgeAction;
import com.leva.foodhealing.dodge.DodgeBoundary;

/** Owner-side prediction only. World time packets can skip or repeat an age.
 * Spend each horizontal increment once, in player updates, including blocked steps.
 * The server still owns the origin, endpoint, chain, cost, and immunity. */
public final class DodgePlayback {
    static final int REJOIN_STEP = 9;
    private final DodgeAction action;
    private int steps;
    private double distance;
    private double endX, endZ;
    private int freeTicks;
    private double firstX, firstZ;
    private double confirmationGap;

    public DodgePlayback(DodgeAction action) {
        this.action = action;
    }

    /** The owner receives a start, not a late tracking snapshot. World clocks
     * can differ by more than an entire roll on join, even on a local server.
     * Only observers can need a partial clip when they start tracking a player. */
    public static int initialFrame(DodgeAction action, long now, boolean owner) {
        long elapsed = now - action.start;
        return !owner && elapsed > 0 && elapsed < action.duration ? (int)elapsed : 0;
    }

    public int steps() { return steps; }

    public boolean moving() { return steps < action.duration; }

    /** A server catch-up burst can finish the action before the local player
     * has processed even half of it. Outside the short handoff interval, wait
     * only for a mathematically matching endpoint. Never extend the clip. */
    public boolean canDeferBoundary(double dx, double dz, double headingX, double headingZ) {
        if (!moving()) return false;
        if (action.duration - steps <= DodgeBoundary.WINDOW) return true;
        double remaining = action.travel.blocks - distance;
        return Math.abs(dx - remaining * headingX) < 1.0E-6
                && Math.abs(dz - remaining * headingZ) < 1.0E-6;
    }

    public double advance() {
        if (!moving()) return 0;
        double target = action.distanceAt(++steps);
        if (confirmationGap > 0 && steps < REJOIN_STEP) {
            // If a chained start arrived late the first ordinary step(s) are
            // already on the confirmed path. Keep that lead-in, then converge
            // from behind during deceleration. Never repay a blocked quantum.
            double t = Math.max(0, (steps - 3.0) / (REJOIN_STEP - 3));
            target -= confirmationGap * (1 - t * t * (3 - 2 * t));
        }
        double dx = target - distance;
        distance = target;
        return dx;
    }

    public void rememberEnd(double x, double z) {
        endX = x;
        endZ = z;
    }

    /** A stop delivered BEFORE the last owner update can confirm the
     * endpoint without a later vanilla impulse. Compare its position to the
     * actual (collision-limited) last move starting at the previous tick.
     * Any other mismatch, including a blocked landing, is still corrected. */
    public boolean confirmsBeforeImpulse(double x, double z, double vanillaX, double vanillaZ) {
        return confirms(x + vanillaX, z + vanillaZ);
    }

    /** Observe at most two free ticks while the server reply is in flight.
     * Do not speculate about a reservation or change vanilla movement. */
    public void observeWalk(double x, double z, boolean clear) {
        if (freeTicks < 0) return;
        if (!clear || freeTicks == 2) {
            freeTicks = -1;
            return;
        }
        if (++freeTicks == 1) {
            firstX = x;
            firstZ = z;
        }
    }

    private static boolean onPath(double dx, double dz, double hx, double hz) {
        return Math.abs(dx * hz - dz * hx) < 1.0E-7 && dx * hx + dz * hz > .04;
    }

    /** Only a confirmed, contiguous action at the exact previous endpoint.
     * Require unobstructed walking along the NEW heading. Real differences,
     * turns off the line and teleports still take normal reconciliation. */
    public boolean join(DodgePlayback previous, double originX, double originZ,
                        double x, double z, double hx, double hz) {
        if (previous == null || previous.freeTicks < 1 || steps != 0
                || action.start != previous.action.start + previous.action.duration
                || !previous.confirms(originX, originZ)) return false;
        if (!onPath(previous.firstX - originX, previous.firstZ - originZ, hx, hz)) return false;
        if (previous.freeTicks == 2) {
            if (!onPath(x - previous.firstX, z - previous.firstZ, hx, hz)) return false;
        } else if (x != previous.firstX || z != previous.firstZ) return false;
        double walked = (x - originX) * hx + (z - originZ) * hz;
        double scheduled = action.distanceAt(previous.freeTicks);
        if (!(walked <= scheduled)) return false;
        distance = walked;
        steps = previous.freeTicks;
        confirmationGap = scheduled - walked;
        return true;
    }

    /** Compare a delayed confirmation with the predicted boundary, not the
     * player's current position after legitimate walking or external motion. */
    public boolean confirms(double x, double z) {
        return !moving() && Math.abs(endX - x) < 1.0E-6 && Math.abs(endZ - z) < 1.0E-6;
    }
}
