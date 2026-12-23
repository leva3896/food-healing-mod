package com.leva.foodhealing.dodge;

/** The union of intervals for committed actions. Motion and reservation never own this clock. */
public final class EvadeWindow {
    private long start;
    private int remaining;

    public static int duration(int rank) { return rank < 0 || rank > 5 ? 6 : 6 * (1 + rank); }

    void open(long now, int rank) {
        long age = now - start;
        int tail = age >= 0 && age < remaining ? remaining - (int) age : 0;
        start = now;
        remaining = Math.max(tail, duration(rank));
    }

    boolean contains(long now) {
        long age = now - start;
        return age >= 0 && age < remaining;
    }
}
