package com.leva.foodhealing.compat.l2hostility;

import com.leva.foodhealing.compat.InvaderArtifactGate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import java.util.UUID;

/** Reads only the already-applied level modifier. No optional classes, capability or formula calls. */
public final class InvaderL2Scale {
    public static final UUID HEALTH_ID = UUID.fromString("6fdc2572-9466-eea7-2db8-12770387f3d5");
    private InvaderL2Scale() { }
    public record Snapshot(String identity, double scale) { }
    public static Snapshot read(LivingEntity target) {
        String identity = InvaderArtifactGate.l2Identity();
        if (!InvaderArtifactGate.L2_EXACT.equals(identity)) return new Snapshot(identity, 1);
        var health = target.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return null;
        AttributeModifier found = null;
        for (AttributeModifier modifier : health.getModifiers()) {
            boolean id = HEALTH_ID.equals(modifier.getId());
            boolean name = "hostility_health".equals(modifier.getName());
            if (id || name) {
                if (!id || !name || found != null || modifier.getOperation() != AttributeModifier.Operation.MULTIPLY_TOTAL) return null;
                found = modifier;
            }
        }
        if (found == null) return new Snapshot(identity, 1);
        double scale = 1 + found.getAmount();
        return Double.isFinite(found.getAmount()) && Double.isFinite(scale) && scale > 0 ? new Snapshot(identity, scale) : null;
    }
}
