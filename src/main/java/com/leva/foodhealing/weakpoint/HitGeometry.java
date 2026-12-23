package com.leva.foodhealing.weakpoint;

import java.util.Optional;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static com.leva.foodhealing.weakpoint.WeakpointHit.*;

public final class HitGeometry {
    static Mob target(Entity entity) {
        return entity instanceof Mob mob ? mob : entity instanceof EnderDragonPart p ? p.parentMob : null;
    }
    static WeakpointHit unknown(Entity target, DamageSource src, Route route, String why) {
        return new WeakpointHit(src.getEntity(),src.getDirectEntity(),target(target),route,Part.UNKNOWN,null,null,why);
    }
    public static WeakpointHit trace(Entity entity, DamageSource src, Route route, Vec3 from, Vec3 end) {
        Mob mob = target(entity);
        var body = entity.getBoundingBox();
        Optional<Vec3> contact = body.contains(from) ? Optional.of(from) : body.clip(from,end);
        if (contact.isEmpty() || !Double.isFinite(from.distanceToSqr(end)))
            return unknown(entity,src,route,"no-target-intersection");
        Vec3 point = contact.get();
        var regions = HeadRegions.get(mob);
        var head = regions == null ? null : regions.head();
        Part part = Part.UNKNOWN;
        String reason = "unregistered-or-unsupported-pose";
        if (entity instanceof EnderDragonPart dragonPart) {
            part = dragonPart == dragonPart.parentMob.head ? Part.HEAD : Part.BODY;
            reason = "native-dragon-part";
        } else if (regions != null) {
            var face = head.entry(from,end);
            var trunk = regions.torso().entry(from,end);
            boolean headFirst = face.isPresent() && (trunk.isEmpty()
                    || from.distanceToSqr(face.get()) < from.distanceToSqr(trunk.get()));
            part = headFirst ? Part.HEAD : Part.BODY;
            if (headFirst) point = face.get();
            reason = "profile-segment";
        }
        Vec3 furthest = from.distanceToSqr(contact.get()) > from.distanceToSqr(point) ? contact.get() : point;
        var obstacle = mob.level().clip(new ClipContext(from,furthest,ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,src.getDirectEntity()));
        if (obstacle.getType()!=HitResult.Type.MISS) return unknown(entity,src,route,"block-occlusion");
        if (route == Route.MELEE && src.getEntity() instanceof Player player) {
            for (Entity other : mob.level().getEntities(player,new AABB(from,furthest).inflate(.5),
                    e -> e != entity && e != mob && e.isPickable() && !e.isSpectator()
                            && !(e instanceof EnderDragonPart p && p.parentMob == mob))) {
                var box = other.getBoundingBox().inflate(other.getPickRadius());
                if (box.contains(from) || box.clip(from,furthest).isPresent())
                    return unknown(entity,src,route,"entity-occlusion");
            }
        }
        return new WeakpointHit(src.getEntity(),src.getDirectEntity(),mob,route,part,point,head,reason);
    }
    private HitGeometry() {}
}
