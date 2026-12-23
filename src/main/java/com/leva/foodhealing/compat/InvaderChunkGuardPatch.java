package com.leva.foodhealing.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;
import org.spongepowered.asm.util.Annotations;

/** Two exact Trial guard calls need the enclosing reason, which its public helper omits. */
final class InvaderChunkGuardPatch {
    private static final String TRIAL = "io.github.kosianodangoo.trialmonolith.mixin.";
    private static final String ENTITY = "Lnet/minecraft/world/entity/Entity;";
    private static final String REASON = "Lnet/minecraft/world/entity/Entity$RemovalReason;";
    private InvaderChunkGuardPatch() { }

    static void apply(ClassNode node, String owner, String suffix) {
        int handlers = 0, calls = 0;
        for (var method : node.methods) {
            var merged = Annotations.getVisible(method, MixinMerged.class);
            if (merged == null || !(TRIAL + owner).equals(Annotations.getValue(merged, "mixin"))
                    || !method.name.endsWith("$" + suffix)) continue;
            handlers++;
            if (!method.desc.equals("(" + REASON + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")
                    || (method.access & Opcodes.ACC_STATIC) != 0)
                throw new IllegalStateException("Unexpected Trial chunk guard descriptor: " + method.name);
            for (var instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC
                        || !call.owner.equals("io/github/kosianodangoo/trialmonolith/common/helper/EntityHelper")
                        || !call.name.equals("cannotBeRemoved") || !call.desc.equals("(" + ENTITY + ")Z")) continue;
                // Preserve the original target operand; append this invocation's reason (local 1).
                method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 1));
                call.owner = "com/leva/foodhealing/compat/InvaderChunkLifecycle";
                call.desc = "(" + ENTITY + REASON + ")Z";
                method.maxStack++;
                calls++;
            }
        }
        if (handlers != 1 || calls != 1)
            throw new IllegalStateException("Trial chunk guard shape changed: " + owner + " handlers=" + handlers + " calls=" + calls);
    }
}
