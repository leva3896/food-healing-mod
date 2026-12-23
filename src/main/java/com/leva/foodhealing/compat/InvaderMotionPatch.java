package com.leva.foodhealing.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import java.util.ArrayList;
import java.util.Set;

/** Atomic rewrite of one audited external zero setter, retaining every other source operation. */
public final class InvaderMotionPatch {
    private InvaderMotionPatch() { }

    public static boolean apply(ClassNode node) {
        if (!Set.of("io/github/kosianodangoo/trialmonolith/common/entity/SmallBeamEntity",
                "io/github/kosianodangoo/trialmonolith/common/entity/DamageCubeEntity").contains(node.name)) return false;
        var methods = node.methods.stream().filter(m -> m.name.equals("lambda$activate$0")).toList();
        if (methods.size() != 1) return false;
        var method = methods.get(0);
        if (!method.desc.equals("(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;)V")
                || (method.access & Opcodes.ACC_STATIC) != 0) return false;
        var calls = new ArrayList<MethodInsnNode>();
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && call.owner.equals("net/minecraft/world/entity/Entity")
                    && call.name.equals("m_20334_") && call.desc.equals("(DDD)V")) calls.add(call);
        }
        if (calls.size() != 1) return false;
        var call = calls.get(0);
        AbstractInsnNode previous = call;
        for (int i = 0; i < 3; i++) {
            do { previous = previous.getPrevious(); } while (previous != null && previous.getOpcode() < 0);
            if (previous == null || previous.getOpcode() != Opcodes.DCONST_0) return false;
        }
        // All anchors and operands have passed; no partial mutation is possible on mismatch.
        method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/leva/foodhealing/compat/InvaderProjectileAccess", "dispatch",
                "(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/world/entity/Entity;)V", false));
        method.maxStack++;
        return true;
    }
}
