package com.leva.foodhealing.compat.fantasyending;

/** Implemented only by the exact optional UOM mixin; reads never call getHealth. */
public interface UomBridgeAccess {
    boolean foodhealing$bridgeEligible(Object source);
    UomBridgeState.Health foodhealing$bridgeHealth();
    default boolean foodhealing$bridgeFollowup() { return false; }
    /** Optional, read-only low-HP contract. Old/unknown bindings remain denied. */
    record Transition(Object goal, Object opponent, int attackTime) { }
    default Transition foodhealing$bridgeTransition(Object source) { return null; }
}
