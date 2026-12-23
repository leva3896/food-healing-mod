package com.leva.foodhealing.compat.hyperlink;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Feed the confirmed native caster and the complete spatial selection to the effect gate. */
final class SkullCandidateSite implements Opcodes {
    static void apply(ClassNode node) {
        var method = node.methods.stream().filter(m -> m.name.equals("onHitEntity") &&
                m.desc.equals("(Lnet/minecraft/world/phys/EntityHitResult;)V")).findFirst().orElseThrow();
        int ownerSlot = -1;
        int matches = 0;
        for (var ins : method.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode call)) continue;
            if (call.name.equals("getOwner") && call.owner.equals(node.name)
                    && call.desc.equals("()Lcom/sakurafuld/hyperdaimc/content/hyper/fumetsu/FumetsuEntity;")) {
                var next = ins.getNext();
                while (next != null && next.getOpcode() < 0) next = next.getNext();
                if (next instanceof VarInsnNode store && store.getOpcode() == ASTORE) ownerSlot = store.var;
            }
            if (ownerSlot >= 0 && call.owner.equals("net/minecraft/server/level/ServerLevel")
                    && call.name.equals("m_6249_") && call.desc.endsWith("Ljava/util/function/Predicate;)Ljava/util/List;")) {
                var hook = new InsnList();
                hook.add(new VarInsnNode(ALOAD, 0));
                hook.add(new VarInsnNode(ALOAD, ownerSlot));
                hook.add(new MethodInsnNode(INVOKESTATIC, "com/leva/foodhealing/guard/ShieldEffectBlock", "skullCandidates",
                        "(Ljava/util/List;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/List;",false));
                method.instructions.insert(call,hook);
                matches++;
            }
        }
        if (matches != 1) throw new IllegalStateException("Unrecognized skull candidate selection");
    }
    private SkullCandidateSite() {}
}
