package com.leva.foodhealing.compat.fantasyending;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Run only after CatchActuallyHurt0Event.Pre has returned without cancellation. */
final class UomPulseSite implements Opcodes {
    private static final String HOOK = "com/leva/foodhealing/compat/fantasyending/UomPulse";
    private static AbstractInsnNode code(AbstractInsnNode node) {
        while (node != null && node.getOpcode() < 0) node = node.getNext();
        return node;
    }
    static void apply(ClassNode type) {
        wrapReactions(type);
        var method = type.methods.stream().filter(m -> m.name.equals("actuallyHurt0")
                && m.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;FZ)V")).findFirst().orElseThrow();
        boolean pre = false;
        for (var ins : method.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode call)) continue;
            if (call.owner.endsWith("/CatchActuallyHurt0Event$Pre") && call.name.equals("getAmount"))
                pre = true;
            if (!pre || !call.owner.equals("net/minecraftforge/eventbus/api/IEventBus") || !call.name.equals("post")) continue;
            if (!(code(call.getNext()) instanceof JumpInsnNode jump) || jump.getOpcode() != IFEQ
                    || code(jump.getNext()).getOpcode() != RETURN) continue;
            var resume = new LabelNode();
            var hook = new InsnList();
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new VarInsnNode(ALOAD,1));
            hook.add(new MethodInsnNode(INVOKESTATIC,HOOK,"matches","(Ljava/lang/Object;Lnet/minecraft/world/damagesource/DamageSource;)Z",false));
            hook.add(new JumpInsnNode(IFEQ,resume));
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new VarInsnNode(ALOAD,1));
            hook.add(new VarInsnNode(FLOAD,2));
            hook.add(new MethodInsnNode(INVOKESTATIC,HOOK,"confirmed","(Ljava/lang/Object;Lnet/minecraft/world/damagesource/DamageSource;F)F",false));
            hook.add(new VarInsnNode(FSTORE,2));
            hook.add(new VarInsnNode(FLOAD,2));
            hook.add(new InsnNode(FCONST_0));
            hook.add(new InsnNode(FCMPL));
            hook.add(new JumpInsnNode(IFNE,resume));
            hook.add(new InsnNode(RETURN));
            hook.add(resume);
            method.instructions.insertBefore(code(jump.label),hook);
            return;
        }
        throw new IllegalStateException("Unrecognized UOM pre-event decision");
    }
    private static void wrapReactions(ClassNode type) {
        var outer = type.methods.stream().filter(m -> m.name.equals("actuallyHurt")
                && m.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;FZ)V")).findFirst().orElseThrow();
        int sites = 0;
        for (var ins : outer.instructions.toArray()) {
            if (!(ins instanceof MethodInsnNode call) || !call.owner.equals(type.name) || !call.name.equals("actuallyHurt0")
                    || !call.desc.equals(outer.desc)) continue;
            var resume = new LabelNode();
            var hook = new InsnList();
            hook.add(new VarInsnNode(ALOAD,0)); hook.add(new VarInsnNode(ALOAD,1));
            hook.add(new MethodInsnNode(INVOKESTATIC,HOOK,"blockedCall","(Ljava/lang/Object;Lnet/minecraft/world/damagesource/DamageSource;)Z",false));
            hook.add(new JumpInsnNode(IFEQ,resume)); hook.add(new InsnNode(RETURN)); hook.add(resume);
            outer.instructions.insert(call,hook);
            sites++;
        }
        if (sites != 2) throw new IllegalStateException("Unrecognized UOM reaction branches");
    }
    private UomPulseSite() {}
}
