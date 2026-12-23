package com.leva.foodhealing;

/** Cosmetic native entity metadata, never an authority for damage or other gameplay. */
public interface CrossbowArrowVisual {
    String SAVE_KEY = "foodhealing:crossbow_quiet_trail";
    boolean foodhealing$quietTrail();
    void foodhealing$quietTrail(boolean quiet);
}
