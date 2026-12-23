package com.leva.foodhealing.compat.twilightforest;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Set;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Pins the pre-Mixin native method; unrelated methods/debug metadata are not part of this gate. */
public final class LichShape {
    public static final String METHOD = "m_6469_";
    public static final String DESC = "(Lnet/minecraft/world/damagesource/DamageSource;F)Z";
    private static final Set<String> EXPECTED = Set.of("1a8084b471003657bfbda2094c87f18171d0536ca622204ae6215b6ebad5b389");
    private static volatile boolean ready;
    private LichShape() { }
    public static boolean ready() { return ready; }

    public static String fingerprint(ClassNode node) {
        try {
            var matches = node.methods.stream().filter(m -> m.name.equals(METHOD) && m.desc.equals(DESC)).toList();
            if (matches.size() != 1) return "missing-or-ambiguous";
            var method = new MethodNode(Opcodes.ASM9, matches.get(0).access, METHOD, DESC, null, null);
            matches.get(0).accept(method);
            method.localVariables = null;
            for (var i = method.instructions.getFirst(); i != null;) {
                var next = i.getNext();
                if (i instanceof LineNumberNode || i instanceof FrameNode) method.instructions.remove(i);
                i = next;
            }
            var writer = new ClassWriter(0);
            writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "CapShape", null, "java/lang/Object", null);
            method.accept(writer); writer.visitEnd();
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(writer.toByteArray()));
        } catch (Exception error) { throw new IllegalStateException("Cannot inspect Lich shield", error); }
    }

    public static void before(ClassNode node) {
        ready = false;
        String fingerprint = fingerprint(node);
        if (!node.name.equals("twilightforest/entity/boss/Lich")
                || !EXPECTED.contains(fingerprint)) throw new IllegalStateException("Unknown Lich damage shape: " + fingerprint);
    }
    public static void after(ClassNode node) {
        int calls = 0;
        for (var method : node.methods) if (method.name.equals(METHOD) && method.desc.equals(DESC))
            for (var i : method.instructions) if (i instanceof MethodInsnNode call
                    && call.owner.equals(node.name) && call.name.contains("foodhealing$lichShield")) calls++;
        if (calls != 1) throw new IllegalStateException("Lich shield injection count " + calls);
        ready = true;
    }
}
