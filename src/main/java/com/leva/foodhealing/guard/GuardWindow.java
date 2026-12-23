package com.leva.foodhealing.guard;

/** One uninterrupted use. Ages are measured on the server's game clock. */
public final class GuardWindow {
    public static final int BASE_TICKS = 16;
    public enum Result { NORMAL, JUST }
    private final long raised;
    private boolean latched;

    public GuardWindow(long raised) { this.raised = raised; }

    public Result blocked(long now, int windowTicks) {
        long age = now - raised;
        if (age >= 0 && age < windowTicks) latched = true;
        return latched ? Result.JUST : Result.NORMAL;
    }
}

