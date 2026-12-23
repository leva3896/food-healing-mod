package com.leva.foodhealing.combat;

import com.leva.foodhealing.Supremacy;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/** A few projectiles discard the thrower on the way to hurt(). Preserve the
 * native source and expose ownership only to the matching damage event. */
public final class ProjectileAttribution {
    private ProjectileAttribution() {}
    private record Impact(Entity target, DamageSource source, Player player) {}
    private static final ThreadLocal<Impact> CURRENT = new ThreadLocal<>();

    public static boolean hurt(Projectile projectile, Entity target, DamageSource source, float damage) {
        if (source.getEntity() != null || !(projectile.getOwner() instanceof Player player)
                || target.level().isClientSide()) return target.hurt(source,damage);
        var previous = CURRENT.get();
        CURRENT.set(new Impact(target,source,player));
        try {
            return target.hurt(source,damage);
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    public static boolean empowered(Entity victim, DamageSource source) {
        var cause = source.getEntity();
        if (cause != null && !(cause instanceof Projectile)) return false;
        if (source.getDirectEntity() instanceof Projectile shot && (cause == null || cause == shot))
            return victim != shot.getOwner() && Supremacy.active(shot.getOwner());
        if (!"twilightforest.moonworm".equals(source.getMsgId()) && !"outOfWorld".equals(source.getMsgId())) return false;
        var impact = CURRENT.get();
        return impact != null && victim == impact.target && victim != impact.player && source == impact.source && Supremacy.active(impact.player);
    }
}
