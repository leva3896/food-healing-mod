package com.leva.foodhealing.client;

/** The same effective decision gates numeric rendering and vanilla health cancellation. */
public final class HudVisibility {
    private HudVisibility() { }
    public static boolean health(boolean preference, boolean overflowingBars) {
        return preference && !overflowingBars;
    }
}
