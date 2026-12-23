package com.leva.foodhealing.weakpoint;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Event;

/** One server attack contact. Coordinates can be absent when the native attack supplies none. */
public record WeakpointHit(Entity attacker, Entity direct, Mob target, Route route, Part part,
                           Vec3 point, HeadRegions.Box head, String evidence) {
    public enum Part { HEAD, BODY, UNKNOWN }
    public enum Route { MELEE, SECONDARY_MELEE, PROJECTILE, TACZ, OTHER }
    public boolean weak() { return part == Part.HEAD; }

    public static final class Resolved extends Event {
        public final WeakpointHit hit;
        public final boolean landed;
        public boolean weakpointLanded() { return landed && hit.weak(); }
        Resolved(WeakpointHit hit, boolean landed) { this.hit = hit; this.landed = landed; }
    }
}
