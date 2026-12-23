package com.leva.foodhealing.dodge;

import java.util.function.DoubleUnaryOperator;
import java.util.function.Function;

/** Cumulative distance at a tick boundary, shared by prediction and server collision movement. */
public enum DodgeTravel {
    ROLL(4.5, 2, 20, 2.15, 6, 24, DodgeTravel::roll),
    SIDE(2.5, 1.5, 14, 2, 6, 16, travel -> travel.step(.032, travel.landingStart)),
    BACK(3.0, 1.5, 14, 2, 6, 16, travel -> travel.step(.035, travel.landingStart));

    public final double blocks;
    private final double push, originalEnd, exponent, area, landingStart, duration;
    private final DoubleUnaryOperator landing;

    DodgeTravel(double blocks, double push, double originalEnd, double exponent,
                int landingStart, int duration, Function<DodgeTravel, DoubleUnaryOperator> profile) {
        this.blocks = blocks;
        this.push = push;
        this.originalEnd = originalEnd;
        this.exponent = exponent;
        this.area = push / 2 + (originalEnd - push) / (exponent + 1);
        this.landingStart = landingStart;
        this.duration = duration;
        this.landing = profile.apply(this);
    }

    static DodgeTravel select(int forward, int left) {
        if (forward > 0) return ROLL;
        return left != 0 ? SIDE : BACK;
    }

    private double opening(double elapsed) {
        if (elapsed < push) return blocks * elapsed * elapsed / (2 * push * area);
        double remaining = (originalEnd - elapsed) / (originalEnd - push);
        double tail = (originalEnd - push) * Math.pow(remaining, exponent + 1) / (exponent + 1);
        return blocks * (1 - tail / area);
    }

    // A protocol-16 peer from before roll_pace still integrates this path.
    private static final DoubleUnaryOperator ORIGINAL_ROLL = ROLL.step(.035, 8);

    static double originalRollAt(double elapsed) {
        if (elapsed <= 0) return 0;
        if (elapsed >= ROLL.duration) return ROLL.blocks;
        return elapsed <= 8 ? ROLL.opening(elapsed) : ORIGINAL_ROLL.applyAsDouble(elapsed - 8);
    }

    private double joinSpeed(double at) {
        return blocks / area * Math.pow((originalEnd - at) / (originalEnd - push), exponent);
    }

    private DoubleUnaryOperator step(double floorSpeed, double join) {
        final double start = opening(join);
        final double span = duration - join;
        final double pushOff = (.10 - floorSpeed) * 4;
        final double brakeArea = blocks - start - floorSpeed * span - pushOff / 3;
        final double brakePower = (joinSpeed(join) - floorSpeed) * span / brakeArea;
        return t -> {
            double phase = Math.max(0, 1 - (span - t) / 4);
            return start + floorSpeed * t + brakeArea * (1 - Math.pow(1 - t / span, brakePower))
                    + pushOff * phase * phase * phase / 3;
        };
    }

    private static double cube(double x) {
        return x * x * x;
    }

    /** Preserve the opening through tick 5. Integrate the rest once per sample so even
     * fractional playback uses the same path. Only the per-tick difference is moved. */
    private DoubleUnaryOperator roll() {
        final double span = duration - landingStart;
        final double brake = 5, engage = .5, release = 3;
        final double stride = span - brake;
        final double start = opening(landingStart);
        final double speed = joinSpeed(landingStart);
        final double initialBrake = exponent * speed / (originalEnd - landingStart);

        // Ramp braking from the opening slope to the peak, then taper it to zero.
        // The integral of that trapezoid fixes the speed drop. Its first moment
        // fixes the travel above the minimum. Solve both with the stride area
        // so there is no distance left to correct at the last tick.
        final double width = brake - (engage + release) / 2;
        final double moment = brake * (brake - release) / 2 + (release * release - engage * engage) / 6;
        final double entryDrop = initialBrake * engage / 2;
        final double entryArea = initialBrake * engage * engage / 6;
        // Start accelerating at age 11. Shift weight gradually (u^2), then push
        // off with the trailing foot (u^8). Vanilla owns movement from age 24.
        final double exit = .108, shift = .40;
        final double strideArea = stride * (shift / 3 + (1 - shift) / 9);
        final double minimum = (blocks - start - entryArea - exit * strideArea
                - (speed - entryDrop) * moment / width) / (span - strideArea - moment / width);
        final double peak = (speed - minimum - entryDrop) / width;
        final double brakeArea = peak * moment + entryArea;

        return t -> {
            double distance = start + minimum * t + brakeArea;
            if (t < brake) {
                double left = brake - t;
                double remaining = peak * (cube(left) - cube(Math.max(0, left - release))) / (6 * release)
                        - (peak - initialBrake) * cube(Math.max(0, engage - t)) / (6 * engage);
                return distance - remaining;
            }
            double u3 = cube((t - brake) / stride);
            return distance + stride * (exit - minimum) * (shift * u3 / 3 + (1 - shift) * cube(u3) / 9);
        };
    }

    public double distanceAt(double elapsed) {
        if (elapsed <= 0) return 0;
        if (elapsed >= duration) return blocks;
        if (elapsed <= landingStart) return opening(elapsed);
        return landing.applyAsDouble(elapsed - landingStart);
    }
}
