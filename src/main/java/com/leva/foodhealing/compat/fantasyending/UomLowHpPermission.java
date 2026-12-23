package com.leva.foodhealing.compat.fantasyending;

/** One native setter within one initially-low-HP logical hit. Never stores entity state. */
final class UomLowHpPermission {
    private final UomBridgeState.Health start;
    private final UomBridgeAccess.Transition transition;
    private boolean prepared, timeStopRequired, timeStopEntered, timeStopReturned, written;
    private float expected;

    private UomLowHpPermission(UomBridgeState.Health h,UomBridgeAccess.Transition t){start=h;transition=t;}
    static UomLowHpPermission create(UomBridgeState.Health h,UomBridgeAccess.Transition t) {
        return validHealth(h) && !h.safe() && (double)h.raw() <= (double)h.capUpperBound()+2
                && t!=null && t.goal()!=null && t.opponent()!=null && t.attackTime()<=480
                ? new UomLowHpPermission(h,t):null;
    }
    private static boolean validHealth(UomBridgeState.Health h) {
        return Float.isFinite(h.raw()) && h.raw()>0 && Float.isFinite(h.maximum()) && h.maximum()>0
                && h.raw()<=h.maximum() && Float.isFinite(h.capUpperBound()) && h.capUpperBound()>0
                && Float.isFinite(h.absorption()) && h.absorption()>=0 && h.nativeHealthPositive() && !h.finalSkill();
    }
    private static boolean same(float a,float b){return Float.floatToIntBits(a)==Float.floatToIntBits(b);}
    boolean valid(UomBridgeState.Health h,UomBridgeAccess.Transition t) {
        return !written && validHealth(h) && same(start.raw(),h.raw()) && same(start.maximum(),h.maximum())
                && same(start.capUpperBound(),h.capUpperBound()) && t!=null
                && t.goal()==transition.goal() && t.opponent()==transition.opponent()
                && t.attackTime()==(timeStopReturned?480:transition.attackTime());
    }
    float prepare(float requested,float limit,float accepted) {
        if(prepared || !Float.isFinite(requested) || requested>start.raw() || !Float.isFinite(limit)
                || limit<=0 || limit>start.capUpperBound() || !Float.isFinite(accepted) || accepted<=0) abort();
        float damage=Math.min(limit,accepted), result=start.raw()-damage;
        if(!Float.isFinite(result) || result>start.raw()) abort();
        prepared=true;
        timeStopRequired=result<=2 && transition.attackTime()<200;
        expected=timeStopRequired?2:result; // prediction only; native code performs the write
        return damage;
    }
    void beforeTimeStop() {
        if(!prepared || !timeStopRequired || timeStopEntered || written) abort();
        timeStopEntered=true;
    }
    void afterTimeStop() {
        if(!timeStopEntered || timeStopReturned || written) abort();
        timeStopReturned=true;
    }
    void checkWrite(Object value) {
        if(!prepared || written || timeStopRequired!=timeStopReturned
                || !(value instanceof Float f) || !same(f,expected)) abort();
        written=true;
    }
    void abort(){throw new UomBridgeState.LowHpAbort(timeStopEntered);}
}
