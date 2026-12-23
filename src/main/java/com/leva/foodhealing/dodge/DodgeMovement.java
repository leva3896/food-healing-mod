package com.leva.foodhealing.dodge;

import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Apply the same collision-limited horizontal step on the owner and server. */
public final class DodgeMovement {
    private DodgeMovement() {}

    public static Vec3 heading(DodgeAction action, float yaw) {
        // Preserve Minecraft's yaw convention, then normalize. The two
        // trigonometric table reads do not always give a unit vector (e.g. 37°).
        return new Vec3(action.left, 0, action.forward).yRot((float)Math.toRadians(-yaw)).normalize();
    }

    public static void move(Player player, Vec3 step) {
        move(player, step, null);
    }

    public static void move(Player player, Vec3 step, DodgeAction action) {
        double startY = player.getY();
        // A successful step can leave zero vertical velocity. On the very
        // next tick vanilla then has no downward collision to establish support.
        if (action != null && startY == action.raisedFloor)
            recheckSupport(player, Vec3.ZERO);
        boolean supported = player.onGround() && player.getDeltaMovement().y <= 0;
        float base = player.maxUpStep();
        float height = supported && action != null && player.getControllingPassenger() == null
                ? action.collisionStep(!player.level().isClientSide, base) : base;
        // Scope the vanilla base to this single collision query/move.
        // Normal movement and the packet validator retain their limits.
        boolean adjust = Float.compare(height, base) != 0;
        if (adjust) player.setMaxUpStep(height);
        try {
            player.move(MoverType.SELF, step);
        } finally {
            if (adjust && player.maxUpStep() == height) player.setMaxUpStep(base);
        }
        if (supported) recheckSupport(player, step);
        if (action != null)
            action.raisedFloor = supported && player.onGround() && player.getY() > startY
                    ? player.getY() : Double.NaN;
    }

    static void recheckSupport(Player player, Vec3 step) {
        // Entity.move normally infers ground contact from a downward collision.
        // This additional move has no vertical component. Recheck the *new* sole
        // against the actual block shapes, using vanilla's supporting-block depth.
        if (!player.onGround() && player.getDeltaMovement().y <= 0) {
            AABB box = player.getBoundingBox();
            AABB sole = new AABB(box.minX, box.minY - 1.0E-6, box.minZ, box.maxX, box.minY, box.maxZ);
            if (player.level().findSupportingBlock(player, sole).isPresent()) {
                player.setOnGroundWithKnownMovement(true, step);
            }
        }
    }
}
