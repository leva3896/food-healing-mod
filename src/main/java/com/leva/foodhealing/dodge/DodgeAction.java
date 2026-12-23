package com.leva.foodhealing.dodge;

/** Session-only. Direction uses Minecraft's forward/left positive convention. */
public final class DodgeAction {
    public final long start;
    public final int forward, left, duration;
    public final DodgeTravel travel;
    private final boolean legacyPeer;
    // Last actual step-up only. Never shared with another action or saved.
    double raisedFloor = Double.NaN;
    // A packet sampled before the climb may arrive several ticks after the
    // one-tick support check. Retain only the last climb of this action.
    private double stepFrom, stepTo = Double.NaN;
    private boolean queued;

    public DodgeAction(long start, int forward, int left) {
        this(start, forward, left, true);
    }

    /** Resolve the connection's curve once. Never switch it during an active dodge. */
    public DodgeAction(long start, int forward, int left, boolean sharedRollPace) {
        this.legacyPeer = !sharedRollPace;
        this.start = start;
        this.forward = forward;
        this.left = left;
        this.travel = DodgeTravel.select(forward, left);
        this.duration = forward > 0 ? 24 : 16;
    }

    public boolean usesRevisedRoll() { return forward > 0 && !legacyPeer; }

    /** ServerPlayer normally has 1.0 here, LocalPlayer 0.6. Use the owner's
     * normal limit for a server-driven dodge. Only a legacy host still
     * authoritatively climbs 1.0, so predict its existing limit in that case.
     * Leave custom base heights and Forge's separate step attribute alone. */
    float collisionStep(boolean server, float current) {
        if (server) return current == 1.0f ? .6f : current;
        return legacyPeer && current == .6f ? 1.0f : current;
    }

    void recordStep(double from, double to) {
        if (to > from) {
            stepFrom = from;
            stepTo = to;
        }
    }

    boolean couldTrailStep(double currentY, double packetY, float baseHeight) {
        // Forge's step-height attribute can allow a real climb higher than
        // maxUpStep(). Only extend the old limit as far as the previous floor.
        // The server still requires a solid collision at the proposed height.
        return currentY == stepTo && packetY < currentY
                && (currentY - packetY <= baseHeight || packetY >= stepFrom);
    }

    public boolean reserve(long tick) {
        long age = tick - start;
        if (queued || age < duration - 3 || age >= duration) return false;
        queued = true;
        return true;
    }

    public boolean chained(boolean moving) { return moving && queued; }
    public void dropReservation() { queued = false; }
    public boolean immune(long tick) { return tick >= start && tick - start < 6; }
    public boolean finished(long tick) { return tick - start >= duration; }

    /** Cumulative horizontal blocks after this many elapsed ticks. */
    public double distanceAt(double boundary) {
        return legacyPeer && forward > 0 ? DodgeTravel.originalRollAt(boundary) : travel.distanceAt(boundary);
    }

    public static boolean freeSprint(int activeRushStage) {
        return activeRushStage == 2 || activeRushStage == 3;
    }

    public record Balance(int food, float saturation) {}

    /** Vanilla food is integral. Return change in saturation when paying with a whole food point. */
    public static Balance charge(int food, float saturation, int activeRushStage) {
        if (freeSprint(activeRushStage)) return new Balance(food, saturation);
        if (!Float.isFinite(saturation) || saturation < 0 || food < 0) return null;
        if (saturation >= 1) return new Balance(food, saturation - 1);
        if (food == 0) return null;
        return new Balance(food - 1, saturation);
    }
}
