package com.leva.foodhealing.compat.draconicevolution;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Only the native secondary-charge HP-writing branch, after obstruction checks. */
final class ChargedLaserSite implements Opcodes {
    private ChargedLaserSite() {}
    private static AbstractInsnNode instruction(AbstractInsnNode n) {
        while (n != null && n.getOpcode() < 0) n = n.getNext();
        return n;
    }
    static void apply(ClassNode type) {
        var method = type.methods.stream().filter(m -> m.name.equals("serverTick") && m.desc.equals("()V")).findFirst().orElseThrow();
        for (var insn : method.instructions.toArray()) {
            if (!(insn instanceof MethodInsnNode call) || !call.name.equals("getSecondaryCharge")) continue;
            var one = instruction(call.getNext());
            if (one == null || one.getOpcode() != FCONST_1) continue;
            var cmp = instruction(one.getNext());
            if (cmp == null || cmp.getOpcode() != FCMPL) continue;
            var branch = instruction(cmp.getNext());
            if (!(branch instanceof JumpInsnNode j) || j.getOpcode() != IFLT) continue;
            LabelNode tail = null;
            boolean track = false, write = false, die = false;
            for (var n = j.getNext(); n != null && n != j.label; n = n.getNext()) {
                if (n instanceof MethodInsnNode m) {
                    track |= m.name.equals("m_289194_"); write |= m.name.equals("m_21153_"); die |= m.name.equals("m_6667_");
                }
                if (n instanceof JumpInsnNode jump && jump.getOpcode() == GOTO) tail = jump.label;
            }
            if (!track || !write || !die || tail == null) continue;
            var hook = new InsnList();
            String player = "net/minecraft/world/entity/player/Player", damage = "net/minecraft/world/damagesource/DamageSource";
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new FieldInsnNode(GETFIELD,type.name,"attackTarget","L"+player+";"));
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new FieldInsnNode(GETFIELD,type.name,"damage","L"+damage+";"));
            hook.add(new VarInsnNode(FLOAD,9));
            hook.add(new MethodInsnNode(INVOKESTATIC,"com/leva/foodhealing/guard/AdvancedDefense","chargedLaser","(L"+player+";L"+damage+";F)F",false));
            hook.add(new VarInsnNode(FSTORE,9));
            hook.add(new VarInsnNode(FLOAD,9));
            hook.add(new InsnNode(FCONST_0));
            hook.add(new InsnNode(FCMPL));
            hook.add(new JumpInsnNode(IFEQ,tail));
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new FieldInsnNode(GETFIELD,type.name,"attackTarget","L"+player+";"));
            hook.add(new MethodInsnNode(INVOKEVIRTUAL,player,"m_21223_","()F",false));
            hook.add(new VarInsnNode(FSTORE,10));
            method.instructions.insert(j,hook);
            return;
        }
        throw new IllegalStateException("Unsupported charged guardian laser contact");
    }
}
