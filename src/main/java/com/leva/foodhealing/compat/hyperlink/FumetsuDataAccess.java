package com.leva.foodhealing.compat.hyperlink;

/** Read-only native DataItem access, avoiding protected/cached Health getters. */
public interface FumetsuDataAccess {
    Object foodhealing$fumetsuRawValue(Object key);
}
