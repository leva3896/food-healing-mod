package com.leva.foodhealing.compat.feuniform;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Exact artifact and bytecode contracts for the supported native FE shader parser. */
public final class PatchContract {
    private PatchContract() { }
    public static final String FE_HASH = "E32FD4BA2E48FCF2C84F71AA07155C63D6BFA2178BB840899307DA0DA5E5D141";
    public static final String PARENT = "net/minecraft/client/renderer/ShaderInstance";
    public static final String FE = "com/mega/uom/client/render/shader/core/MShaderInstance";
    public static final String CTOR = "(Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V";
    public static final String PARSER = "(Lcom/google/gson/JsonElement;)V";
    public static final String CCL_HASH = "9037FC4BC73E4CEC717501FC362F660F46C2A1AC34674DA2106B4605B3E4D8DB";
    public static final String CC = "codechicken/lib/render/shader/CCShaderInstance";
    public static final String CC_UNIFORM = "codechicken/lib/render/shader/CCUniform";
    public static final String CC_HASH = "4830A99538B2D0C6DAC286FA7FEC70A3C6B2741A02777FD2EBB913132C27CA82";
    public static final String CC_UNIFORM_HASH = "F2708B92B5187EE4950B71DF20E121AE032B0557889A8E7FA21FFEC8F6040565";
    public static final String CC_AT_HASH = "324F08CD54D737CFE347194A1514A56FFDD51CF4014147393C8AE538424F11DF";
    public static final String MODS_FOLDER_PROVIDER = "net.minecraftforge.fml.loading.moddiscovery.ModsFolderLocator";
    private static final String BRIDGE = "com/leva/foodhealing/compat/feuniform/NativeUniformParserBridge";
    private static final String ROUTE = "(L" + PARENT + ";Lcom/google/gson/JsonElement;Lnet/minecraft/server/packs/resources/ResourceProvider;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/VertexFormat;)V";
    private static final int METHOD_FLAGS = Opcodes.ACC_PUBLIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED
            | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE;
    /** Identity of the selected top-level artifact, NOT proof of all active AT providers. */
    public record CclIdentity(String version, String hash, String provider, String scheme,
                              String shaderHash, String uniformHash, String atHash) { }
    public record Profile(String side, String mc, String forge, String fe, String hash, CclIdentity ccl) {
        public Profile(String side, String mc, String forge, String fe, String hash) {
            this(side, mc, forge, fe, hash, null);
        }
    }
    public static boolean supportsForge(String version) {
        return "47.4.0".equals(version) || "47.4.20".equals(version);
    }
    public static boolean acceptsFe(Profile p) {
        return p != null && "CLIENT".equals(p.side()) && "1.20.1".equals(p.mc())
                && supportsForge(p.forge()) && "2.7.20".equals(p.fe()) && FE_HASH.equals(p.hash());
    }
    public static boolean exactCcl(CclIdentity c) {
        return c != null && "4.4.0.516".equals(c.version()) && CCL_HASH.equals(c.hash())
                && MODS_FOLDER_PROVIDER.equals(c.provider()) && "file".equals(c.scheme())
                && CC_HASH.equals(c.shaderHash()) && CC_UNIFORM_HASH.equals(c.uniformHash())
                && CC_AT_HASH.equals(c.atHash());
    }
    public static boolean accepts(Profile p) {
        return acceptsFe(p) && (p.ccl() == null || ("47.4.20".equals(p.forge()) && exactCcl(p.ccl())));
    }
    private static boolean protectedParser(Profile p) {
        require(accepts(p), "unsupported parser profile");
        return p.ccl() != null;
    }
    public static boolean eligible(String type, String resource) {
        return ("com.mega.uom.client.render.shader.cosmic.CosmicShaderInstance".equals(type)
                && ("fantasy_ending:cosmic".equals(resource) || "fantasy_ending:cosmic_2".equals(resource)))
            || ("com.mega.uom.client.render.shader.core.MShaderInstance".equals(type)
                && ("fantasy_ending:hash".equals(resource)
                    || "fantasy_ending:rendertype_light_beacon_beam".equals(resource)
                    || "fantasy_ending:rendertype_cil_particle".equals(resource)));
    }
    public static String hash(Path path) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        try (var in = Files.newInputStream(path)) {
            byte[] b = new byte[65536]; int n;
            while ((n = in.read(b)) >= 0) if (n != 0) d.update(b, 0, n);
        }
        return HexFormat.of().withUpperCase().formatHex(d.digest());
    }
    public static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    /** Stable within preApply/postApply; no frame computation or Minecraft class loading. */
    public static String parserFingerprint(ClassNode n) {
        MethodNode source = method(n, "m_173354_", PARSER);
        MethodNode copy = new MethodNode(Opcodes.ASM9, 0, source.name, source.desc,
                source.signature, source.exceptions.toArray(String[]::new));
        source.accept(copy);
        ClassNode envelope = new ClassNode();
        envelope.version = Opcodes.V17; envelope.access = Opcodes.ACC_PUBLIC;
        envelope.name = PARENT; envelope.superName = "java/lang/Object"; envelope.methods.add(copy);
        ClassWriter writer = new ClassWriter(0); envelope.accept(writer);
        try { return hash(writer.toByteArray()); }
        catch (Exception e) { throw new IllegalStateException("FECP parser fingerprint failure", e); }
    }
    public static MethodNode method(ClassNode n, String name, String descriptor) {
        var matches = n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(descriptor)).toList();
        require(matches.size() == 1, "exact method count " + n.name + "." + name + descriptor + "=" + matches.size());
        return matches.get(0);
    }
    public static void require(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException("FECP contract: " + reason);
    }
    public static void checkParentBefore(ClassNode n) {
        checkParentBefore(n, false);
    }
    public static void checkParentBefore(ClassNode n, Profile p) {
        checkParentBefore(n, protectedParser(p));
    }
    private static void checkParserAccess(ClassNode n, boolean widened) {
        require(PARENT.equals(n.name), "parent owner");
        MethodNode parser = method(n, "m_173354_", PARSER);
        require((parser.access & METHOD_FLAGS) == (widened ? Opcodes.ACC_PROTECTED : Opcodes.ACC_PRIVATE),
                widened ? "exact CCL parser must be protected" : "parent parser must remain private");
    }
    private static void checkParentBefore(ClassNode n, boolean widened) {
        checkParserAccess(n, widened);
        MethodNode ctor = method(n, "<init>", CTOR);
        int call = -1, count = 0, delegate = -1, list = -1, map = -1, getter = -1;
        for (int i = 0; i < ctor.instructions.size(); i++) {
            var x = ctor.instructions.get(i);
            if (x instanceof MethodInsnNode m) {
                if (m.owner.equals("java/lang/Object") && m.name.equals("<init>") && m.desc.equals("()V") && m.getOpcode() == Opcodes.INVOKESPECIAL) delegate = i;
                if (m.owner.equals(PARENT) && m.name.equals("m_173354_") && m.desc.equals(PARSER)) {
                    require(m.getOpcode() == Opcodes.INVOKEVIRTUAL && !m.itf, "constructor parser opcode");
                    count++;call=i;
                }
                if (m.owner.equals(PARENT) && m.name.equals("m_173348_")
                        && m.desc.equals("(Ljava/lang/String;)Lcom/mojang/blaze3d/shaders/Uniform;") && getter < 0) getter=i;
            }
            if (x instanceof FieldInsnNode f && x.getOpcode() == Opcodes.PUTFIELD && f.owner.equals(PARENT)) {
                if (f.name.equals("f_173331_")) list=i;
                if (f.name.equals("f_173333_")) map=i;
            }
        }
        require(count == 1, "exact constructor parser call count=" + count);
        require(delegate >= 0 && delegate < call && list >= 0 && list < call && map >= 0 && map < call,
                "delegate/list/map must initialize before parser: " + delegate + "/" + list + "/" + map + "/" + call);
        require(getter > call, "getter must follow parsing");
    }
    public static void checkBridgeBefore(ClassNode n) {
        require(FE.equals(n.name), "FE bridge owner");
        MethodNode m = method(n, "m_173354_", PARSER);
        require((m.access & Opcodes.ACC_PUBLIC) != 0, "FE parser public");
        for (var x : m.instructions) if (x instanceof FieldInsnNode f)
            require(!f.owner.equals(FE), "FE parser must not access subclass fields");
        require(n.interfaces.stream().noneMatch(s -> s.equals("com/leva/foodhealing/compat/feuniform/NativeUniformParserBridge")), "bridge already present");
    }
    public static void checkParentAfter(ClassNode n) {
        checkParentAfter(n, false);
    }
    public static void checkParentAfter(ClassNode n, Profile p) {
        checkParentAfter(n, protectedParser(p));
    }
    private static void checkParentAfter(ClassNode n, boolean widened) {
        checkParserAccess(n, widened);
        MethodNode ctor = method(n, "<init>", CTOR); int original=0, routed=0;
        for (var x : ctor.instructions) if (x instanceof MethodInsnNode m) {
            if (m.owner.equals(PARENT) && m.name.equals("m_173354_") && m.desc.equals(PARSER)) original++;
            if (m.owner.equals(PARENT) && m.name.contains("fhfe$route")) {
                require(m.desc.equals(ROUTE) && m.getOpcode() == Opcodes.INVOKESPECIAL && !m.itf, "constructor route structure");
                routed++;
            }
        }
        require(original == 0 && routed == 1, "constructor redirect count="+routed+", original="+original);
        var handlers = n.methods.stream().filter(m -> m.name.contains("fhfe$route")).toList();
        require(handlers.size() == 1, "one route handler");
        var handler = handlers.get(0);
        require(handler.desc.equals(ROUTE) && (handler.access & METHOD_FLAGS) == Opcodes.ACC_PRIVATE, "route handler signature/access");
        int routeAt=-1, delegate=-1, list=-1, map=-1, getter=-1;
        for (int i=0;i<ctor.instructions.size();i++) {
            var x=ctor.instructions.get(i);
            if(x instanceof MethodInsnNode m) {
                if(m.owner.equals(PARENT) && m.name.equals(handler.name) && m.desc.equals(ROUTE))routeAt=i;
                if(m.owner.equals("java/lang/Object") && m.name.equals("<init>") && m.desc.equals("()V") && m.getOpcode()==Opcodes.INVOKESPECIAL)delegate=i;
                if(m.owner.equals(PARENT) && m.name.equals("m_173348_") && m.desc.equals("(Ljava/lang/String;)Lcom/mojang/blaze3d/shaders/Uniform;") && getter<0)getter=i;
            }
            if(x instanceof FieldInsnNode f && x.getOpcode()==Opcodes.PUTFIELD && f.owner.equals(PARENT)) {
                if(f.name.equals("f_173331_"))list=i;
                if(f.name.equals("f_173333_"))map=i;
            }
        }
        require(delegate>=0 && delegate<routeAt && list>=0 && list<routeAt && map>=0 && map<routeAt && getter>routeAt,
                "route must retain constructor initialization/getter order");
        int fallback=0, bridge=0;
        for (var x : handler.instructions) if (x instanceof MethodInsnNode m) {
            require(!m.name.contains("fhfe$route"), "recursive route");
            if (m.owner.equals(PARENT) && m.name.equals("m_173354_") && m.desc.equals(PARSER)) {
                require(m.getOpcode() == Opcodes.INVOKEVIRTUAL && !m.itf, "native fallback opcode");
                fallback++;
            }
            if (m.owner.equals(BRIDGE) && m.name.equals("fhfe$parseUniform") && m.desc.equals(PARSER)) {
                require(m.getOpcode() == Opcodes.INVOKEINTERFACE && m.itf, "bridge opcode");
                bridge++;
            }
        }
        require(fallback==1 && bridge==1, "handler fallback/bridge="+fallback+"/"+bridge);
    }
    public static void checkCclClasses(ClassNode shader, ClassNode uniform) {
        require(CC.equals(shader.name) && PARENT.equals(shader.superName), "CC shader owner/super");
        require((method(shader,"m_173354_",PARSER).access & METHOD_FLAGS) == Opcodes.ACC_PROTECTED, "CC override protected");
        require(CC_UNIFORM.equals(uniform.name) && "com/mojang/blaze3d/shaders/Uniform".equals(uniform.superName), "CC uniform owner/super");
    }
    public static void checkBridgeAfter(ClassNode n) {
        require(n.interfaces.contains("com/leva/foodhealing/compat/feuniform/NativeUniformParserBridge"),"bridge interface missing");
        MethodNode m=method(n,"fhfe$parseUniform",PARSER); int calls=0;
        for(var x:m.instructions) if(x instanceof MethodInsnNode i && i.owner.equals(FE) && i.name.equals("m_173354_") && i.desc.equals(PARSER))calls++;
        require(calls==1,"FE public delegate call count="+calls);
    }
}
