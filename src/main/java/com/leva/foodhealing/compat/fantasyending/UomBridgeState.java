package com.leva.foodhealing.compat.fantasyending;

import java.util.ArrayDeque;

/** Ephemeral same-thread native-call ownership. No HP/event/state mutation API. */
public final class UomBridgeState {
    private static final ThreadLocal<ArrayDeque<Frame>> CURRENT = new ThreadLocal<>();
    private UomBridgeState() { }

    public record Health(float raw, float maximum, float capUpperBound, float absorption,
                         boolean nativeHealthPositive, boolean finalSkill) {
        public boolean safe() {
            // For 0 < raw <= max, FE's native cap cannot exceed capUpperBound.
            // Double addition avoids a float-rounded-away boundary at large HP.
            return Float.isFinite(raw) && Float.isFinite(maximum) && maximum > 0
                    && raw <= maximum && Float.isFinite(capUpperBound) && capUpperBound > 0
                    && (double)raw - (double)capUpperBound > 2.0
                    && Float.isFinite(absorption) && absorption >= 0
                    && nativeHealthPositive && !finalSkill;
        }
    }
    private static final class Budget {
        int nativeEntries;
        boolean nativeActive;
        boolean added;
    }
    public static final class Frame implements AutoCloseable {
        final Object target, source;
        final boolean eligible, nestedSame, followup;
        final Budget budget;
        final Thread thread = Thread.currentThread();
        boolean addedActive, rejected, closed;
        NativeWrite write;
        UomLowHpPermission lowHp;
        Frame(Object target, Object source, boolean eligible, boolean nestedSame, boolean followup, Budget budget) {
            this.target=target; this.source=source; this.eligible=eligible;
            this.nestedSame=nestedSame; this.followup=followup; this.budget=budget;
        }
        @Override public void close() {
            if (closed) throw new IllegalStateException("UOM scope already closed");
            ArrayDeque<Frame> stack=CURRENT.get();
            if (thread != Thread.currentThread() || stack == null || stack.peek() != this)
                throw new IllegalStateException("UOM scope order mismatch");
            stack.pop(); closed=true;
            if (stack.isEmpty()) CURRENT.remove();
        }
    }
    public static Frame open(Object target, Object source) {
        boolean eligible=target instanceof UomBridgeAccess a && a.foodhealing$bridgeEligible(source);
        ArrayDeque<Frame> stack=CURRENT.get();
        if (stack==null) { stack=new ArrayDeque<>(); CURRENT.set(stack); }
        Frame same=null;
        for (Frame ancestor:stack) if (ancestor.target==target && ancestor.source==source) { same=ancestor;break; }
        // Open always masks an ancestor, including unsupported / unrelated nested hits.
        boolean followup=same!=null && !same.followup && same.addedActive && same.budget.nativeActive
                && eligible && ((UomBridgeAccess)target).foodhealing$bridgeFollowup();
        Frame frame=new Frame(target,source,eligible,same!=null && !followup,followup,
                same==null || followup ? new Budget():same.budget);
        // Select once before callbacks; no high-to-low escalation and no nested transition.
        if(eligible && stack.isEmpty()) {
            UomBridgeAccess access=(UomBridgeAccess)target;
            Health health=access.foodhealing$bridgeHealth();
            if(!health.safe()) frame.lowHp=UomLowHpPermission.create(health,access.foodhealing$bridgeTransition(source));
        }
        stack.push(frame); return frame;
    }
    private static Frame matching(Object target,Object source) {
        ArrayDeque<Frame> stack=CURRENT.get(); Frame f=stack==null?null:stack.peek();
        return f!=null && f.thread==Thread.currentThread() && f.target==target && f.source==source ? f:null;
    }
    private static Frame guarded(Object target) {
        ArrayDeque<Frame> stack=CURRENT.get();Frame f=stack==null?null:stack.peek();
        return f!=null && f.target==target && f.addedActive && f.budget.nativeActive ? f:null;
    }
    private static boolean qualified(Frame f) {
        return f!=null && f.eligible && ((UomBridgeAccess)f.target).foodhealing$bridgeEligible(f.source);
    }
    private static boolean safe(Frame f) {
        if(!qualified(f))return false;
        UomBridgeAccess access=(UomBridgeAccess)f.target;
        Health h=access.foodhealing$bridgeHealth();
        return f.lowHp==null?h.safe():f.lowHp.valid(h,access.foodhealing$bridgeTransition(f.source));
    }
    /** A pre-side-effect refusal may cancel; a later invariant violation must propagate. */
    public static final class LowHpAbort extends IllegalStateException {
        private final boolean sideEffectsStarted;
        LowHpAbort(boolean sideEffectsStarted){super("UOM low-HP native permission invalidated; TimeStop entered="+sideEffectsStarted);this.sideEffectsStarted=sideEffectsStarted;}
        public boolean sideEffectsStarted(){return sideEffectsStarted;}
    }
    public static boolean bypassTimer(Object target,Object source) {
        Frame f=matching(target,source);
        return f!=null && !f.nestedSame && !f.rejected && f.budget.nativeEntries==0 && safe(f);
    }
    public static boolean beginAdded(Object target,Object source,float amount) {
        Frame f=matching(target,source);
        if (f==null || f.nestedSame || f.rejected || f.budget.added || f.budget.nativeEntries!=0
                || !Float.isFinite(amount) || amount<=0 || !safe(f)) return false;
        f.budget.added=true; f.addedActive=true; return true;
    }
    public static void endAdded(Object target,Object source) {
        Frame f=matching(target,source);
        if (f==null || !f.addedActive) throw new IllegalStateException("UOM added scope mismatch");
        f.addedActive=false;
    }
    public static boolean enterNative(Object target,Object source) {
        Frame f=matching(target,source);
        // Unqualified/off-path native calls retain their original behavior.
        if (f==null || (!f.eligible && !f.budget.added)) return true;
        if (f.budget.nativeEntries!=0 || f.budget.nativeActive) return false;
        f.budget.nativeEntries++; f.budget.nativeActive=true; return true;
    }
    public static void leaveNative(Object target,Object source) {
        Frame f=matching(target,source);
        if (f!=null && f.eligible) f.budget.nativeActive=false;
    }
    public static float filter(Object target,Object source,float result) {
        Frame f=guarded(target);
        if (f==null || f.source!=source) return result;
        if (f.rejected || !Float.isFinite(result) || result<0 || !safe(f)) {
            f.rejected=true; return 0;
        }
        return result; // native zero/cancel and every valid amount remain unchanged
    }
    public static boolean abort(Object target) {
        Frame f=guarded(target);
        if (f==null) return false;
        if (f.rejected || !safe(f)) { f.rejected=true; return true; }
        return false;
    }
    /** Lease only the setter invoked by this added native damage call, never event callbacks. */
    public static final class NativeWrite implements AutoCloseable {
        private final Frame frame;
        private final NativeWrite previous;
        private final float requested;
        private final boolean sourceMatches;
        private boolean consumed, closed;
        private NativeWrite(Frame frame, float requested, boolean sourceMatches) {
            this.frame=frame; this.requested=requested;
            this.sourceMatches=sourceMatches;
            previous=frame==null?null:frame.write;
            if(frame!=null)frame.write=this;
        }
        @Override public void close() {
            if(closed || (frame!=null && (frame.thread!=Thread.currentThread() || frame.write!=this)))
                throw new IllegalStateException("UOM native write scope mismatch");
            if(frame!=null)frame.write=previous;
            closed=true;
        }
    }
    public static NativeWrite nativeWrite(Object target,Object source,float requested) {
        Frame f=guarded(target);
        // Even an unrelated nested source must mask, not inherit, the active writer lease.
        return new NativeWrite(f,requested,f!=null && f.source==source);
    }
    /** Replace only FE's unique min(cap, acceptDamage(delta)); keep acceptDamage and its order. */
    public static float cap(Object target,boolean healthKey,Object requested,float limit,float accepted) {
        float nativeResult=Math.min(limit,accepted);
        Frame f=guarded(target);
        NativeWrite w=f==null?null:f.write;
        if(f!=null && f.lowHp!=null) {
            if(f.rejected || !safe(f) || w==null || !w.sourceMatches || w.previous!=null || w.consumed
                    || !healthKey || !(requested instanceof Float v) || !Float.isFinite(v)
                    || Float.floatToIntBits(v)!=Float.floatToIntBits(w.requested)) f.lowHp.abort();
            w.consumed=true;
            return f.lowHp.prepare((Float)requested,limit,accepted);
        }
        if(w==null || !w.sourceMatches || w.previous!=null || w.consumed || !healthKey
                || !(requested instanceof Float v) || !Float.isFinite(v)
                || Float.floatToIntBits(v)!=Float.floatToIntBits(w.requested)) return nativeResult;
        w.consumed=true;
        if(f.rejected || !safe(f) || !Float.isFinite(limit) || limit<=0
                || !Float.isFinite(accepted) || accepted<=0) return nativeResult;
        Health h=((UomBridgeAccess)target).foodhealing$bridgeHealth();
        // Retain the original cap safety envelope AND validate the uncapped writer operand.
        // Both double and actual float subtraction must stay strictly above HP2.
        if(!h.safe() || v>h.raw() || (double)h.raw()-(double)accepted<=2.0
                || h.raw()-accepted<=2.0f) return nativeResult;
        return accepted;
    }
    public static void checkWrite(Object target,boolean healthKey,Object requested) {
        Frame f=guarded(target);
        if (f==null || !healthKey) return;
        if(f.lowHp!=null) {
            if(f.rejected || !safe(f) || f.write==null || !f.write.sourceMatches
                    || !f.write.consumed || f.write.previous!=null) f.lowHp.abort();
            f.lowHp.checkWrite(requested);
            return;
        }
        Health h=((UomBridgeAccess)target).foodhealing$bridgeHealth();
        if (f.rejected || !qualified(f) || !h.safe() || !(requested instanceof Float v)
                || !Float.isFinite(v) || v<=2 || v>h.raw())
            throw new IllegalStateException("UOM native HP boundary changed after validation");
    }
    public static void beforeTimeStop(Object target) {
        Frame f=guarded(target);
        if(f!=null && f.lowHp!=null) {
            if(f.rejected || !safe(f) || f.write==null || !f.write.sourceMatches
                    || !f.write.consumed || f.write.previous!=null) f.lowHp.abort();
            f.lowHp.beforeTimeStop();
        }
    }
    public static void afterTimeStop(Object target) {
        Frame f=guarded(target);
        if(f!=null && f.lowHp!=null)f.lowHp.afterTimeStop();
    }
    public static int depth() { ArrayDeque<Frame> s=CURRENT.get();return s==null?0:s.size(); }
}
