package com.leva.foodhealing.compat.turrets;

import java.security.MessageDigest;
import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Exact native callsite fingerprints, before any FHR injection. */
public final class TurretShape {
    private TurretShape() { }
    public static String fingerprint(MethodNode source) {
        try {
            MethodNode m=new MethodNode(Opcodes.ASM9,source.access,source.name,source.desc,null,null);
            source.accept(m);m.localVariables=null;
            for(var i=m.instructions.getFirst();i!=null;){var next=i.getNext();if(i instanceof FrameNode||i instanceof LineNumberNode)m.instructions.remove(i);i=next;}
            ClassWriter w=new ClassWriter(0);w.visit(61,1,"TurretShape",null,"java/lang/Object",null);m.accept(w);w.visitEnd();
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(w.toByteArray()));
        }catch(Exception e){throw new IllegalStateException("Cannot inspect turret callsite",e);}
    }
    public static void before(ClassNode node,String mixin) {
        Map<String,String> expected=expected(mixin);
        for(var e:expected.entrySet()){
            var matches=node.methods.stream().filter(m->(m.name+m.desc).equals(e.getKey())).toList();
            String actual=matches.size()==1?fingerprint(matches.get(0)):"missing-or-ambiguous";
            // Observed production Trial BEFORE/AFTER + No-Sugar AFTER decoration.
            // The complete method fingerprint retains all three native external calls.
            boolean runtimeSpawn=mixin.endsWith("TurretBulletSpawnMixin")
                    && actual.equals("127ca5682af97d1d7fed9c672ff6ea45a0c3ff26cdf0d43a5ce69251c8d47ff8");
            if(!actual.equals(e.getValue()) && !runtimeSpawn)throw new IllegalStateException("Unknown turret shape "+node.name+" "+e.getKey()+" "+actual);
        }
    }
    private static Map<String,String> expected(String mixin) {
        if(mixin.endsWith("TurretBulletSpawnMixin"))return Map.of("lambda$shootOnce$2(ZLcom/tacz/guns/resource/pojo/data/gun/GunData;ILcom/tacz/guns/resource/pojo/data/gun/BulletData;Lcom/tacz/guns/api/entity/IGunOperator;FFFIZ)Z","d9b291d9ea8e5cc84a8e5b97d917ad7f56836a933af9cc8e543daa4b4cc6fdb6");
        if(mixin.endsWith("TurretBulletHitMixin"))return Map.of("tacAttackEntity(Lcom/tacz/guns/entity/EntityKineticBullet$MaybeMultipartEntity;FLorg/apache/commons/lang3/tuple/Pair;)V","8d434b35778e0fe8c22d0c2c4c7545068571ca439c9408ae6ac4e148e23e5ae2");
        if(mixin.endsWith("TurretAccessMixin"))return Map.of("isSentry()Z","d5fd2e501ae0d4815a998dabdc7d9dccd624176e8b66fa6559cb2e261ec5c852",
                "hasInfiniteAmmo()Z","f3c4b35889f158d90decf710abb63a376b417d0653d57ab6a100bf869a5c223c",
                "usesMagazine()Z","98dfe0e8bd4c341c5af91846f52be17c84929d2680603877d3462c3f5b636136",
                "getGunStack()Lnet/minecraft/world/item/ItemStack;","abee80e518181868190ea5f8bb1b4d9c594dafc4305fd44aa117bc72961cca44");
        throw new IllegalStateException("Unknown turret Mixin "+mixin);
    }
    public static void after(ClassNode node,String mixin) {
        String suffix=mixin.endsWith("TurretBulletSpawnMixin")?"foodhealing$nativeTurretShot":mixin.endsWith("TurretBulletHitMixin")?"foodhealing$turretHit":null;
        if(suffix==null)return;
        int n=0;for(var m:node.methods)for(var i:m.instructions)if(i instanceof MethodInsnNode c&&c.owner.equals(node.name)&&c.name.contains(suffix))n++;
        if(n!=(suffix.endsWith("Shot")?1:2))throw new IllegalStateException("Turret injection cardinality "+suffix+"="+n);
    }
}
