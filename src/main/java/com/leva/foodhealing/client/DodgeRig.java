package com.leva.foodhealing.client;

import com.leva.foodhealing.dodge.DodgeAction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The active scope is one player renderer invocation, including its armor and held-item layers. */
public final class DodgeRig {
    private static final float RAD = Mth.DEG_TO_RAD;
    private static final ArrayDeque<DodgeRig> stack = new ArrayDeque<>();
    private final AbstractClientPlayer actor;
    private final PlayerModel<?> model;
    private static final DodgeClips.Key REST = DodgeClips.SIDE.sample(16);
    private final DodgeAction action;
    private final DodgeAction landing;
    private final float stride, gaitSpeed, liftOff, phase, partial;
    private final DodgeRecovery.Step step;
    private final net.minecraft.world.phys.Vec3 supportTarget;
    private final net.minecraft.world.phys.Vec3 pushTarget, nextFoot;
    private final float supportWeight, stepCarry;
    private final net.minecraft.world.phys.Vec3 strideVector;
    private final PoseStack matrices;
    private final DodgeClips.Key pose;
    private final boolean mirror;
    private final IdentityHashMap<ModelPart,PartPose> saved = new IdentityHashMap<>();
    private final IdentityHashMap<ModelPart,Joint> bends = new IdentityHashMap<>();
    public record Joint(float pivot, float radians) {
        static final int SEGMENTS = 4;
        static final float HALF_BAND = 2.25f;

        float ringHeight(int index) { return pivot - HALF_BAND + index * (2 * HALF_BAND / SEGMENTS); }
        float axisZ() { return 2 * (float)Math.sin(radians * .5f); }

        void rotate(Vector3f point, float weight, float axisZ) {
            point.sub(0, pivot, axisZ).rotateX(weight * radians).add(0, pivot, axisZ);
        }
    }
    private DodgeRig(AbstractClientPlayer p, PlayerModel<?> model, PoseStack matrices, float partial, DodgeAction landing) {
        actor=p; this.model=model; this.matrices=matrices;
        action=ClientDodge.renderAction(p, landing, partial);
        mirror=action!=null && action.left<0;
        pose = action == null ? REST : ClientDodge.pose(p, action, partial);
        this.landing = landing;
        this.partial = partial;
        // If the planted leg becomes the leading leg, pick it up before
        // the lateral push. The opposite foot takes over the load.
        liftOff = action != null && landing != null && landing != action
                && action.forward <= 0 && action.left != 0 && swingLeft() == mirror
                ? ClientDodge.liftOff(p, partial) : 0;
        float age = landing == null ? 0 : ClientDodge.age(p,landing,partial);
        phase = landing == null ? 0 : age - landing.duration;
        gaitSpeed = p.walkAnimation.speed(partial);
        stride = landing == null ? 0 : DodgeRecovery.stride(landing, age)
                * (1 - pose.weight()) * DodgeRecovery.assist(gaitSpeed);
        supportWeight = stride > 0 ? DodgeRecovery.plantWeight(phase) * (1 - pose.weight()) : 0;
        if (stride > 0) {
            float yaw = Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot);
            if (action != null) yaw -= ClientDodge.relativeYaw(p, action, yaw) * pose.weight();
            strideVector = phase > 0 && p.onGround() && !p.isCrouching()
                    ? new net.minecraft.world.phys.Vec3(p.getX() - p.xo, 0, p.getZ() - p.zo).yRot(yaw * RAD) : null;
            // A second press may arrive halfway through a walking step.
            // Let the next pose take the load instead of dropping the
            // grounded foot at the instant of the new start packet.
            nextFoot = phase > 0 ? ClientDodge.nextFoot(p, landing, partial, yaw * RAD) : null;
            stepCarry = nextFoot == null ? 0 : ClientDodge.supportShare(p, landing, phase)
                    * (action == null ? 1 : DodgeRecovery.releaseWalk(ClientDodge.age(p, action, partial)));
            var foot = ClientDodge.footTarget(p,landing,partial).yRot(yaw * RAD);
            step = DodgeRecovery.contact((float)foot.z, (float)foot.x, !swingLeft(), phase);
            supportTarget = supportWeight > 0 ? ClientDodge.supportTarget(p, landing, partial, yaw * RAD, false) : null;
            pushTarget = liftOff > 0 && supportWeight > 0
                    ? ClientDodge.supportTarget(p, landing, partial, yaw * RAD, true) : null;
        } else {
            step = null;
            supportTarget = pushTarget = nextFoot = strideVector = null;
            stepCarry = 0;
        }
    }
    public static void enter(AbstractClientPlayer p, PlayerModel<?> m, PoseStack matrices,float partial) {
        DodgeAction landing = ClientDodge.landing(p, partial);
        if (!stack.isEmpty() || ClientDodge.visibleAction(p) != null || landing != null)
            stack.push(new DodgeRig(p, m, matrices, partial, landing));
    }
    public static void exit(AbstractClientPlayer p) {
        DodgeRig rig=stack.peek();
        if(rig!=null && rig.actor==p) {
            rig.saved.forEach(ModelPart::loadPose);
            stack.pop();
        }
    }
    public static void face(AbstractClientPlayer p,PoseStack matrices,float yaw,float partial) {
        DodgeRig rig=stack.peek();
        if(rig!=null && rig.actor==p && rig.action!=null) {
            matrices.mulPose(Axis.YP.rotationDegrees(ClientDodge.relativeYaw(p, rig.action, yaw) * rig.pose.weight()));
        }
    }
    public static void animate(PlayerModel<?> model, Object entity) {
        DodgeRig rig=stack.peek();
        if(rig!=null && rig.actor==entity && rig.model==model && (rig.action!=null || rig.stride>0) && rig.saved.isEmpty())rig.apply();
    }
    private void apply() {
        for(ModelPart p:new ModelPart[]{model.head,model.hat,model.body,model.leftArm,model.rightArm,
                model.leftLeg,model.rightLeg,model.jacket,model.leftSleeve,model.rightSleeve,model.leftPants,model.rightPants})
            saved.put(p,p.storePose());
        float weight=pose.weight();
        float pitch=pose.chest()*RAD*weight + 12*RAD*stride;
        float twist=pose.twist()*RAD*weight*(mirror?-1:1);
        var spine=new Quaternionf().rotateY(twist).rotateX(pitch);
        // Pivot about the belt. Shoulders and neck follow the chest; the hips stay square.
        for(ModelPart part:new ModelPart[]{model.head,model.body,model.leftArm,model.rightArm}) {
            var pivot=new Vector3f(part.x,part.y-12,part.z).rotate(spine);
            part.setPos(pivot.x,pivot.y+12,pivot.z);
        }
        model.body.yRot=model.body.yRot*(1-weight)+twist;
        model.body.xRot=model.body.xRot*(1-weight)+pitch;
        model.head.xRot=Mth.lerp(weight,model.head.xRot,(pose.chest()+pose.neck())*RAD);
        model.head.yRot=model.head.yRot*(1-weight*.82f)+twist*.35f;
        limb(model.leftArm,mirror?pose.trailArm():pose.leadArm(),true);
        limb(model.rightArm,mirror?pose.leadArm():pose.trailArm(),true);
        limb(model.leftLeg,mirror?pose.trailLeg():pose.leadLeg(),false);
        limb(model.rightLeg,mirror?pose.leadLeg():pose.trailLeg(),false);
        float side=mirror?-1:1;
        var root=new Quaternionf().rotateZ(pose.bank()*side*RAD).rotateX(pose.pitch()*RAD);
        if (stride > 0) passLandingFoot(root, side);
        float pressure = settle(root, side);
        model.leftArm.yRot+=twist;
        model.rightArm.yRot+=twist;
        model.hat.copyFrom(model.head);model.jacket.copyFrom(model.body);
        overlay(model.leftSleeve,model.leftArm);overlay(model.rightSleeve,model.rightArm);
        float low=Float.NEGATIVE_INFINITY;
        low=Math.max(low,lowest(model.head,root,4,-8,0,4));
        low=Math.max(low,lowest(model.body,root,4,0,12,2));
        for(ModelPart p:new ModelPart[]{model.leftArm,model.rightArm})low=Math.max(low,lowest(p,root,2.5f,-2,10,2));
        float left = lowest(model.leftLeg,root,2,0,12,2);
        float right = lowest(model.rightLeg,root,2,0,12,2);
        low = Math.max(low, Math.max(left, right));
        // Model space points down. Keep the supporting silhouette on the floor at contact and
        // add only the authored flight arc, without changing the entity bounds or camera.
        float ground=(24-low)*Math.max(pressure, DodgeRecovery.support(weight, stride, 24-low, phase));
        // A first step, or a new press just after landing, can rotate a
        // toe through the floor before the new clip has full weight.
        // Reuse the actual bent silhouette. Never raise the camera or chest.
        float level = 24 - ground + 16 * pose.lift();
        float leftUp = DodgeRecovery.soleRelief(left - level);
        float rightUp = DodgeRecovery.soleRelief(right - level);
        if ((leftUp > 0 || rightUp > 0) && actor.onGround() && actor.getY() == actor.yo
                && !actor.isCrouching() && !actor.horizontalCollision && !model.riding
                && (action == null || ClientDodge.defaultClip(actor, action))
                && (landing == null || ClientDodge.defaultClip(actor, landing))) {
            // Convert vertical lift back into the local frame. Tilt or bank
            // must not change the planted foot's world-space X/Z.
            Vector3f up = new Vector3f(0, -1, 0).rotate(new Quaternionf(root).conjugate());
            relieve(model.leftLeg, up, leftUp);
            relieve(model.rightLeg, up, rightUp);
        }
        overlay(model.leftPants,model.leftLeg);overlay(model.rightPants,model.rightLeg);
        matrices.translate(pose.shift()*side,(12+ground)/16-pose.lift(),0);
        matrices.mulPose(root);
        matrices.translate(0,-12f/16,0);
    }
    private static void relieve(ModelPart leg, Vector3f up, float distance) {
        leg.setPos(leg.x + up.x * distance, leg.y + up.y * distance, leg.z + up.z * distance);
    }

    private float settle(Quaternionf root, float side) {
        if (action == null || !actor.onGround() || actor.horizontalCollision || actor.isCrouching()
                || actor.getY() != actor.yo || !ClientDodge.defaultClip(actor, action)) return 0;
        float t = ClientDodge.age(actor, action, partial) - action.duration;
        var transfer = DodgeRecovery.transfer(action, t);
        if (transfer == null) return 0;
        float yaw = Mth.rotLerp(partial, actor.yBodyRotO, actor.yBodyRot);
        yaw -= ClientDodge.relativeYaw(actor, action, yaw) * pose.weight();
        boolean left = DodgeRecovery.supportsLeft(action);
        ModelPart lead = left ? model.leftLeg : model.rightLeg;
        ModelPart trail = left ? model.rightLeg : model.leftLeg;
        if (transfer.arrive() > 0)
            settleFoot(lead, root, side, ClientDodge.approachTarget(actor, action, partial, yaw * RAD, false), transfer.arrive());
        if (transfer.trail() > 0)
            settleFoot(trail, root, side, ClientDodge.approachTarget(actor, action, partial, yaw * RAD, true), transfer.trail());
        if (transfer.free() != 0) {
            // Free the passing knee only as much as contact requires. Measure
            // the real bent silhouettes in the same space used for ground height.
            ModelPart foot = transfer.free() > 0 ? trail : lead;
            ModelPart stance = foot == trail ? lead : trail;
            float gap = lowest(stance,root,2,0,12,2) - lowest(foot,root,2,0,12,2);
            float lift = Math.abs(transfer.free()) * Mth.clamp(1.1f - gap, 0, 1.95f);
            Joint joint = bends.get(foot);
            foot.y -= .9f * lift;
            foot.xRot -= .11f * lift;
            bends.put(foot, new Joint(joint.pivot(), joint.radians() + .22f * lift));
        }
        return Math.max(transfer.arrive(), transfer.trail());
    }

    private void settleFoot(ModelPart leg, Quaternionf root, float side,
                            net.minecraft.world.phys.Vec3 target, float weight) {
        // Bounded fit. Apply the envelope to the result, not the target,
        // so an unreachable target does not introduce a snap.
        float x = leg.xRot, z = leg.zRot;
        plant(leg, root, side, target, 1);
        plant(leg, root, side, target, 1);
        leg.xRot = Mth.lerp(weight, x, leg.xRot);
        leg.zRot = Mth.lerp(weight, z, leg.zRot);
    }

    private boolean swingLeft() {
        return !DodgeRecovery.supportsLeft(landing);
    }

    private void passLandingFoot(Quaternionf root, float side) {
        boolean left = swingLeft();
        ModelPart swing = left ? model.leftLeg : model.rightLeg;
        ModelPart support = left ? model.rightLeg : model.leftLeg;
        // Lift this hip towards the belt by at most 1.35 model pixels.
        // The second foot can now take weight before lateral extension.
        support.y -= 2.8f * liftOff * stride;
        contactLeg(support, step.stancePitch() - .60f * liftOff, step.stanceRoll(), step.stanceKnee() + liftOff);
        float separation = saved.get(swing).xRot - saved.get(support).xRot;
        float passing = DodgeRecovery.passingKnee(step.swingKnee(), gaitSpeed, separation);
        passing = Math.max(passing, DodgeRecovery.clearance(supportWeight, liftOff));
        contactLeg(swing, step.swingPitch() - .68f * passing, step.swingRoll(), step.swingKnee() + passing);
        Joint knee = bends.get(swing);
        float minBend = DodgeRecovery.passingFloor(phase, gaitSpeed, separation) * (1 - pose.weight());
        float pickup = Math.max(0, minBend - knee.radians());
        if (pickup > 0) {
            // Bring the toe through the support line instead of folding it
            // under a stationary thigh. Leave an already open stride alone.
            swing.xRot -= .82f * pickup;
            bends.put(swing, new Joint(knee.pivot(), minBend));
        }
        if (supportTarget != null) plant(support, root, side, supportTarget, supportWeight);
        if (pushTarget != null) plant(swing, root, side, pushTarget, 2 * liftOff * DodgeRecovery.plantWeight(phase));
        if (strideVector != null) {
            Vector3f separationXZ = sole(model.leftLeg).sub(sole(model.rightLeg)).rotate(root);
            float along = (float)(separationXZ.x * strideVector.x - separationXZ.z * strideVector.z);
            float advance = Mth.lerp(ClientDodge.pivot(actor, landing), DodgeRecovery.freeFoot(phase, along),
                    DodgeRecovery.exchange(phase, !left)) * (1 - pose.weight());
            if (stepCarry > 0) {
                // Match the next foot in world space while the hips move
                // past it. A reversal or chain has a different transfer.
                float land = DodgeRecovery.landNext(phase) * stepCarry;
                Joint bend = bends.get(swing);
                float extension = (.32f - bend.radians()) * land;
                swing.xRot -= .5f * extension;
                bends.put(swing, new Joint(bend.pivot(), bend.radians() + extension));
                settleFoot(swing, root, side, nextFoot, land);
                float push = (left ? -1.18f : 1.18f) * DodgeRecovery.passNext(phase);
                advance = Mth.lerp(stepCarry, advance, push);
            }
            ModelPart toe = advance > 0 ? model.leftLeg : model.rightLeg;
            float clearance = Math.abs(advance);
            // At most 1.27 model pixels at the hip. A matched bend
            // keeps the ankle moving forward while the other foot bears weight.
            Joint joint = bends.get(toe);
            toe.y -= .94f * clearance;
            toe.xRot -= .13f * clearance;
            bends.put(toe, new Joint(joint.pivot(), joint.radians() + .26f * clearance));
        }
        // Preserve vanilla held-item and use poses under a small counter-swing.
        ModelPart counter = left ? model.rightArm : model.leftArm;
        ModelPart other = left ? model.leftArm : model.rightArm;
        float drive = step.drive() * stride + .35f * pickup;
        counter.xRot -= drive;
        other.xRot += .72f * drive;
    }

    private Vector3f sole(ModelPart part) {
        Joint knee = bends.get(part);
        Vector3f sole = new Vector3f(0,12,0);
        knee.rotate(sole,1,knee.axisZ());
        sole.rotateX(part.xRot).rotateY(part.yRot).rotateZ(part.zRot);
        return sole.add(part.x, part.y - 12, part.z);
    }

    // One bounded angular correction of the supporting leg, using the
    // same calf pivot and base sole as the mesh. Never translate the actor.
    private void plant(ModelPart part, Quaternionf root, float side,
                       net.minecraft.world.phys.Vec3 target, float strength) {
        Vector3f sole = sole(part);
        float radius = Math.max(8, sole.y - part.y + 12);
        sole.rotate(root);
        // Vanilla PlayerRenderer scales model space by 15/16.
        final float units = 16f / .9375f;
        // The clip's root translation is in blocks before player scaling.
        float dx = units * (float)target.x - 16 * pose.shift()*side - sole.x;
        float dz = -units * (float)target.z - sole.z;
        part.zRot -= strength * Mth.clamp(dx / radius, -.16f, .16f);
        part.xRot += strength * Mth.clamp(dz / radius, -.16f, .16f);
    }

    private void contactLeg(ModelPart part, float pitch, float roll, float bend) {
        // Replace only the available vanilla fraction. Adding a fixed offset on
        // top of an arbitrary walk phase can cancel the next step completely.
        PartPose rest = saved.get(part);
        part.xRot += (pitch - rest.xRot) * stride;
        part.zRot += (roll - rest.zRot) * stride;
        Joint knee = bends.get(part);
        bends.put(part, new Joint(knee.pivot(), knee.radians() + bend * stride));
    }

    private void limb(ModelPart part,DodgeClips.Limb limb,boolean arm) {
        float w=pose.weight();
        part.xRot=Mth.lerp(w,part.xRot,limb.pitch()*RAD);
        part.yRot*=1-w;
        part.zRot=Mth.lerp(w,part.zRot,limb.spread()*(mirror?-1:1)*RAD);
        bends.put(part,new Joint(arm?4:6,limb.bend()*RAD*w));
    }
    private void overlay(ModelPart layer,ModelPart parent){layer.copyFrom(parent);bends.put(layer,bends.get(parent));}
    private float lowest(ModelPart part,Quaternionf root,float width,float top,float bottom,float depth) {
        var rotation=new Quaternionf().rotationZYX(part.zRot,part.yRot,part.xRot);
        Joint j=bends.get(part);
        float max=-Float.MAX_VALUE;
        float axisZ = j == null ? 0 : j.axisZ();
        int last = j == null ? 1 : Joint.SEGMENTS + 2;
        for (int ring = 0; ring <= last; ring++) {
            float y = ring == 0 ? top : ring == last ? bottom : j.ringHeight(ring-1);
            float weight = ring == last ? 1 : Math.max(0, ring-1) / (float)Joint.SEGMENTS;
            for(int sx=-1;sx<=1;sx+=2)for(int sz=-1;sz<=1;sz+=2){
                var point=new Vector3f(sx*width,y,sz*depth);
                if (j != null && weight > 0) j.rotate(point, weight, axisZ);
                point.rotate(rotation).add(part.x,part.y-12,part.z).rotate(root);
                max=Math.max(max,point.y+12);
            }
        }
        return max;
    }
    public static Joint joint(ModelPart part) {
        DodgeRig rig=stack.peek();
        return rig==null?null:rig.bends.get(part);
    }
    public static void copyArmor(HumanoidModel<?> source,HumanoidModel<?> target){
        DodgeRig rig=stack.peek();
        if(rig==null || rig.model!=source || rig.bends.isEmpty())return;
        rig.bends.put(target.leftArm,rig.bends.get(source.leftArm));rig.bends.put(target.rightArm,rig.bends.get(source.rightArm));
        rig.bends.put(target.leftLeg,rig.bends.get(source.leftLeg));rig.bends.put(target.rightLeg,rig.bends.get(source.rightLeg));
    }
    public static void hand(PlayerModel<?> m,HumanoidArm arm,PoseStack matrices){
        Joint j=joint(arm==HumanoidArm.LEFT?m.leftArm:m.rightArm);
        if (j != null) {
            float axisZ = j.axisZ() / 16;
            matrices.translate(0, j.pivot / 16, axisZ);
            matrices.mulPose(Axis.XP.rotation(j.radians));
            matrices.translate(0, -j.pivot / 16, -axisZ);
        }
    }
}
