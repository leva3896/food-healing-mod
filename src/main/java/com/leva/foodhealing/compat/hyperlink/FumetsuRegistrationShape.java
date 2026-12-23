package com.leva.foodhealing.compat.hyperlink;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

/** Exact post-guard registration witnesses. Calls native removals once and reads the same collection/key. */
public final class FumetsuRegistrationShape implements Opcodes {
 private static final String HELPER="com/leva/foodhealing/compat/hyperlink/FumetsuRegistrationWitness";
 private record Target(String owner,String method,String hash,String family,int sites){}
 private static final List<Target> TARGETS=List.of(
  new Target("net/minecraft/server/level/ChunkMap","handler$gai000$removeEntityFumetsu$1","e62f370780596542e277b218feb38dcdc585198dc58eb3789d1c53b72379f10a","tracking",1),
  new Target("net/minecraft/server/level/ServerLevel$EntityCallbacks","handler$gbb000$onTickingEndFumetsu","f9de639ee7fd42f6a9254eec2bb325ba1ce70228995ef034bea678bce9db0b51","tick",1),
  new Target("net/minecraft/world/level/entity/EntityLookup","handler$gaj000$remove","e0b99552aa81a0649e189e9f7dfc6877614b1a77add146a9718e9cd1e791e901","lookup",2),
  new Target("net/minecraft/world/level/entity/EntitySection","handler$gal000$removeFumetsu","d79e915f3c1c08d547767af92a29058c8f02165a04c9009d3455449c27c98dc9","section",2),
  new Target("net/minecraft/world/level/entity/PersistentEntitySectionManager$Callback","handler$gap000$onRemoveFumetsu$1","5f42ceea6d812458998c76bed07058ed1b167b2d01e67f8988f752f0953f9d7b","uuid",1));
 private FumetsuRegistrationShape(){}
 /** Read-only getters for fields added by Hyperlink in this same transformation pass. */
 public static void bindRoots(ClassNode node,String mixin){
  if(mixin.endsWith(".FumetsuLookupRootsMixin")){
   if(!node.name.equals("net/minecraft/world/level/entity/EntityLookup"))throw new IllegalStateException("Wrong lookup owner");
   bindRoot(node,"byUuid2","Ljava/util/Map;","foodhealing$terminalUuids");
   bindRoot(node,"byId2","Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;","foodhealing$terminalIds");
  }else if(mixin.endsWith(".FumetsuTrackingRootsMixin")){
   if(!node.name.equals("net/minecraft/server/level/ChunkMap"))throw new IllegalStateException("Wrong tracking owner");
   bindRoot(node,"entityMap2","Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;","foodhealing$terminalTracking");
  }
 }
 private static void bindRoot(ClassNode node,String field,String desc,String getter){
  var fields=node.fields.stream().filter(f->f.name.equals(field)).toList();
  var methods=node.methods.stream().filter(m->m.name.equals(getter)).toList();
  if(fields.size()!=1||!fields.get(0).desc.equals(desc)||(fields.get(0).access&ACC_STATIC)!=0||methods.size()!=1)throw new IllegalStateException("Missing exact native root "+node.name+"."+field);
  MethodNode m=methods.get(0);var ops=new ArrayList<AbstractInsnNode>();for(var i:m.instructions)if(i.getOpcode()>=0)ops.add(i);
  if(!m.desc.equals("()"+desc)||(m.access&ACC_STATIC)!=0||!m.tryCatchBlocks.isEmpty()||ops.size()!=5
   ||!(ops.get(0) instanceof TypeInsnNode t)||t.getOpcode()!=NEW||!t.desc.equals("java/lang/IllegalStateException")||ops.get(1).getOpcode()!=DUP
   ||!(ops.get(2) instanceof LdcInsnNode l)||!"Unbound native root".equals(l.cst)
   ||!(ops.get(3) instanceof MethodInsnNode c)||c.getOpcode()!=INVOKESPECIAL||!c.owner.equals(t.desc)||!c.name.equals("<init>")||!c.desc.equals("(Ljava/lang/String;)V")||ops.get(4).getOpcode()!=ATHROW)throw new IllegalStateException("Unexpected native root getter "+getter);
  m.instructions.clear();m.localVariables=null;
  m.instructions.add(new VarInsnNode(ALOAD,0));m.instructions.add(new FieldInsnNode(GETFIELD,node.name,field,desc));m.instructions.add(new InsnNode(ARETURN));m.maxLocals=1;m.maxStack=1;verify(node,m);
 }
 /** Called only AFTER the exact native terminal operand transform; unknown shapes fail before mutation. */
 public static int applyTarget(ClassNode node) throws Exception {
  List<Target> expected=TARGETS.stream().filter(t->t.owner.equals(node.name)).toList();if(expected.isEmpty())return 0;
  Map<Target,MethodNode> selected=new LinkedHashMap<>();
  for(Target target:expected){List<MethodNode> methods=node.methods.stream().filter(m->matches(m.name,target.method)).toList();
   if(methods.size()!=1||!FumetsuShape.hash(methods.get(0)).equals(target.hash))throw new IllegalStateException("Unknown Fumetsu registration shape: "+node.name+"."+target.method+" actual="+(methods.size()==1?FumetsuShape.hash(methods.get(0)):"count"));
   selected.put(target,methods.get(0));
  }
  List<MethodNode> queries=new ArrayList<>();int total=0;
  for(var entry:selected.entrySet()){
   Target target=entry.getKey();MethodNode method=entry.getValue();int sites=0;
   for(AbstractInsnNode insn:method.instructions.toArray())if(insn instanceof MethodInsnNode call&&call.name.equals("remove")){
    Type[] args=Type.getArgumentTypes(call.desc);if(args.length!=1)throw new IllegalStateException("Unexpected native removal arity");Type key=args[0],ret=Type.getReturnType(call.desc);boolean integer=key.getSort()==Type.INT;
    if(key.getSort()!=Type.OBJECT&&!integer)throw new IllegalStateException("Unexpected key type");
    String kind=target.family.equals("lookup")?(integer?"lookupId":"lookupUuid"):target.family;
    String queryName="foodhealing$registrationQuery$"+target.family+"$"+sites;
    if(node.methods.stream().anyMatch(m->m.name.equals(queryName)))throw new IllegalStateException("Duplicate registry query method");
    String query=target.family.equals("lookup")||target.family.equals("tracking")?"containsKey":"contains",queryDesc="("+key.getDescriptor()+")Z";
    MethodNode q=new MethodNode(ACC_PRIVATE|ACC_STATIC|ACC_SYNTHETIC,queryName,"(Ljava/lang/Object;Ljava/lang/Object;)Z",null,null);
    q.instructions.add(new VarInsnNode(ALOAD,0));q.instructions.add(new TypeInsnNode(CHECKCAST,call.owner));q.instructions.add(new VarInsnNode(ALOAD,1));
    if(integer){q.instructions.add(new TypeInsnNode(CHECKCAST,"java/lang/Integer"));q.instructions.add(new MethodInsnNode(INVOKEVIRTUAL,"java/lang/Integer","intValue","()I",false));}else q.instructions.add(new TypeInsnNode(CHECKCAST,key.getInternalName()));
    q.instructions.add(new MethodInsnNode(call.getOpcode(),call.owner,query,queryDesc,call.itf));q.instructions.add(new InsnNode(IRETURN));q.maxLocals=2;q.maxStack=2;queries.add(q);
    int object=method.maxLocals++,keyLocal=method.maxLocals++,result=method.maxLocals++;
    InsnList before=new InsnList();before.add(new VarInsnNode(integer?ISTORE:ASTORE,keyLocal));before.add(new VarInsnNode(ASTORE,object));before.add(new VarInsnNode(ALOAD,object));before.add(new VarInsnNode(integer?ILOAD:ALOAD,keyLocal));method.instructions.insertBefore(call,before);
    InsnList after=new InsnList();if(ret.getSort()!=Type.VOID)after.add(new VarInsnNode(ret.getSort()==Type.BOOLEAN?ISTORE:ASTORE,result));
    if(target.family.equals("uuid")){after.add(new VarInsnNode(ALOAD,0));after.add(new FieldInsnNode(GETFIELD,node.name,"f_157609_","Lnet/minecraft/world/level/entity/EntityAccess;"));}else after.add(new VarInsnNode(ALOAD,1));
    after.add(new LdcInsnNode(kind));after.add(new VarInsnNode(ALOAD,object));after.add(new VarInsnNode(integer?ILOAD:ALOAD,keyLocal));if(integer)after.add(new MethodInsnNode(INVOKESTATIC,"java/lang/Integer","valueOf","(I)Ljava/lang/Integer;",false));
    after.add(new LdcInsnNode(new Handle(H_INVOKESTATIC,node.name,queryName,q.desc,false)));after.add(new VarInsnNode(ALOAD,object));after.add(new VarInsnNode(integer?ILOAD:ALOAD,keyLocal));after.add(new MethodInsnNode(call.getOpcode(),call.owner,query,queryDesc,call.itf));
    after.add(new MethodInsnNode(INVOKESTATIC,HELPER,"observed","(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/invoke/MethodHandle;Z)V",false));
    if(ret.getSort()!=Type.VOID)after.add(new VarInsnNode(ret.getSort()==Type.BOOLEAN?ILOAD:ALOAD,result));method.instructions.insert(call,after);method.maxStack+=8;sites++;total++;
   }
   if(sites!=target.sites)throw new IllegalStateException("Unexpected exact registry remove count");verify(node,method);
  }
  for(MethodNode query:queries){verify(node,query);node.methods.add(query);}return total;
 }
 private static boolean matches(String actual,String frozen){int a=frozen.indexOf('$'),b=a<0?-1:frozen.indexOf('$',a+1);return actual.equals(frozen)||(b>0&&(frozen.startsWith("handler$")||frozen.startsWith("redirect$"))&&actual.endsWith(frozen.substring(b)));}
 private static void verify(ClassNode node,MethodNode method){try{new Analyzer<BasicValue>(new BasicVerifier()).analyze(node.name,method);}catch(AnalyzerException ex){throw new IllegalStateException("Invalid registry witness bytecode",ex);}}
}
