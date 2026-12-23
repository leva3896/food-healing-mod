package com.leva.foodhealing.compat;

import io.github.kosianodangoo.trialmonolith.common.helper.EntityHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;

/** Native manager boundaries only; independent of combat frames and saved durability. */
public final class InvaderChunkLifecycle {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();
    private InvaderChunkLifecycle() { }

    private static boolean server(Entity target) {
        return !target.level().isClientSide() && target.getServer() != null && target.getServer().isSameThread();
    }

    /** Delegate the original manager setRemoved invocation, with exception-safe authority. */
    public static void unload(EntityAccess access, Entity.RemovalReason reason, Runnable original) {
        boundary(access, reason == Entity.RemovalReason.UNLOADED_TO_CHUNK, false, original);
    }

    /** Tracking ends before storeChunkSections; this scope grants no removal permission. */
    public static void trackingEnd(EntityAccess access, Runnable original) {
        boundary(access, false, true, original);
    }

    private static void boundary(EntityAccess access, boolean detach, boolean tracking, Runnable original) {
        if (!(access instanceof Entity target) || !server(target) || !InvaderBreakRealmAdapter.exact(target)) {
            original.run();
            return;
        }
        Frame previous = CURRENT.get();
        CURRENT.set(new Frame(target, detach, tracking, previous));
        try { original.run(); }
        finally { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); }
    }

    public static boolean permitsDetach(Entity target, Entity.RemovalReason reason) {
        Frame frame = CURRENT.get();
        return frame != null && frame.target == target && frame.detach
                && reason == Entity.RemovalReason.UNLOADED_TO_CHUNK && server(target);
    }

    public static boolean permitsTrackingEnd(Entity target) {
        Frame frame = CURRENT.get();
        return frame != null && frame.target == target && frame.tracking && server(target);
    }

    /** Called only from Trial's two reason-bearing guards, never its shared predicate. */
    public static boolean cannotBeRemoved(Entity target, Entity.RemovalReason reason) {
        return !permitsDetach(target, reason) && EntityHelper.cannotBeRemoved(target);
    }

    public static int depth() {
        int depth = 0;
        for (Frame frame = CURRENT.get(); frame != null; frame = frame.previous) depth++;
        return depth;
    }

    private record Frame(Entity target, boolean detach, boolean tracking, Frame previous) { }
}
