package com.leva.foodhealing.compat.fantasyending;

import org.objectweb.asm.tree.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Exact known HP method bodies only. Unknown transformed bodies disable additions. */
public final class UomBridgeShape {
    // Exact Trial Monolith 1.4.9 BEFORE-stage bodies; full exported bodies alone
    // do not represent the ClassNode seen by the Mixin preApply callback.
    private static final Set<String> UOM = Set.of("47d0cbc2d6cf926407d748bb7e64cadc6592946e5e7813fd382797acfbd9b80d", "4ab8fb607f44f952c6dc1c7cfbad2e89351761fc78deba58521b40bde2bd1ea2", "6fc0ce50758d506e1a923f77cdc5a15573729c3f322bc524037f6478583a8439", "a6fbb10d386ec3d83615a08c290dcf1a56563b245e05ad420c307507f9aaa4dd");
    // R06 runtime preApply, reproduced by actual No-Sugar then Trial BEFORE/AFTER.
    // Only the discarded getHealth read is decorated; raw subtraction/cap/write are unchanged.
    private static final Set<String> DATA = Set.of("cb8cddb1758e6d89cbeeb14e311eb468bc98ae0e42bae8ebe2835635a8a13e29", "0774799634eb2bfa81759ec2c4434e775adb8ace949b19325a172b9686612c29", "b79063130ea0a813bf0c9c91cd17747570769115f5b73b0bd61b5e8abdf2ec92", "14c55158643054dba0654dfb9b72cd52a3c8b03bf56f855f2a490a1abb505015");
    private static volatile boolean uomReady, dataReady;
    private UomBridgeShape() { }
    public static boolean ready() { return uomReady && dataReady; }
    public static boolean accepts(ClassNode node) {
        if (node.name.equals("com/mega/uom/common/entity/boss/uom/UomWither")) return UOM.contains(fingerprint(node, false));
        if (node.name.equals("com/mega/uom/common/entity/boss/uom/UomWither$UomEntityData")) return DATA.contains(fingerprint(node, true));
        return false;
    }
    public static void observe(ClassNode node) {
        if (node.name.equals("com/mega/uom/common/entity/boss/uom/UomWither")) uomReady=UOM.contains(fingerprint(node,false));
        else if (node.name.equals("com/mega/uom/common/entity/boss/uom/UomWither$UomEntityData")) dataReady=DATA.contains(fingerprint(node,true));
    }
    public static String fingerprint(ClassNode node,boolean data) {
        return fingerprint(node,data?List.of("m_276349_"):List.of("actuallyHurt0","m_21223_","m_21153_","getMaxDamagePertick","acceptDamage"));
    }
    static String fingerprint(ClassNode node,List<String> methods) {
        try {
            StringBuilder text=new StringBuilder(node.name);
            for(String name:methods) {
                List<MethodNode> matches=node.methods.stream().filter(m->m.name.equals(name)).toList();
                if(matches.size()!=1)return "unsupported";
                MethodNode m=matches.get(0);text.append('|').append(m.name).append(m.desc);
                Map<LabelNode,Integer> labels=new IdentityHashMap<>();int index=0;
                for(var i:m.instructions)if(i.getOpcode()>=0)index++;else if(i instanceof LabelNode l)labels.put(l,index);
                for(var i:m.instructions) {
                    if(i.getOpcode()<0)continue;text.append(';').append(i.getOpcode());
                    if(i instanceof VarInsnNode v)text.append(':').append(v.var);
                    else if(i instanceof IntInsnNode v)text.append(':').append(v.operand);
                    else if(i instanceof LdcInsnNode v)text.append(':').append(v.cst);
                    else if(i instanceof JumpInsnNode v)text.append(':').append(labels.get(v.label));
                    else if(i instanceof FieldInsnNode v)text.append(':').append(v.owner).append('.').append(v.name).append(v.desc);
                    else if(i instanceof MethodInsnNode v)text.append(':').append(v.owner).append('.').append(v.name).append(v.desc).append(':').append(v.itf);
                    else if(i instanceof TypeInsnNode v)text.append(':').append(v.desc);
                    else if(i instanceof IincInsnNode v)text.append(':').append(v.var).append(':').append(v.incr);
                    else if(i instanceof InvokeDynamicInsnNode v)text.append(':').append(v.name).append(v.desc).append(':').append(v.bsm).append(':').append(Arrays.deepToString(v.bsmArgs));
                    else if(i instanceof TableSwitchInsnNode || i instanceof LookupSwitchInsnNode || i instanceof MultiANewArrayInsnNode)return "unsupported";
                }
                if(m.tryCatchBlocks!=null)for(var c:m.tryCatchBlocks)text.append("!catch:").append(labels.get(c.start)).append(':').append(labels.get(c.end)).append(':').append(labels.get(c.handler)).append(':').append(c.type);
            }
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        } catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
