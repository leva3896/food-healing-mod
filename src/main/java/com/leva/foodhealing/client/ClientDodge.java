package com.leva.foodhealing.client;

import com.leva.foodhealing.FoodHealingMod;
import com.leva.foodhealing.dodge.DodgeAction;
import com.leva.foodhealing.network.*;
import com.leva.foodhealing.dodge.DodgeMovement;
import net.minecraft.world.phys.Vec3;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID, value = Dist.CLIENT)
public final class ClientDodge {
    private static final class Motion {
        final DodgeAction action;
        final DodgeAnimationRegistry.Sampler sampler;
        final float headingYaw;
        final int origin, delayed;
        final float entryLead;
        Vec3 plant, nextFoot, walkDirection;
        int walkEnded = DodgeRecovery.FOLLOW_THROUGH;
        float pivot, turn, supportShare;

        Motion(AbstractClientPlayer player, DodgeAction action, float yaw, int elapsed, Motion previous) {
            this.action = action;
            sampler = DodgeAnimationRegistry.forItem(player.getMainHandItem());
            headingYaw = yaw;
            turn = DodgeRecovery.nearYaw(0, player.yBodyRot - facing());
            origin = player.tickCount - elapsed;
            delayed = player == actor ? elapsed : 0;
            // Select an entrance once. Expiring the preceding foot contact
            // must never switch clips part way through a new take-off.
            entryLead = previous == null ? 0
                    : DodgeRecovery.entryLead(previous.age(player, 1) - previous.action.duration);
        }

        // Render the same interval Entity.getPosition interpolates, not the next
        // game-time boundary. The final stride has no authority over movement.
        float age(AbstractClientPlayer p, float partial) {
            float time = Math.max(0, p.tickCount - origin - 1 + partial);
            return DodgeRecovery.confirmedAge(time, delayed);
        }

        float facing() {
            return action.forward > 0
                    ? headingYaw - (float)Math.toDegrees(Math.atan2(action.left, action.forward)) : headingYaw;
        }

        // Keep the angular branch on the player clock. Rebase only inside
        // the stock clip's fully weighted interval, where a complete turn
        // is invisible. Multiple renders of the same update are read-only.
        void trackTurn(AbstractClientPlayer player) {
            float t = age(player, 1);
            if (t > action.duration) return;
            float prior = sampler == DodgeAnimationRegistry.DEFAULT && DodgeRecovery.fullTurn(action, t) ? 0 : turn;
            turn = DodgeRecovery.nearYaw(prior, player.yBodyRot - facing());
        }

        // The first measured walking delta chooses the step. Do not hold
        // the ankle against a later change of direction or a full stop.
        void trackWalk(AbstractClientPlayer p) {
            int t = p.tickCount - origin - action.duration;
            if (t < 1 || t > walkEnded) return;
            if (!clearWalk(p)) {
                walkEnded = t - 1;
                return;
            }
            Vec3 delta = new Vec3(p.getX() - p.xo, 0, p.getZ() - p.zo);
            if (t > 1) {
                if (walkDirection != null) {
                    double along = delta.dot(walkDirection);
                    double cross = delta.x * walkDirection.z - delta.z * walkDirection.x;
                    if (DodgeRecovery.leavesStep(along, cross)) {
                        double x = nextFoot.x - p.getX();
                        double z = nextFoot.z - p.getZ();
                        if (!DodgeRecovery.pivotInReach(along, cross, x, z, x * delta.x + z * delta.z))
                            walkEnded = t - 1;
                    }
                }
                return;
            }
            Vec3 step = delta.yRot((float)Math.toRadians(headingYaw));
            pivot = DodgeRecovery.pivot(action, step.x, step.z);
            if (sampler != DodgeAnimationRegistry.DEFAULT) return;
            Vec3 dir = direction();
            double forward = delta.dot(dir);
            // A step into a forward run keeps its landing leg and brings
            // the other foot onto the new line of travel.
            boolean toRun = DodgeRecovery.runOut(action, step.x, step.z);
            if (toRun) {
                dir = delta.normalize();
                forward = delta.length();
            } else if (!DodgeRecovery.continues(forward, dir.z * delta.x - dir.x * delta.z)) return;
            supportShare = DodgeRecovery.secondSupport(action, toRun, p.walkAnimation.position(), forward);
            if (supportShare <= 0) return;
            boolean roll = action.forward > 0 || toRun;
            boolean side = !roll && action.left != 0;
            double across = DodgeRecovery.stanceSide(action) * (roll ? -.15 : side ? -.205 : .14);
            double reach = Math.min(.42, forward * (roll ? 2.85 : side ? 3.05 : 1.45));
            walkDirection = dir;
            nextFoot = new Vec3(p.xo, 0, p.zo).add(dir.scale(reach)).add(dir.z * across, 0, -dir.x * across);
        }

        Vec3 direction() {
            return DodgeMovement.heading(action, headingYaw);
        }
    }
    private static final WeakHashMap<Entity, Motion> motions = new WeakHashMap<>();
    // During a chain this is the foot that just landed, independent of the new direction.
    private static final WeakHashMap<Entity, Motion> landed = new WeakHashMap<>();
    private static Vec3 localHeading = Vec3.ZERO;
    private static DodgePlayback playback;
    private static DodgeMotion pending;
    private static LocalPlayer actor;
    private static boolean physicalDown, autoSprint;
    private static DodgeInput last;

    private static boolean playing(Minecraft mc) {
        return mc.player != null && mc.player.isAlive() && mc.screen == null && mc.isWindowActive()
                && mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }
    private static void update(int action) {
        update(action, false);
    }
    private static void update(int action, boolean directionEdge) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != actor) {
            if (actor != null) { motions.remove(actor); landed.remove(actor); }
            playback = null; pending = null;
            actor = mc.player; physicalDown = false; autoSprint = false; last = null;
        }
        if (actor == null || mc.getConnection() == null) return;
        if (!actor.getCapability(com.leva.foodhealing.capability.ShokugiProvider.SHOKUGI_CAPA)
                .map(com.leva.foodhealing.capability.IShokugiData::isDodgeEnabled).orElse(false)) {
            resetInput();
            return;
        }
        boolean active = playing(mc);
        if (!active || action == GLFW.GLFW_RELEASE) physicalDown = false;
        else if (action == GLFW.GLFW_PRESS) physicalDown = true;
        var o = mc.options;
        int f = active ? Boolean.compare(o.keyUp.isDown(), o.keyDown.isDown()) : 0;
        int l = active ? Boolean.compare(o.keyLeft.isDown(), o.keyRight.isDown()) : 0;
        // During a same-tick reversal the second key may be pressed before the
        // first is released. Sample an opposing pair at the next input tick,
        // but still deliver real releases and sprint edges immediately.
        if (directionEdge && active && f == 0 && l == 0
                && (o.keyUp.isDown() || o.keyLeft.isDown())) return;
        var next = new DodgeInput(f, l, physicalDown);
        if (!next.equals(last)) {
            last = next;
            PacketHandler.INSTANCE.sendToServer(next);
        }
        if (!active || f == 0 && l == 0) autoSprint = false;
    }
    public static void resetInput() {
        physicalDown = false;
        autoSprint = false;
        last = null;
    }

    @SubscribeEvent public static void key(InputEvent.Key e) {
        if (e.getAction() == GLFW.GLFW_REPEAT) return;
        boolean sprint = Minecraft.getInstance().options.keySprint.matches(e.getKey(), e.getScanCode());
        update(sprint ? e.getAction() : -1, !sprint);
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Post e) {
        if (Minecraft.getInstance().options.keySprint.matchesMouse(e.getButton())) update(e.getAction());
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        update(-1);
    }
    public static void accept(DodgeMotion msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(msg.entity()) instanceof AbstractClientPlayer p)) return;
        if (p == mc.player && p != actor) update(-1);
        if (p == actor && playback != null && canMove(actor)
                && playback.canDeferBoundary(msg.x() - p.getX(), msg.z() - p.getZ(), localHeading.x, localHeading.z)) {
            // The server may finish first. A newer server state (including a
            // chain or a sprint stop) supersedes the earlier pending one.
            pending = msg;
            return;
        }
        apply(p, msg, 0, 0);
    }

    private static boolean canMove(LocalPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        return p.isAlive() && !p.isPassenger() && !p.isSleeping() && !p.isFallFlying()
                && p.level() == mc.level && mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SURVIVAL;
    }

    private static void apply(AbstractClientPlayer p, DodgeMotion msg, double afterX, double afterZ) {
        Minecraft mc = Minecraft.getInstance();
        Motion old = motions.get(p);
        long now = p.level().getGameTime();
        if (old != null) {
            long end = old.action.start + old.action.duration;
            boolean ending = msg.forward() == 0 && msg.left() == 0;
            // A sprint handoff confirms a natural finish even when the client clock
            // is behind. A stop without sprint may also be a cancellation.
            boolean completed = ending ? msg.sprint() || old.age(p, 1) >= old.action.duration - DodgeRecovery.FOLLOW_THROUGH
                    : msg.start() >= end;
            if (completed && old.age(p, 0) < old.action.duration + DodgeRecovery.FOLLOW_THROUGH) {
                landed.put(p, old);
            } else {
                landed.remove(p);
            }
        }
        if (msg.releasePose()) landed.remove(p);
        boolean joinedInFlight = false;
        if (msg.forward() == 0 && msg.left() == 0) motions.remove(p);
        else {
            var action = new DodgeAction(msg.start(), msg.forward(), msg.left(),
                    mc.getConnection() != null && PacketHandler.hasRollPace(mc.getConnection().getConnection()));
            int elapsed = DodgePlayback.initialFrame(action, now, p == mc.player);
            if (p == mc.player) {
                var next = new DodgePlayback(action);
                if (old != null && clearWalk(p)) {
                    Vec3 heading = DodgeMovement.heading(action, msg.yaw());
                    joinedInFlight = next.join(playback, msg.x(), msg.z(), p.getX(), p.getZ(), heading.x, heading.z);
                    elapsed = next.steps();
                }
                playback = next;
            }
            motions.put(p, new Motion(p, action, msg.yaw(), elapsed, landed.get(p)));
        }
        if (p == mc.player) {
            boolean ending = msg.forward() == 0 && msg.left() == 0;
            if (ending && old == null) {
                // A later sprint stop is a state change, not a movement correction.
                if (autoSprint) p.setSprinting(false);
                autoSprint = false;
                return;
            }
            // Reconcile the horizontal origin at the two action boundaries without resetting
            // vanilla teleport acknowledgements, vertical movement or camera interpolation.
            boolean confirmed = ending && playback != null && (playback.confirms(msg.x(), msg.z())
                    || playback.confirmsBeforeImpulse(msg.x(), msg.z(), afterX, afterZ));
            if (!joinedInFlight && !confirmed) {
                p.setPos(msg.x(), p.getY(), msg.z());
            }
            if (msg.forward() != 0 || msg.left() != 0) {
                Vec3 velocity = p.getDeltaMovement();
                p.setDeltaMovement(0, velocity.y, 0);
            }
            if (ending) playback = null;
            pending = null;
            localHeading = ending ? Vec3.ZERO : motions.get(p).direction();
            autoSprint = msg.sprint() && playing(mc) && last != null && (last.forward() != 0 || last.left() != 0);
            p.setSprinting(autoSprint);
        }
    }
    @SubscribeEvent public static void movement(MovementInputUpdateEvent e) {
        if (!(e.getEntity() instanceof LocalPlayer local) || local != actor) return;
        var input = e.getInput();
        if (playback != null && playback.moving() && canMove(local)) {
            input.forwardImpulse = 0; input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = false;
            local.setSprinting(false);
        } else if (autoSprint && !local.isSprinting() && canMove(local) && playing(Minecraft.getInstance())
                && (local.isUnderWater() ? input.hasForwardImpulse() : input.forwardImpulse >= .8F)
                && !input.shiftKeyDown && !local.isUsingItem() && !local.horizontalCollision
                && !local.hasEffect(MobEffects.BLINDNESS)
                && (local.getFoodData().getFoodLevel() > 6 || local.getAbilities().mayfly)) {
            // Only resume a server-confirmed handoff. Apply the intent to the
            // current input before vanilla travel.
            local.setSprinting(true);
        }
    }
    private static boolean clearWalk(AbstractClientPlayer player) {
        return player.onGround() && !player.horizontalCollision && player.getY() == player.yo
                && !player.isUsingItem() && !player.isCrouching() && player.hurtTime == 0;
    }

    @SubscribeEvent public static void travel(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof AbstractClientPlayer player)) return;
        // Sample actual travel once, at the first ordinary step. An incoming
        // chain has its own clip. Rendering never advances this decision.
        Motion landing = motions.get(player);
        if (landing != null) landing.trackTurn(player);
        else landing = landed.get(player);
        if (landing != null) landing.trackWalk(player);
        if (!(player instanceof LocalPlayer p) || actor != p || playback == null) return;
        if (!canMove(p)) {
            pending = null;
            playback = null;
            motions.remove(p);
            landed.remove(p);
            return;
        }
        if (!playback.moving()) {
            playback.observeWalk(p.getX(), p.getZ(), clearWalk(p));
            return;
        }
        // No movement input is active here. Capture external physics
        // separately when a stop packet is already waiting for the last step.
        double afterX = p.getX() - p.xo, afterZ = p.getZ() - p.zo;
        Motion m = motions.get(p);
        DodgeMovement.move(p, localHeading.scale(playback.advance()), m == null ? null : m.action);
        if (m != null && playback.steps() == m.action.duration - 3 && p.onGround()) {
            double lead = m.action.travel.blocks - m.action.distanceAt(playback.steps());
            m.plant = p.position().add(localHeading.scale(lead));
        }
        if (!playback.moving()) {
            playback.rememberEnd(p.getX(), p.getZ());
            if (pending != null) apply(p, pending, afterX, afterZ);
        }
    }

    /** An early finish can replace the live state at the END of the
     * final update. Rendering is still interpolating that last step.
     * The retained clip cannot hold input or delay the incoming action. */
    static DodgeAction renderAction(AbstractClientPlayer p, DodgeAction landing, float partial) {
        DodgeAction active = visibleAction(p);
        if (landing == null || landing == active) return active;
        float incoming = active == null ? 0 : age(p, active, partial);
        return DodgeRecovery.lastInterval(landing, age(p, landing, partial), incoming) ? landing : active;
    }

    static float relativeYaw(AbstractClientPlayer player, DodgeAction action, float bodyYaw) {
        Motion motion = motion(player, action);
        return DodgeRecovery.nearYaw(motion.turn, bodyYaw - motion.facing());
    }

    static DodgeClips.Key pose(AbstractClientPlayer player, DodgeAction action, float partialTick) {
        Motion motion = motion(player, action);
        float tick = motion.age(player, partialTick);
        DodgeClips clip = DodgeClips.select(action);
        if (clip != DodgeClips.ROLL && motion.sampler == DodgeAnimationRegistry.DEFAULT)
            return DodgeRecovery.stepIn(clip, tick, motion.entryLead);
        var key = motion.sampler.sample(clip,tick);
        return motion.entryLead > 0 && tick < 2 ? key.withWeight(key.weight() * DodgeRecovery.takeover(tick)) : key;
    }

    static float liftOff(AbstractClientPlayer p, float partial) {
        Motion motion = motions.get(p);
        return motion != null && motion.entryLead > 0 && motion.sampler == DodgeAnimationRegistry.DEFAULT
                ? DodgeRecovery.unload(motion.age(p, partial)) : 0;
    }

    static DodgeAction landing(AbstractClientPlayer player, float partial) {
        if (!player.isAlive() || player.level() != Minecraft.getInstance().level
                || player.isPassenger() || player.isSleeping() || player.isFallFlying()) return null;
        Motion current = motions.get(player);
        if (current != null && DodgeRecovery.stride(current.action, current.age(player,partial)) > 0)
            return current.action;
        Motion previous = landed.get(player);
        if (previous == null) return null;
        if (previous.age(player,partial) >= previous.action.duration + DodgeRecovery.FOLLOW_THROUGH) {
            landed.remove(player);
            return null;
        }
        return previous.action;
    }

    private static Motion motion(AbstractClientPlayer p, DodgeAction action) {
        Motion m = motions.get(p);
        return m != null && m.action == action ? m : landed.get(p);
    }

    static float pivot(AbstractClientPlayer p, DodgeAction action) {
        return motion(p,action).pivot;
    }

    static float age(AbstractClientPlayer p, DodgeAction action, float partial) {
        return motion(p,action).age(p,partial);
    }

    static boolean defaultClip(AbstractClientPlayer p, DodgeAction action) {
        return motion(p, action).sampler == DodgeAnimationRegistry.DEFAULT;
    }

    static Vec3 approachTarget(AbstractClientPlayer p, DodgeAction action, float partial, float yaw,
                               boolean trailing) {
        Motion m = motion(p, action);
        boolean roll = action.forward > 0;
        Vec3 stance = trailing ? (roll ? new Vec3(-.15 * DodgeRecovery.stanceSide(action),0,DodgeRecovery.trailOffset(action))
                : new Vec3(-.625 * action.left,0,.015))
                : landingOffset(action);
        Vec3 lead = m.plant == null
                ? m.direction().scale(action.travel.blocks - action.distanceAt(m.age(p,partial)))
                : m.plant.subtract(p.getPosition(partial));
        return lead.add(stance.yRot((float)Math.toRadians(-m.facing()))).yRot(yaw);
    }

    private static Vec3 landingOffset(DodgeAction action) {
        return action.forward > 0 ? new Vec3(.22 * DodgeRecovery.stanceSide(action),0,.04) : action.left != 0
                ? new Vec3(.17 * action.left,0,-.15) : new Vec3(-.21,0,-.08);
    }

    /** A small stance offset around the predicted end of travel, in the
     * original heading. Turning the torso must not drag the foot with it. */
    static Vec3 supportTarget(AbstractClientPlayer p, DodgeAction action, float partial, float yaw, boolean pushOff) {
        Motion m = motion(p,action);
        if (m.plant == null || !p.onGround() || p.isCrouching()) return null;
        boolean roll = action.forward > 0;
        float facing = m.facing();
        Vec3 stance = landingOffset(action);
        if (pushOff) {
            // Opposite sole at the transfer of weight. Rotate in the
            // outgoing stance, independently of the next torso turn.
            stance = roll ? new Vec3(-.20 * DodgeRecovery.stanceSide(action),0,.10) : action.left != 0
                    ? new Vec3(-.03 * action.left,0,.25) : new Vec3(.16,0,.20);
        }
        Vec3 offset = m.plant.subtract(p.getPosition(partial)).add(stance.yRot((float)Math.toRadians(-facing)));
        return offset.yRot(yaw);
    }

    static float supportShare(AbstractClientPlayer p, DodgeAction action, float phase) {
        Motion m = motion(p, action);
        return m.supportShare * DodgeRecovery.releaseWalk(phase - m.walkEnded);
    }

    static Vec3 nextFoot(AbstractClientPlayer p, DodgeAction action, float partial, float yaw) {
        Vec3 target = motion(p, action).nextFoot;
        if (target == null || !clearWalk(p)) return null;
        Vec3 center = p.getPosition(partial);
        Vec3 offset = target.subtract(center.x, 0, center.z);
        return offset.lengthSqr() <= 1 ? offset.yRot(yaw) : null;
    }

    static Vec3 footTarget(AbstractClientPlayer p, DodgeAction action, float partial) {
        Motion m = motion(p,action);
        if (m.plant != null)
            return m.plant.subtract(p.getPosition(partial)).add(m.direction().scale(.04)).multiply(1,0,1);
        float age = m.age(p,partial);
        // Fallback for observers joining mid-clip and unsupported landings.
        double lead = action.travel.blocks - action.distanceAt(age) + .04;
        Vec3 position = m.direction().scale(lead);
        if (age > action.duration) {
            position = position.subtract(p.getX()-p.xo,0,p.getZ()-p.zo);
        }
        return position;
    }

    public static DodgeAction visibleAction(AbstractClientPlayer player) {
        if (!player.isAlive() || player.level() != Minecraft.getInstance().level) return null;
        Motion motion = motions.get(player);
        DodgeAction a = motion == null ? null : motion.action;
        return a != null && motion.age(player,0) < a.duration ? a : null;
    }
}
