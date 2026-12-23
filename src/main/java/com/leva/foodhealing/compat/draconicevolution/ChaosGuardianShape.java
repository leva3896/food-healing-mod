package com.leva.foodhealing.compat.draconicevolution;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Set;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Pins the pre-Mixin native method; unrelated methods/debug metadata are not part of this gate. */
public final class ChaosGuardianShape {
    public static final String METHOD = "attackEntityPartFrom";
    public static final String DESC = "(Lcom/brandon3055/draconicevolution/entity/guardian/DraconicGuardianPartEntity;Lnet/minecraft/world/damagesource/DamageSource;F)Z";
    // Raw artifact, Trial BEFORE, No-Sugar, both verified BEFORE compositions,
    // and the exact No-Sugar -> Trial BEFORE -> Trial AFTER shape observed at runtime.
    // Only the post-damage dead-or-dying read is decorated. Keep those hooks intact.
    private static final Set<String> EXPECTED = Set.of(
            "e9544e17971487db63432c57fb882613b00803ca73c8db9d625cf5ed8246fe23",
            "995936118f9d0c76d0b2f2feb28b14c5ee20d5474f3b1e3bf07457fa4c702b04",
            "d77892a36280fe47553ff92b018238181f0fa97585b8e07f5e07c94b0df5e5d4",
            "823aa7e23ce5a80d4f10e084ebe9ee332528aa843b6831c35d6d859aa3f99276",
            "b887a4feb590eb4a823c61663456f0cba91e04e4e76dc2e274dba1d72c980b0d",
            "6b2392a780bb81bb9f1890e92d0f427f64138e77dc74ef211c98e1d5ac21d3a0");
    private static volatile boolean ready;
    private ChaosGuardianShape() { }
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
        } catch (Exception error) { throw new IllegalStateException("Cannot inspect Chaos Guardian cap", error); }
    }

    public static void before(ClassNode node) {
        ready = false;
        String fingerprint = fingerprint(node);
        if (!node.name.equals("com/brandon3055/draconicevolution/entity/guardian/DraconicGuardianEntity")
                || !EXPECTED.contains(fingerprint)) throw new IllegalStateException("Unknown Chaos Guardian damage shape: " + fingerprint);
    }
    public static void after(ClassNode node) {
        int calls = 0;
        for (var method : node.methods) if (method.name.equals(METHOD) && method.desc.equals(DESC))
            for (var i : method.instructions) if (i instanceof MethodInsnNode call
                    && call.owner.equals(node.name) && call.name.contains("foodhealing$chaosCap")) calls++;
        if (calls != 4) throw new IllegalStateException("Chaos Guardian cap injection count " + calls);
        ready = true;
    }
}
