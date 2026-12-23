package com.leva.foodhealing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.UUID;

/** A transaction scope, never a global projectile listener. Nested native shots are excluded. */
public final class CrossbowProjectileProvenance {
    public static final String KEY = "foodhealing:crossbow_projectile";
    private static final String ORIGIN = "prototype_machine_crossbow_full_auto";
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();
    private CrossbowProjectileProvenance() { }

    public static final class Scope implements AutoCloseable {
        private final Frame previous;
        private Scope(Frame frame) { previous = CURRENT.get(); CURRENT.set(frame); }
        @Override public void close() {
            if (previous == null) CURRENT.remove(); else CURRENT.set(previous);
        }
    }
    private static final class Frame {
        final ServerPlayer player;
        final net.minecraft.server.level.ServerLevel level;
        final InteractionHand hand;
        final ItemStack weapon;
        final UUID volley = UUID.randomUUID();
        int nativeDepth;
        Frame(ServerPlayer player, InteractionHand hand, ItemStack weapon) {
            this.player = player; this.level = player.serverLevel(); this.hand = hand; this.weapon = weapon;
        }
    }
    public static Scope open(ServerPlayer player, InteractionHand hand, ItemStack weapon) {
        return new Scope(new Frame(player, hand, weapon));
    }
    public static boolean active() { return CURRENT.get() != null; }
    /** Read-only exact native invocation predicate; never exposes mutable frame state. */
    public static boolean matches(net.minecraft.world.level.Level level, Entity shooter, InteractionHand hand, ItemStack weapon) {
        Frame f = CURRENT.get();
        return f != null && f.nativeDepth == 1 && !level.isClientSide && f.level == level
                && f.player == shooter && shooter.level() == level && f.hand == hand && f.weapon == weapon;
    }
    public static boolean loading(Entity shooter, ItemStack weapon) {
        Frame f = CURRENT.get();
        return f != null && f.nativeDepth == 0 && f.player == shooter && f.weapon == weapon;
    }
    public static void enterNative() { Frame f = CURRENT.get(); if (f != null) f.nativeDepth++; }
    public static void exitNative() { Frame f = CURRENT.get(); if (f != null) f.nativeDepth--; }
    public static boolean supportedAmmo(ItemStack ammo) {
        return !ammo.isEmpty() && (ammo.is(Items.ARROW) || ammo.is(Items.SPECTRAL_ARROW)
                || ammo.is(Items.TIPPED_ARROW) || ammo.is(Items.FIREWORK_ROCKET));
    }
    public static void markNativeSpawn(Entity entity, Entity shooter, InteractionHand hand, ItemStack weapon) {
        Frame f = CURRENT.get();
        if (f == null || f.nativeDepth != 1 || shooter != f.player || hand != f.hand || weapon != f.weapon
                || entity.level() != f.player.level() || !(entity instanceof Projectile p)
                || p.getOwner() != f.player) return;
        boolean arrow = entity.getType() == EntityType.ARROW || entity.getType() == EntityType.SPECTRAL_ARROW;
        if (!arrow && entity.getType() != EntityType.FIREWORK_ROCKET) return;
        CompoundTag marker = new CompoundTag();
        marker.putInt("Version", 1);
        marker.putString("Origin", ORIGIN);
        marker.putUUID("Shooter", f.player.getUUID());
        marker.putUUID("Volley", f.volley);
        marker.putBoolean("CleanupArrow", arrow);
        entity.getPersistentData().put(KEY, marker);
    }
    public static boolean shouldClean(AbstractArrow arrow) {
        if (arrow.level().isClientSide || !arrow.getPersistentData().contains(KEY, Tag.TAG_COMPOUND)) return false;
        CompoundTag marker = arrow.getPersistentData().getCompound(KEY);
        return (arrow.getType() == EntityType.ARROW || arrow.getType() == EntityType.SPECTRAL_ARROW)
                && ((marker.contains("Version", Tag.TAG_INT) && marker.getInt("Version") == 1 && ORIGIN.equals(marker.getString("Origin")))
                    || CrossbowProjectileSpeed.enhanced(arrow) || CrossbowInfinity.valid(arrow) || CrossbowIFrames.valid(arrow) || CrossbowPower.valid(arrow) || CrossbowProjectileImmunity.valid(arrow))
                && marker.hasUUID("Shooter") && marker.hasUUID("Volley")
                && marker.contains("CleanupArrow", Tag.TAG_BYTE) && marker.getByte("CleanupArrow") == 1;
    }
}
