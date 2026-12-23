package com.leva.foodhealing.compat.fantasyending;

import java.util.*;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/**
 * Exact audited methods only; artifact/version gates remain separate.
 * Sponge preApply sees the original Health window; postApply sees real Hyper
 * injection before MixinExtras wraps the selected vanilla operation.
 */
public final class UomLoadShape implements Opcodes {
    static final String UOM="com/mega/uom/common/entity/boss/uom/UomWither";
    static final String LIVING="net/minecraft/world/entity/LivingEntity";
    static final String TAG="net/minecraft/nbt/CompoundTag";
    static final String NBT="(L"+TAG+";)V";
    static final String HYPER="com.sakurafuld.hyperdaimc.mixin.muteki.LivingEntityMixin";
    static final String HANDLER_DESC="(L"+TAG+";Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V";
    static final String NATIVE_LOAD="6de4afa52b3596595249e6e1ddf8d2a2d7a77e726d247e6a8d10377db2cb99c9";
    static final String VANILLA_WINDOW="7ea1f0752b56d930fd5aa7a8bcee2873c330f0919d6b3e9f9ceb3f9d8b8915ef";
    static final String HYPER_WINDOW="6af1ea402c1023de914507e6841b1c068fd83f5455b0982164e249ba5df0cbd9";
    static final String HYPER_HANDLER="4061298934ef2421f6c3b90d2b7b6ed1d2ed4a3ae08083580445780904ae4886";
    static final String HYPER_FORCE="0b7731aa7e53e75c22822bbd314ca1f6f2d5c6c969dce3f5adf8960b3a2dea6a";
    private static volatile boolean uomReady,livingBefore,livingReady;
    private UomLoadShape() { }
    public static boolean ready(){return uomReady&&livingBefore&&livingReady&&UomBridgeShape.ready();}
    public static void observeUom(ClassNode node){uomReady=acceptsUom(node);}
    public static void observeLivingBefore(ClassNode node){livingBefore=acceptsLiving(node,false);livingReady=false;}
    public static void observeLiving(ClassNode node,boolean hyperPresent){livingReady=acceptsLiving(node,hyperPresent);}
    public static boolean acceptsUom(ClassNode node){
        try{
            if(!UOM.equals(node.name))return false;
            MethodNode load=one(node,"m_7378_",NBT);
            return (load.access&ACC_STATIC)==0&&(load.access&ACC_PUBLIC)!=0
                    &&NATIVE_LOAD.equals(UomBridgeShape.fingerprint(node,List.of("m_7378_")));
        }catch(RuntimeException invalid){return false;}
    }
    public static boolean acceptsLiving(ClassNode node,boolean hyperPresent){
        try{
            if(!LIVING.equals(node.name))return false;
            MethodNode load=one(node,"m_7378_",NBT);
            if((load.access&ACC_STATIC)!=0)return false;
            List<MethodNode> handlers=hyperHandlers(node);
            if(!hyperPresent){
                if(!handlers.isEmpty())return false;
                return VANILLA_WINDOW.equals(windowFingerprint(node,null));
            }
            if(handlers.size()!=1)return false;
            MethodNode handler=handlers.get(0);
            if(!HANDLER_DESC.equals(handler.desc)||(handler.access&ACC_STATIC)!=0||(handler.access&ACC_PRIVATE)==0)return false;
            AnnotationNode merged=annotation(handler,"Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
            if(merged==null||!HYPER.equals(value(merged,"mixin"))||!Integer.valueOf(Integer.MAX_VALUE).equals(value(merged,"priority")))return false;
            MethodNode force=one(node,"mutekiForce","(Z)V");
            if((force.access&ACC_STATIC)!=0)return false;
            return HYPER_HANDLER.equals(namedFingerprint(node,handler,"readAdditionalSaveDataMuteki"))
                    &&HYPER_FORCE.equals(UomBridgeShape.fingerprint(node,List.of("mutekiForce")))
                    &&HYPER_WINDOW.equals(windowFingerprint(node,handler.name));
        }catch(RuntimeException invalid){return false;}
    }
    private static MethodNode one(ClassNode node,String name,String desc){
        List<MethodNode> found=node.methods.stream().filter(m->m.name.equals(name)&&m.desc.equals(desc)).toList();
        if(found.size()!=1)throw new IllegalArgumentException("non-unique method");return found.get(0);
    }
    private static List<MethodNode> hyperHandlers(ClassNode node){
        return node.methods.stream().filter(m->{
            AnnotationNode a=annotation(m,"Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
            return a!=null&&HYPER.equals(value(a,"mixin"))&&m.name.endsWith("$readAdditionalSaveDataMuteki");
        }).toList();
    }
    private static AnnotationNode annotation(MethodNode m,String descriptor){
        if(m.visibleAnnotations==null)return null;
        var found=m.visibleAnnotations.stream().filter(a->a.desc.equals(descriptor)).toList();
        return found.size()==1?found.get(0):null;
    }
    private static Object value(AnnotationNode a,String key){
        if(a.values!=null)for(int i=0;i<a.values.size();i+=2)if(key.equals(a.values.get(i)))return a.values.get(i+1);return null;
    }
    private static String namedFingerprint(ClassNode owner,MethodNode source,String name){
        ClassNode n=new ClassNode();n.name=owner.name;MethodNode copy=new MethodNode();source.accept(copy);copy.name=name;n.methods.add(copy);
        return UomBridgeShape.fingerprint(n,List.of(name));
    }
    private static AbstractInsnNode back(AbstractInsnNode n,int count){
        while(count>0){n=n.getPrevious();if(n==null)throw new IllegalArgumentException("missing prefix");if(n.getOpcode()>=0)count--;}return n;
    }
    private static AbstractInsnNode next(AbstractInsnNode n){
        do{n=n.getNext();if(n==null)throw new IllegalArgumentException("missing successor");}while(n.getOpcode()<0);return n;
    }
    static String windowFingerprint(ClassNode owner,String canonicalHandler){
        MethodNode source=one(owner,"m_7378_",NBT);MethodInsnNode contains=null;
        for(var n:source.instructions)if(n instanceof MethodInsnNode q&&q.owner.equals(TAG)&&q.name.equals("m_128425_")
                &&q.desc.equals("(Ljava/lang/String;I)Z")&&back(n,1) instanceof IntInsnNode t&&t.operand==99
                &&back(n,2) instanceof LdcInsnNode k&&"Health".equals(k.cst)){
            if(contains!=null)throw new IllegalArgumentException("duplicate Health condition");contains=q;
        }
        if(contains==null||!(next(contains) instanceof JumpInsnNode jump)||jump.getOpcode()!=IFEQ)throw new IllegalArgumentException("unknown Health condition");
        LabelNode stop=((JumpInsnNode)next(contains)).label;AbstractInsnNode start=back(contains,3);
        Set<AbstractInsnNode> window=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var n=start;n!=stop;n=n.getNext()){if(n==null)throw new IllegalArgumentException("non-forward Health exit");window.add(n);}
        // An exception handler covering the selected write is not present in either audited window.
        if(source.tryCatchBlocks!=null)for(var t:source.tryCatchBlocks){
            for(AbstractInsnNode n=t.start;n!=t.end;n=n.getNext()){if(n==null)throw new IllegalArgumentException("invalid handler");if(window.contains(n))throw new IllegalArgumentException("Health window handler");}
        }
        Map<LabelNode,LabelNode> labels=new IdentityHashMap<>();
        for(var n:source.instructions)if(n instanceof LabelNode l)labels.put(l,new LabelNode());
        ClassNode slice=new ClassNode();slice.name=LIVING;MethodNode out=new MethodNode(ACC_PUBLIC,"m_7378_",NBT,null,null);slice.methods.add(out);
        for(var n=start;n!=stop;n=n.getNext()){
            AbstractInsnNode copy=n.clone(labels);
            if(copy instanceof MethodInsnNode q&&canonicalHandler!=null&&q.owner.equals(LIVING)&&q.name.equals(canonicalHandler)&&q.desc.equals(HANDLER_DESC))q.name="readAdditionalSaveDataMuteki";
            out.instructions.add(copy);
        }
        out.instructions.add(labels.get(stop));out.instructions.add(new InsnNode(RETURN));
        return UomBridgeShape.fingerprint(slice,List.of("m_7378_"));
    }
}
