package com.leva.foodhealing.client;

import com.leva.foodhealing.dodge.DodgeAction;

/** Render-only transfer of weight from the landing foot into the first walking stride. */
public final class DodgeRecovery {
    public static final int FOLLOW_THROUGH = 4;

    private DodgeRecovery() {}

    public static boolean leavesStep(double forward, double cross) {
        return forward < .055 || Math.abs(cross) > forward * .55;
    }

    /** A change of heading need not lift a supporting foot. Keep it
     * planted on a turn while it is still within a bent leg's reach.
     * A real reversal or a stop unloads the foot immediately. */
    public static boolean pivotInReach(double forward, double cross, double x, double z, double projected) {
        double speed = Math.hypot(forward, cross);
        // If the turn has already taken the hip more than three pixels
        // past the support, free the old foot even at short range.
        return forward > 0 && speed >= .055 && x * x + z * z <= .48 * .48
                && projected >= -.1875 * speed;
    }

    public static boolean runOut(DodgeAction action, double x, double z) {
        return action.forward <= 0 && continues(z, x);
    }

    public static boolean continues(double forward, double cross) {
        return forward >= .05 && forward <= .19 && Math.abs(cross) < forward * .12;
    }

    /** Start with both knees loaded. Extend the incoming calf as it
     * takes weight, then fold the outgoing knee into the normal stride. */
    public static float landNext(float t) {
        return takeover((t - .28f) * (2 / 1.48f)) * (1 - takeover((t - 2.65f) * (2 / 1.35f)));
    }

    /** A support target is useful only when the free foot would be
     * behind the hips as vanilla walking resumes. Estimate the half-step
     * from the first observed delta, once. This never advances the walk
     * animation or alters the stride for the rest of the walk. */
    public static float secondSupport(DodgeAction action, boolean toRun, float walkPos, double forward) {
        // HumanoidModel uses .6662 radian per walk unit. With the ordinary
        // ground acceleration, the following 2.5 updates add approximately
        // .75 radians walking, .98 sprinting (.098 and .1274 blocks first).
        double lookAhead = Math.min(1.15, forward * 7.65);
        double phase = .6662f * walkPos + lookAhead;
        int side = stanceSide(action);
        if (action.forward < 0 && action.left == 0 && !toRun) side = -side;
        // This is a one-time choice of supporting leg, not a per-frame
        // blend. An average of opposite footfalls leaves both soles
        // sliding together at the crossover. Only the strength of the
        // chosen contact blends with time.
        // Exactly at the crossover a positional test is ambiguous.
        // Inspect at most half a walking update ahead as well, so the
        // foot about to pass under the body can accept the weight.
        // The stock gait swings legs toward the front. If the actor
        // is still moving sideways or back, let the original support
        // lead through the entire narrow pass under the hips.
        if (!toRun && action.forward <= 0)
            return Math.cos(phase) * side >= -Math.sin(Math.PI / 9) ? 1 : 0;
        double halfTick = Math.min(.32, 2.90 * forward);
        return Math.cos(phase) * side >= -.10 || Math.cos(phase + halfTick) * side >= 0 ? 1 : 0;
    }

    public static float releaseWalk(float incoming) {
        return 1 - takeover(incoming * (2 / 1.3f));
    }

    public static float passNext(float t) {
        return takeover((t - .85f) * (2 / 1.25f)) * (1 - takeover((t - 2.95f) * (2 / 1.05f)));
    }

    public static boolean lastInterval(DodgeAction action, float age, float incoming) {
        return age >= action.duration - 1 && age < action.duration && incoming == 0;
    }

    /** The angle congruent to value closest to the previous turn. Wrapping
     * independently at 180 degrees would flip a half-weight pose by 180. */
    public static float nearYaw(float previous, float value) {
        return (float)(value - 360.0 * Math.floor(((double)value - previous + 180) / 360.0));
    }

    public static boolean fullTurn(DodgeAction action, float end) {
        return end >= 4 && end <= (action.forward > 0 ? 11 : 8);
    }

    /** Keep a fresh take-off distinct from an already loaded knee.
     * On the stock tracks both the knee and its blend weight ramp to near
     * maximum by .9 ticks. Sample the flexion earlier under a single ramp
     * to avoid a one-frame snap. Rejoin the original push at 2.1 ticks. */
    public static DodgeClips.Key stepIn(DodgeClips clip, float age, float lead) {
        final float push = 2.1f;
        if (age >= push) return clip.sample(age);
        boolean fresh = lead == 0;
        float gain = takeover(fresh ? age * (2 / 1.2f) : age);
        float offset = fresh ? .60f : lead;
        var k = clip.sample(age + offset * (1 - age / push));
        return new DodgeClips.Key(k.weight() * gain, k.pitch() * gain, k.bank() * gain, k.lift() * gain,
                k.chest(), k.neck(), k.shift() * gain, k.leadArm(), k.trailArm(), k.leadLeg(), k.trailLeg(), k.twist());
    }

    /** Introduce a late confirmed chain from the current stride and
     * rejoin its animation clock before the landing blend. */
    public static float confirmedAge(float age, int delay) {
        if (delay == 0 || age >= DodgePlayback.REJOIN_STEP) return age;
        float phase = 2 * (age - delay) / (DodgePlayback.REJOIN_STEP - delay);
        return Math.max(0, age - delay * (1 - takeover(phase)));
    }

    /** Sample once, as a confirmed action begins. While the trailing foot
     * is still passing, take a little more of the original wind-up on each
     * successive tick. A fully recovered actor uses the ordinary clip. */
    public static float entryLead(float phase) {
        if (phase >= FOLLOW_THROUGH) return 0;
        return 1.45f - .325f * Math.max(0, phase - 1);
    }

    /** Move weight off the leading foot before extending it sideways. */
    public static float unload(float age) {
        return .48f * takeover(3.5f * age) * (1 - takeover(2 * (age - .56f)));
    }

    /** Toe clearance follows the support envelope. Ease it out as the
     * previously planted leg leads the next side step. */
    public static float clearance(float support, float unload) {
        return .26f * support * Math.max(0, 1 - 2 * unload);
    }

    /** The incoming clip gains full joint control over its first two ticks in a chain. */
    public static float takeover(float age) {
        float t = Math.max(0, Math.min(1, age / 2));
        return t * t * (3 - 2 * t);
    }

    /** Let measured vanilla limb motion displace the authored passing pose as speed returns. */
    public static float assist(float walkSpeed) {
        float t = Math.max(0, Math.min(1, (walkSpeed - .32f) / .58f));
        return 1 - .60f * t * t * (3 - 2 * t);
    }

    /** Angles in radians. A flexed knee moves the ankle back, so compensate at
     * the hip. Only the render pose follows the contact, never the camera or hitbox. */
    public record Step(float stancePitch, float swingPitch, float stanceRoll, float swingRoll,
                       float stanceKnee, float swingKnee, float drive) {}

    /** Hold the support foot only through the loaded part of the step.
     * Ease out before vanilla stride takes over, including when turning. */
    public static float plantWeight(float phase) {
        return takeover(2 * (phase + 3)) * (1 - takeover(phase - .40f));
    }

    public static Step contact(float forward, float left, boolean supportLeft, float phase) {
        float f = Math.max(-.65f, Math.min(.65f, forward / .72f));
        float l = Math.max(-.6f, Math.min(.6f, left / .72f));
        float side = supportLeft ? 1 : -1;
        float pass = 1 - takeover(phase - .85f);
        float stance = .20f + .20f * pass;
        float swing = .28f + .70f * pass;
        // The feet gather under the hips, then separate again as the trailing
        // foot accepts weight. Do not cross the legs on a lateral reversal.
        float spread = (float)Math.sqrt(l*l + .004f) - .04f;
        return new Step(-f - .5f * stance, (.83f - .10f * pass) * f - .70f * swing,
                -side * (.18f + .91f * spread), side * (.14f + .73f * spread),
                stance, swing, .28f - .48f * f);
    }

    /** Keep one knee flexed when the returning vanilla cycle passes
     * through vertical. Standing still or already mid-stride needs no help. */
    public static float passingKnee(float knee, float speed, float separation) {
        float moving = takeover((speed - .05f) * 6);
        float crossing = 1 - takeover(Math.abs(separation) * 2.5f);
        return Math.max(0, .88f - knee) * moving * crossing;
    }

    /** Damp a straight-leg crossing as normal gait resumes. This is
     * only a lower bound on bend during a moving pass. It never changes
     * the foot that bears weight, or extends the render interval. */
    public static float passingFloor(float phase, float speed, float separation) {
        float moving = takeover((speed - .08f) * 6);
        float pass = 1 - takeover(Math.abs(separation) * 2.05f);
        // Begin unloading before both the vanilla swing and the foot lift peak.
        float through = takeover(phase - .5f) * (1 - takeover((phase - 2.5f) * (2 / 1.5f)));
        return .52f * moving * pass * through;
    }

    /** Free the foot that is now passing ahead of the hips. The signed
     * separation projected onto actual motion keeps side steps, back steps
     * and turns symmetric. Both feet stay down at rest or on a reversal. */
    public static float freeFoot(float phase, float projected) {
        float loaded = takeover((phase - .75f) * 1.4f) * (1 - takeover(2 * (phase - 3)));
        return Math.copySign(loaded * takeover(3.2f * Math.abs(projected)), projected);
    }

    public static boolean supportsLeft(DodgeAction action) {
        return action.left > 0 || action.left == 0 && action.forward >= 0;
    }

    static int stanceSide(DodgeAction action) {
        return supportsLeft(action) ? 1 : -1;
    }

    /** A sharp cut back or a step toward the planted side loads the
     * opposite leg first. A continuing stride or a forward run can use
     * the usual leading foot. X and Z are in the original facing frame. */
    public static float pivot(DodgeAction action, double x, double z) {
        double speed = Math.hypot(x, z);
        if (speed < 1.0E-6) return 0;
        float side = (float)(x / speed);
        float front = (float)(z / speed);
        float along = (float)((side * action.left + front * action.forward)
                / Math.hypot(action.left, action.forward));
        float loaded = supportsLeft(action) ? side : -side;
        return takeover(2 * Math.max(loaded, -along)) * takeover(2 * (1 - along))
                * takeover(2 * (1 - front)) * takeover((float)speed * 22);
    }

    /** Pick the free knee up into the turn, then release the old anchor
     * as the other foot accepts the load. Signed left/right hip lift. */
    public static float exchange(float phase, boolean supportLeft) {
        float load = takeover(phase * (2 / 1.15f)) * (1 - takeover((phase - 2.95f) * (2 / 1.05f)));
        float pass = 2 * takeover((phase - 1.05f) * (2 / 1.7f)) - 1;
        return (supportLeft ? 1.35f : -1.35f) * pass * load;
    }

    /** Approach the contact on the trailing sole, place the landing foot,
     * then let the unloaded foot pass. These are animation weights only. */
    public record Transfer(float arrive, float trail, float free) {}

    // The revised roll carries more travel into landing. Let the rear sole
    // take weight as the body uncoils, before it can skate toward the front.
    // Keep the old contact and its target together for protocol-16 peers.
    static double trailOffset(DodgeAction action) {
        return action.usesRevisedRoll() ? -.67 : -.535;
    }

    public static Transfer transfer(DodgeAction action, float phase) {
        boolean revised = action.usesRevisedRoll();
        float start = revised ? -12 : -8.25f;
        if (phase <= start || phase >= 0) return null;
        boolean roll = action.forward > 0;
        boolean side = !roll && action.left != 0;
        float contact = roll ? -4.6f : side ? -5.65f : -6.1f;
        float arrive = takeover(phase - contact + 2) * (1 - takeover((phase + 2.6f) * (2 / 1.4f)));
        float weight = roll || side ? takeover((phase - start) * (revised ? .8f : 1)) : 0;
        float trail = weight * (1 - takeover((phase - contact) * (2 / 2.28f)));
        float carry = weight * (1 - takeover((phase - contact + 1.5f) * (2 / 1.5f)));
        float release = takeover((phase - contact + .4f) * (2 / 1.45f))
                * (1 - takeover((phase + 1.2f) * (2 / 1.2f)));
        // Negative lifts the incoming foot. Positive lets the old support pass.
        return new Transfer(arrive, trail, release - carry);
    }

    /** When a corner dips into the floor, resolve the whole contact while
     * the leg is loaded. Preserve the natural rise on the way into a run. */
    public static float support(float weight, float stride, float gap, float phase) {
        float base = Math.max(weight, stride);
        if (gap >= 0) return base;
        // The walk cycle can keep a bent heel below the floor as stride
        // fades. Release support with the leg, not with walking speed.
        float release = phase >= 0 && stride > 0
                ? takeover((FOLLOW_THROUGH - phase) * (2 / .8f)) : 0;
        return Math.max(base, Math.max(release, takeover(10 * stride)));
    }

    /** Pixels below the visual support plane after the authored lift and
     * whole-body placement. Leave room for an ordinary swinging cube
     * (sqrt(12^2 + 2^2) - 12, plus the small vanilla splay). Only unload
     * the excess. A soft onset avoids a kink at the walking envelope. */
    public static float soleRelief(float below) {
        if (!(below > .176f) || !Float.isFinite(below)) return 0;
        float excess = below - .176f;
        if (excess >= .02f) return Math.min(excess, .375f);
        float t = excess / .02f;
        return excess * t * (2 - t);
    }

    public static float stride(DodgeAction action, float age) {
        int end = action.duration;
        int approach = end == 24 ? 8 : 6;
        if (age <= end - approach || age >= end + FOLLOW_THROUGH) return 0;
        // Peak on contact. Keep knee flexion through the next weight transfer
        // even if the incoming vanilla cycle crosses its upright phase there.
        float t = age < end
                ? (age - end + approach) / approach
                : (end + FOLLOW_THROUGH - age) / FOLLOW_THROUGH;
        return t * t * (3 - 2 * t);
    }
}
