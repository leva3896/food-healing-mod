package com.leva.foodhealing.dodge;

import com.leva.foodhealing.FoodHealingMod;
import com.leva.foodhealing.network.DodgeInput;
import com.leva.foodhealing.network.DodgeMotion;
import com.leva.foodhealing.network.PacketHandler;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = FoodHealingMod.MODID)
public final class ServerDodge {
    private static final Map<ServerPlayer, State> PLAYERS = new WeakHashMap<>();
    // Independent of motion, auto-sprint and the user's current setting. Never serialized.
    private static final Map<ServerPlayer, EvadeWindow> WINDOWS = new WeakHashMap<>();
    private static final class State {
        int forward, left;
        boolean down, sprint, finishOnly;
        DodgeAction action;
        Vec3 heading, impulse;
        float yaw;
        double consumedDistance;
        double impulseFloor = Double.NaN, impulseRise, impulseY;
        double supportY = Double.NaN;
        final DodgeBoundary boundary = new DodgeBoundary();
        boolean moving() { return forward != 0 || left != 0; }
    }
    private static boolean allowed(ServerPlayer p) {
        return p.isAlive() && !p.isPassenger() && !p.isSleeping() && !p.isFallFlying()
                && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    public static void input(ServerPlayer p, DodgeInput msg) {
        if (!allowed(p)) { clear(p); return; }
        if (!p.getCapability(com.leva.foodhealing.capability.ShokugiProvider.SHOKUGI_CAPA)
                .map(com.leva.foodhealing.capability.IShokugiData::isDodgeEnabled).orElse(false)) return;
        State s = PLAYERS.computeIfAbsent(p, ignored -> new State());
        boolean press = msg.down() && !s.down;
        s.down = msg.down(); s.forward = msg.forward(); s.left = msg.left();
        long now = p.level().getGameTime();
        if (s.finishOnly) {
            if (!s.action.finished(now)) return;
            finish(p, s, false);
            if (!press) return;
        }
        if (!s.moving()) {
            if (s.action != null) s.action.dropReservation();
            if (s.sprint) finish(p, s, false);
            return;
        }
        if (s.action != null && s.action.finished(now)) {
            // A fresh press precisely on the boundary starts without an intermediate sprint.
            if (s.action.chained(true) || press) { if (!begin(p, s, now)) finish(p, s, false); }
            else finish(p, s, true);
        } else if (press) {
            if (s.action == null) begin(p, s, now);
            else s.action.reserve(now);
        }
        // An input task may arrive after this tick's connection update. Apply tick zero
        // here as well; the cumulative cursor makes a second visit in the same tick inert.
        if (s.action != null && s.action.start == now) advanceTravel(p);
    }

    private static boolean begin(ServerPlayer p, State s, long now) {
        var food = p.getFoodData();
        // Every FHR dodge starts from a sprint-key intent.
        var paid = DodgeAction.charge(food.getFoodLevel(), food.getSaturationLevel(), com.leva.foodhealing.RushCombat.stage(p));
        if (paid == null) return false;
        food.setFoodLevel(paid.food()); food.setSaturation(paid.saturation());
        p.connection.send(new ClientboundSetHealthPacket(p.getHealth(), paid.food(), paid.saturation()));
        int rank = p.getCapability(com.leva.foodhealing.capability.ShokugiProvider.SHOKUGI_CAPA)
                .filter(com.leva.foodhealing.FoodHealingSkills::advancedUnlocked)
                .map(data -> com.leva.foodhealing.FoodHealingSkills.getEnabledLevel(data,
                        com.leva.foodhealing.FoodHealingSkillIds.EVADE_WINDOW)).orElse(0);
        WINDOWS.computeIfAbsent(p, ignored -> new EvadeWindow()).open(now, rank);
        s.action = new DodgeAction(now, s.forward, s.left,
                PacketHandler.hasRollPace(p.connection.connection));
        s.boundary.clear();
        s.consumedDistance = 0;
        s.impulse = null;
        s.impulseFloor = Double.NaN;
        s.supportY = Double.NaN;
        s.yaw = p.getYRot();
        s.heading = DodgeMovement.heading(s.action, s.yaw);
        s.sprint = false;
        p.setSprinting(false);
        sync(p, s);
        return true;
    }

    /** Only retain vanilla physics attributable to a server-issued impulse.
     * A velocity packet carries post-drag motion, so start on the next update.
     * Do not trust packet coordinates, replay a clipped step, or affect Y. */
    public static boolean retainImpulse(ServerPlayer p, double x, double y, double z) {
        State s = PLAYERS.get(p);
        if (s == null || s.action == null) return false;
        Vec3 previous = s.impulse;
        if (!p.hurtMarked && previous == null) return false;
        Vec3 speed = p.getDeltaMovement();
        s.impulse = speed.horizontalDistanceSqr() >= 9.0E-6 ? speed : null;
        double floor = s.impulseFloor;
        s.impulseFloor = Double.NaN;
        if (x != p.xo || y != p.yo || z != p.zo) return false;
        if (p.hurtMarked) {
            // First velocity transmitted to the owner is already post-drag.
            if (s.impulse != null && y == s.supportY && flatLaunch(p, y, 0)) {
                // Keeping sub-packet fractions on one side made the end
                // confirmation disagree even on an empty floor. A late
                // correction would then undo valid walking after landing.
                double vx = DodgeBoundary.sharedSpeed(speed.x);
                double vz = DodgeBoundary.sharedSpeed(speed.z);
                if (vx != speed.x || vz != speed.z) {
                    s.impulse = new Vec3(vx, speed.y, vz);
                    p.setDeltaMovement(s.impulse);
                }
                if (speed.y > 0 && p.getY() > y) {
                    s.impulseFloor = y;
                    s.impulseRise = 0;
                    s.impulseY = DodgeBoundary.launch(speed.y);
                }
            }
            return false;
        }
        if (previous == null) return false;
        double dx = p.getX() - x;
        double dz = p.getZ() - z;
        if (!DodgeBoundary.matchesImpulse(previous.x, previous.z, dx, dz,
                p.horizontalCollision && speed.x == 0, p.horizontalCollision && speed.z == 0)) return false;
        // Vanilla still restores its accepted height. An airborne impulse
        // must not carry a player through a solid obstacle at that height.
        if (y != p.getY() && !p.level().noCollision(p, p.getBoundingBox()
                .move(0, y - p.getY(), 0).expandTowards(-dx, 0, -dz))) return false;
        if (s.impulse != null && Double.isFinite(floor) && y >= floor) {
            // A batch of ground + rising packets may trigger vanilla's
            // jumpFromGround and change server velocity without another
            // impulse. Follow the original transmitted arc for drag only.
            // Never alter the packet, vertical motion or ground state.
            double rise = s.impulseRise;
            double next = Math.max(0, rise + DodgeBoundary.travelY(s.impulseY));
            float drag = DodgeBoundary.flatDrag(rise, dx, dz, speed.x, speed.z);
            if (Float.isFinite(drag) && flatLaunch(p, floor, Math.max(rise, next))) {
                if (Math.abs(speed.x - dx * drag) > 1.0E-8 || Math.abs(speed.z - dz * drag) > 1.0E-8) {
                    s.impulse = new Vec3(dx * drag, speed.y, dz * drag);
                    p.setDeltaMovement(s.impulse);
                }
                if (next > 0 || y > floor) {
                    s.impulseFloor = floor;
                    s.impulseRise = next;
                    double gravity = p.getAttributeValue(net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get());
                    s.impulseY = next == 0 ? 0 : DodgeBoundary.gravityStep(s.impulseY, gravity);
                }
            }
        }
        return true;
    }

    // Give control back immediately at walls, ledges, steps, custom
    // surfaces or blocked vertical travel. No synthetic ground contact.
    private static boolean flatLaunch(ServerPlayer p, double floor, double rise) {
        if (p.horizontalCollision || p.isInWaterOrBubble() || p.isInLava() || p.onClimbable()
                || floor != Math.floor(floor) || !allowed(p) || p.isNoGravity()
                || p.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION)
                || p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) return false;
        var level = p.level();
        var pos = net.minecraft.core.BlockPos.containing(p.getX(), floor - .5, p.getZ());
        var state = level.getBlockState(pos);
        return state.isCollisionShapeFullBlock(level, pos) && state.getFriction(level, pos, p) == .6F
                && level.noCollision(p, p.getBoundingBox().move(0, floor - p.getY(), 0).expandTowards(0, rise, 0));
    }

    /** Vanilla restores firstGoodX/Z directly after ServerPlayer.doTick. Advance only after that restore. */
    public static void advanceTravel(ServerPlayer p) {
        State s = PLAYERS.get(p);
        if (s == null || s.action == null) return;
        long now = p.level().getGameTime();
        // A short upward push can be exhausted before its velocity
        // arrives. Recheck the previous supporting surface after restore.
        if (s.impulse != null && p.getY() == s.supportY) DodgeMovement.recheckSupport(p, Vec3.ZERO);
        // Finish at the connection's accepted location, after the vanilla
        // restore. PlayerTick.END can still contain a provisional physics step.
        if (s.action.finished(now)) {
            if (s.finishOnly) { finish(p, s, false); return; }
            if (!s.action.chained(s.moving()) || !begin(p, s, now)) {
                finish(p, s, s.moving());
                return;
            }
        }
        long age = now - s.action.start;
        double target = s.action.distanceAt(age + 1);
        double step = target - s.consumedDistance;
        if (step > 0) {
            s.consumedDistance = target; // Blocked travel is spent as well.
            double beforeY = p.getY();
            if (p.onGround()) s.boundary.record(p.getX(), beforeY, p.getZ());
            else s.boundary.clear();
            DodgeMovement.move(p, s.heading.scale(step), s.action);
            s.supportY = p.onGround() ? p.getY() : Double.NaN;
            s.action.recordStep(beforeY, p.getY());
            // Refresh vanilla bookkeeping locally. No position packet is sent.
            p.connection.resetPosition();
        }
    }

    /** A move packet sampled before a step-up may arrive after the server climbed it.
     * Keep the achieved height only while the proposed descent intersects the solid step.
     * Open ledges, jumps, and ordinary vertical movement still use the vanilla packet. */
    public static double reconcileStepY(ServerPlayer player, double packetY) {
        State state = PLAYERS.get(player);
        if (state == null || state.action == null
                || !state.action.couldTrailStep(player.getY(), packetY, player.maxUpStep())) return packetY;
        return player.level().noCollision(player, player.getBoundingBox().move(0, packetY - player.getY(), 0))
                ? packetY : player.getY();
    }

    /** Only used by the existing two horizontal packet reads, after vanilla validation. */
    public static boolean ownsHorizontal(ServerPlayer p, ServerboundMovePlayerPacket packet) {
        State s = PLAYERS.get(p);
        if (s == null) return false;
        if (s.action != null) return true;
        if (!s.boundary.armed() || !packet.hasPosition()) return false;
        double x = p.getX(), y = p.getY(), z = p.getZ();
        return s.boundary.echo(p.level().getGameTime(), x, y, z, packet.getX(x), packet.getY(y), packet.getZ(z));
    }

    public static boolean inMotion(ServerPlayer p) {
        State s = PLAYERS.get(p);
        return s != null && s.action != null;
    }

    /** Stop accepting input for this action without changing its start, travel or immunity. */
    public static void disable(ServerPlayer p) {
        State s = PLAYERS.get(p);
        if (s == null) return;
        s.down = false;
        s.forward = s.left = 0;
        s.finishOnly = true;
        if (s.action != null) {
            s.action.dropReservation();
        } else {
            if (s.sprint) p.setSprinting(false);
            s.sprint = false;
            sync(p, s);
            PLAYERS.remove(p);
        }
    }

    private static void finish(ServerPlayer p, State s, boolean sprint) {
        if (s.action != null && s.action.finished(p.level().getGameTime()) && p.onGround()) {
            s.boundary.finish(p.level().getGameTime(), p.getX(), p.getY(), p.getZ());
        }
        s.action = null;
        s.sprint = sprint && !p.isCrouching()
                && !p.isUsingItem() && !p.horizontalCollision;
        p.setSprinting(s.sprint);
        sync(p, s);
        s.finishOnly = false;
    }

    private static void sync(ServerPlayer p, State s) {
        PacketHandler.INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), snapshot(p, s));
    }

    @SubscribeEvent public static void startTracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer actor) {
            State s = PLAYERS.get(actor);
            if (s != null && s.action != null)
                PacketHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> viewer), snapshot(actor, s));
        }
    }

    private static DodgeMotion snapshot(ServerPlayer p, State s) {
        DodgeAction a = s.action;
        return new DodgeMotion(p.getId(), a == null ? 0 : a.start,
                a == null ? 0 : a.forward, a == null ? 0 : a.left, s.yaw, p.getX(), p.getZ(), s.sprint, a == null && s.finishOnly);

    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        State s = PLAYERS.get(p);
        if (s == null) return;
        if (!allowed(p)) { clear(p); return; }
        if (s.action != null) {
            if (!s.action.finished(p.level().getGameTime())) p.setSprinting(false);
        } else if (s.sprint && (!s.moving() || p.horizontalCollision || p.isCrouching()
                || p.isUsingItem())) finish(p, s, false);
    }

    public static boolean immune(Entity target) {
        if (!(target instanceof ServerPlayer p) || !allowed(p)) return false;
        long now = p.level().getGameTime();
        EvadeWindow window = WINDOWS.get(p);
        if (window != null && window.contains(now)) return true;
        State s = PLAYERS.get(p);
        // A mob can hit before the connection's post-move hook in the boundary tick.
        // Commit a due chain exactly once (including payment) before deciding that hit.
        // advanceTravel still owns all actual displacement and the velocity cursor.
        if (s != null && s.action != null && !s.finishOnly && s.action.chained(s.moving())
                && now - s.action.start == s.action.duration && begin(p, s, now)) return true;
        return false;
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent e) {
        if (immune(e.getEntity())) e.setCanceled(true);
    }
    private static void clear(ServerPlayer p) {
        WINDOWS.remove(p);
        State s = PLAYERS.remove(p);
        if (s != null && (s.action != null || s.sprint)) finish(p, s, false);
    }
    @SubscribeEvent public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) clear(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { PLAYERS.remove(p); WINDOWS.remove(p); }
    }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) clear(p);
    }
}
