package com.leva.foodhealing.compat;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.*;
/** Atomic binding of the native predicate copy to each query's existing projectile argument. */
public final class TaczInvaderCandidatePatch {
 private static final String UTIL="com/tacz/guns/util/EntityUtil", ENTITY="net/minecraft/world/entity/Entity", PROJECTILE="net/minecraft/world/entity/projectile/Projectile";
 private static final String PARAMS="(L"+PROJECTILE+";Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)", TEST="foodhealing$invaderCandidate", TEST_DESC="(L"+PROJECTILE+";L"+ENTITY+";)Z";
 private TaczInvaderCandidatePatch() { }
 public static boolean apply(ClassNode n){
  if(!n.name.equals(UTIL)||n.methods.stream().anyMatch(m->m.name.equals(TEST)))return false;
  var lambdas=n.methods.stream().filter(m->m.name.equals("lambda$static$0")&&m.desc.equals("(L"+ENTITY+";)Z")&&(m.access&Opcodes.ACC_STATIC)!=0).toList();
  if(lambdas.size()!=1||n.methods.stream().filter(m->m.name.equals("lambda$static$0")).count()!=1)return false;var lambda=lambdas.get(0);if(!lambda.tryCatchBlocks.isEmpty())return false;
  var ops=new ArrayList<AbstractInsnNode>();for(var i:lambda.instructions)if(i.getOpcode()>=0)ops.add(i);
  int[] shape={Opcodes.ALOAD,Opcodes.IFNULL,Opcodes.ALOAD,Opcodes.INVOKEVIRTUAL,Opcodes.IFEQ,Opcodes.ALOAD,Opcodes.INVOKEVIRTUAL,Opcodes.IFNE,Opcodes.ICONST_1,Opcodes.GOTO,Opcodes.ICONST_0,Opcodes.IRETURN};
  if(ops.size()!=shape.length)return false;
  for(int i=0;i<shape.length;i++)if(ops.get(i).getOpcode()!=shape[i])return false;
  for(var i:ops)if(i instanceof VarInsnNode v&&v.var!=0)return false;
  if(!call(ops.get(3),ENTITY,"m_6087_","()Z")||!call(ops.get(6),ENTITY,"m_5833_","()Z"))return false;
  if(((JumpInsnNode)ops.get(1)).label!=((JumpInsnNode)ops.get(4)).label||((JumpInsnNode)ops.get(1)).label!=((JumpInsnNode)ops.get(7)).label)return false;
  for(int i:new int[]{1,4,7})if(nextOpcode(((JumpInsnNode)ops.get(i)).label)!=ops.get(10))return false;
  if(nextOpcode(((JumpInsnNode)ops.get(9)).label)!=ops.get(11))return false;
  var fields=n.fields.stream().filter(f->f.name.equals("PROJECTILE_TARGETS")&&f.desc.equals("Ljava/util/function/Predicate;")&&f.access==(Opcodes.ACC_PRIVATE|Opcodes.ACC_STATIC|Opcodes.ACC_FINAL)).toList();if(fields.size()!=1||n.fields.stream().filter(f->f.name.equals("PROJECTILE_TARGETS")).count()!=1)return false;
  var anchors=new LinkedHashMap<MethodNode,FieldInsnNode>();int totalReads=0,totalWrites=0;
  for(var m:n.methods){
   for(var i:m.instructions)if(i instanceof FieldInsnNode f&&f.owner.equals(UTIL)&&f.name.equals("PROJECTILE_TARGETS")){
    if(!f.desc.equals("Ljava/util/function/Predicate;"))return false;
    if(f.getOpcode()==Opcodes.GETSTATIC)totalReads++;
    else if(f.getOpcode()==Opcodes.PUTSTATIC&&m.name.equals("<clinit>"))totalWrites++;else return false;
   }
  }
  for(String name:List.of("findEntityOnPath","findEntitiesOnPath")){
   String desc=PARAMS+(name.equals("findEntityOnPath")?"Lcom/tacz/guns/entity/EntityKineticBullet$EntityResult;":"Ljava/util/List;");
   var methods=n.methods.stream().filter(m->m.name.equals(name)&&m.desc.equals(desc)&&(m.access&Opcodes.ACC_STATIC)!=0).toList();if(methods.size()!=1||n.methods.stream().filter(m->m.name.equals(name)).count()!=1)return false;
   var m=methods.get(0);var reads=new ArrayList<FieldInsnNode>();for(var i:m.instructions)if(i instanceof FieldInsnNode f&&f.owner.equals(UTIL)&&f.name.equals("PROJECTILE_TARGETS")&&f.desc.equals("Ljava/util/function/Predicate;")&&f.getOpcode()==Opcodes.GETSTATIC)reads.add(f);
   if(reads.size()!=1)return false;var read=reads.get(0);var next=read.getNext();while(next!=null&&next.getOpcode()<0)next=next.getNext();
   if(!call(next,"net/minecraft/world/level/Level","m_6249_","(L"+ENTITY+";Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))return false;
   int queries=0;for(var i:m.instructions){
    if(call(i,"net/minecraft/world/level/Level","m_6249_","(L"+ENTITY+";Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))queries++;
    if(i instanceof VarInsnNode v&&v.var==0&&v.getOpcode()!=Opcodes.ALOAD)return false;
    if(i instanceof IincInsnNode v&&v.var==0)return false;
   }
   if(queries!=1)return false;
   anchors.put(m,read);
  }
  if(totalReads!=2||totalWrites!=1)return false;
  // All shape checks complete before mutation. The original method and static field stay unchanged.
  var bound=new MethodNode(Opcodes.ACC_PRIVATE|Opcodes.ACC_STATIC|Opcodes.ACC_SYNTHETIC,TEST,TEST_DESC,null,null);
  lambda.accept(bound);bound.name=TEST;bound.desc=TEST_DESC;bound.signature=null;bound.maxLocals++;bound.maxStack+=2;
  for(var i:bound.instructions.toArray()){
   if(i instanceof VarInsnNode v)v.var++;
   if(i instanceof IincInsnNode v)v.var++;
   if(i instanceof FrameNode f&&(f.type==Opcodes.F_NEW||f.type==Opcodes.F_FULL))f.local.add(0,PROJECTILE);
   if(call(i,ENTITY,"m_6087_","()Z")){
    var extra=new InsnList();extra.add(new VarInsnNode(Opcodes.ALOAD,0));extra.add(new VarInsnNode(Opcodes.ALOAD,1));extra.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"com/leva/foodhealing/compat/InvaderProjectileAccess","pickable","(ZL"+PROJECTILE+";L"+ENTITY+";)Z",false));bound.instructions.insert(i,extra);
   }
  }
  if(bound.localVariables!=null)for(var v:bound.localVariables)v.index++;
  n.methods.add(bound);
  var bsm=new Handle(Opcodes.H_INVOKESTATIC,"java/lang/invoke/LambdaMetafactory","metafactory","(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",false);
  for(var e:anchors.entrySet()){
   var m=e.getKey();var f=e.getValue();m.instructions.insertBefore(f,new VarInsnNode(Opcodes.ALOAD,0));
   m.instructions.set(f,new InvokeDynamicInsnNode("test","(L"+PROJECTILE+";)Ljava/util/function/Predicate;",bsm,Type.getType("(Ljava/lang/Object;)Z"),new Handle(Opcodes.H_INVOKESTATIC,UTIL,TEST,TEST_DESC,false),Type.getType("(L"+ENTITY+";)Z")));
   m.maxStack++;
  }
  return true;
 }
 private static AbstractInsnNode nextOpcode(AbstractInsnNode i){while(i!=null&&i.getOpcode()<0)i=i.getNext();return i;}
 private static boolean call(AbstractInsnNode i,String owner,String name,String desc){return i instanceof MethodInsnNode c&&c.getOpcode()==Opcodes.INVOKEVIRTUAL&&!c.itf&&c.owner.equals(owner)&&c.name.equals(name)&&c.desc.equals(desc);}
}
