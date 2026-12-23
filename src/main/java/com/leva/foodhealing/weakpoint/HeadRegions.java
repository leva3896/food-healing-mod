package com.leva.foodhealing.weakpoint;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/** Server-space approximations in blocks. Local +Z points out of the face. */
public final class HeadRegions {
    public record Box(Vec3 center, Vec3 half, float yaw, float pitch) {
        private Vec3 local(Vec3 point) {
            return point.subtract(center).yRot(yaw).xRot(pitch);
        }
        public Vec3 world(double x, double y, double z) {
            return new Vec3(x, y, z).xRot(-pitch).yRot(-yaw).add(center);
        }
        public Optional<Vec3> entry(Vec3 from, Vec3 to) {
            AABB bounds = new AABB(half.scale(-1), half);
            Vec3 local = local(from);
            if (bounds.contains(local)) return Optional.of(from);
            return bounds.clip(local, local(to)).map(p -> world(p.x, p.y, p.z));
        }
    }
    public record Regions(Box head, Box torso) {}
    private static final Map<ResourceLocation, Function<Mob, Regions>> providers = new ConcurrentHashMap<>();

    /** An integration can replace a built-in estimate or return null for an unsupported pose. */
    public static void register(ResourceLocation type, Function<Mob, Regions> provider) {
        providers.put(type, provider);
    }
    static {
        profile("zombie",     .26,.255,.255,  .00,.025, .22,.68,.13, .78);
        profile("skeleton",   .25,.25,.25,    .00,.02,  .22,.70,.13, .81);
        profile("villager",   .25,.32,.265,   .00,.035, .24,.68,.15, .78);
        profile("creeper",    .25,.25,.25,    .00,.06,  .24,.46,.18, .78);
        profile("enderman",   .25,.27,.25,    .00,.00,  .23,1.13,.13,1.18);
        profile("cow",        .255,.265,.235, .53,.02,  .37,.42,.62, .84);
        profile("pig",        .255,.25,.245,  .49,.01,  .32,.28,.47, .54);
        profile("chicken",    .135,.20,.15,   .20,.00,  .17,.15,.23, .29);
        profile("spider",     .255,.25,.25,   .50,-.02, .31,.24,.41, .39);
        profile("bat",        .095,.10,.10,   .08,.025, .10,.12,.12, .28);
    }
    private static void profile(String name,double hx,double hy,double hz,double ahead,double eyeOffset,
                                double tx,double ty,double tz,double torsoY) {
        register(new ResourceLocation("minecraft", name), mob -> {
            if (mob.getPose()!=Pose.STANDING || mob.isBaby() || mob.isPassenger()
                    || mob instanceof Bat bat && bat.isResting()) return null;
            float yaw = (float)Math.toRadians(mob.getYHeadRot());
            float body = (float)Math.toRadians(mob.yBodyRot);
            float pitch = (float)Math.toRadians(mob.getXRot());
            Vec3 pivot = mob.getEyePosition().add(0,eyeOffset,0)
                    .add(new Vec3(0,0,ahead).yRot(-body));
            return new Regions(new Box(pivot,new Vec3(hx,hy,hz),yaw,pitch),
                    new Box(mob.position().add(0,torsoY,0),new Vec3(tx,ty,tz),body,0));
        });
    }
    public static Regions get(Mob mob) {
        var provider = providers.get(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()));
        return provider == null ? null : provider.apply(mob);
    }
    private HeadRegions() {}
}
