package com.leva.foodhealing.compat.turrets;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
/** Implemented only on the exact optional TurretEntity; no optional types leak into core. */
public interface TurretAccess {
    UUID foodhealing$owner();
    boolean foodhealing$sentry();
    boolean foodhealing$finiteMagazine();
    ItemStack foodhealing$gun();
}
