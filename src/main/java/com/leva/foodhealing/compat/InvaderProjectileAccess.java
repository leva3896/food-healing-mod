package com.leva.foodhealing.compat;

import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.capability.ShokugiProvider;
import io.github.kosianodangoo.trialmonolith.common.entity.AbstractDelayedTraceableEntity;
import io.github.kosianodangoo.trialmonolith.common.entity.DamageCubeEntity;
import io.github.kosianodangoo.trialmonolith.common.entity.SmallBeamEntity;
import io.github.kosianodangoo.trialmonolith.common.entity.invadermonolith.InvaderMonolithEntity;
import io.github.kosianodangoo.trialmonolith.common.helper.EntityHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SpectralArrow;

/** Live, stateless pre-contact permissions. Loaded only by the exact optional Trial hooks. */
public final class InvaderProjectileAccess {
    private InvaderProjectileAccess() { }

    /** The original external setter runs once unless this exact zero write is permitted to pass. */
    public static void dispatch(Entity recipient, double x, double y, double z, Entity source) {
        if (!skipZero(recipient, x, y, z, source)) recipient.setDeltaMovement(x, y, z);
    }

    public static boolean skipZero(Entity recipient, double x, double y, double z, Entity source) {
        if (x != 0.0 || y != 0.0 || z != 0.0 || !InvaderArtifactGate.trial()
                || source == null || recipient == null
                || !(source.level() instanceof ServerLevel level) || !level.getServer().isSameThread()
                || source.isRemoved() || recipient.isRemoved() || recipient.level() != level
                || (source.getClass() != SmallBeamEntity.class && source.getClass() != DamageCubeEntity.class)) return false;
        var owner = ((AbstractDelayedTraceableEntity) source).getOwner();
        if (!currentInvader(owner, level)) return false;
        if (recipient.getClass() != Arrow.class && recipient.getClass() != SpectralArrow.class
                && !exactBullet(recipient)) return false;
        return liveOwner((Projectile) recipient, level);
    }

    /** Only the copied predicate's native pickability operand is extended. */
    public static boolean pickable(boolean nativeValue, Projectile bullet, Entity target) {
        if (nativeValue) return true;
        if (!InvaderArtifactGate.trial() || !exactBullet(bullet)
                || !(bullet.level() instanceof ServerLevel level) || !level.getServer().isSameThread()
                || bullet.isRemoved() || level.getEntity(bullet.getUUID()) != bullet
                || !currentInvader(target, level) || target.isSpectator()
                || !EntityHelper.hasHighDimensionalBarrier(target)) return false;
        return liveOwner(bullet, level);
    }

    private static boolean currentInvader(Entity target, ServerLevel level) {
        return target != null && target.getClass() == InvaderMonolithEntity.class
                && InvaderBreakRealmAdapter.exact(target) && target.level() == level
                && !target.isRemoved() && target.isAlive() && level.getEntity(target.getUUID()) == target;
    }

    private static boolean liveOwner(Projectile projectile, ServerLevel level) {
        if (!(projectile.getOwner() instanceof ServerPlayer) && exactBullet(projectile))
            return com.leva.foodhealing.compat.turrets.TurretAuthority.projectileOwner(projectile)!=null;
        if (!(projectile.getOwner() instanceof ServerPlayer player) || player.level() != level
                || player.isRemoved() || !player.isAlive()
                || level.getServer().getPlayerList().getPlayer(player.getUUID()) != player
                || level.getEntity(player.getUUID()) != player) return false;
        return player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> FoodHealingSkills.isCanonicalSkillEnabled(data, FoodHealingSkillIds.BREAK_REALM_MASTERY))
                .orElse(false);
    }

    private static boolean exactBullet(Entity projectile) {
        return projectile != null && InvaderArtifactGate.tacz() && TaczClass.exact(projectile);
    }

    /** Resolve the optional class only after its loader artifact gate succeeds. */
    private static final class TaczClass {
        private static boolean exact(Entity projectile) {
            return projectile.getClass() == com.tacz.guns.entity.EntityKineticBullet.class;
        }
    }
}
