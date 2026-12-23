package com.leva.foodhealing;

/** Transient launch/load authority, not a new saved field or a client-synchronized value. */
public interface CrossbowPowerSnapshot {
    int foodhealing$capturedPower();
    int foodhealing$effectivePower();
    void foodhealing$capturePower(int stored, int effective);
}
