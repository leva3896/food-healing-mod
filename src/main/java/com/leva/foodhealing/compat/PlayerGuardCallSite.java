package com.leva.foodhealing.compat;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Preserve the native receiver and argument slots for other mods' damage modifiers. */
final class PlayerGuardCallSite {
    private static final String DESCRIPTOR = "(Lnet/minecraft/world/damagesource/DamageSource;F)Z";
    private static final String BRIDGE = "foodhealing$shieldImpact";

    static void apply(ClassNode player) {
        List<MethodNode> hurt = player.methods.stream().filter(m -> DESCRIPTOR.equals(m.desc)
                && ("m_6469_".equals(m.name) || "hurt".equals(m.name))).toList();
        boolean bridge = player.methods.stream().anyMatch(m -> BRIDGE.equals(m.name)
                && DESCRIPTOR.equals(m.desc) && (m.access & Opcodes.ACC_PRIVATE) != 0);
        if (hurt.size() != 1 || !bridge) throw new IllegalStateException("Missing player guard bridge");
        MethodInsnNode found = null;
        for (var insn : hurt.get(0).instructions) {
            if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                    && call.owner.equals("net/minecraft/world/entity/LivingEntity")
                    && call.name.equals(hurt.get(0).name) && call.desc.equals(DESCRIPTOR)) {
                if (found != null) throw new IllegalStateException("Ambiguous player guard call");
                found = call;
            }
        }
        if (found == null) throw new IllegalStateException("Missing native player guard call");
        found.owner = player.name;
        found.name = BRIDGE;
    }
}
