package com.leva.foodhealing.compat.hyperlink;
import java.util.*;import java.security.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;
/** Exact Hyperlink Health callback shapes only. No edits to death, removal, healing or AI guards. */
public final class FumetsuShape {
 private static final Set<String> READY=new HashSet<>();
 private static final String LIVING="net/minecraft/world/entity/LivingEntity", DATA="net/minecraft/network/syncher/SynchedEntityData";
 private static final Map<String,String> GUARDS=Map.of(
 "$getHealthNovel","ea59ca7892d303a4257225e9dcc21840effd38f45a654d337f17cf268d3f3624",
 "$setMuteki","520724528baa99f80990db973efbec8080f2b7b2844fb7365945d5cc128c9cf6",
 "$getMuteki","548d152210a691057bcca52074aa4849261dd0eeb80a2bd14adb3e766f09b856");
 private FumetsuShape(){} public static synchronized boolean ready(){return READY.size()==3;}
public static String hash(MethodNode in)throws Exception{var m=new MethodNode(Opcodes.ASM9,in.access,"Guard",in.desc,null,null);in.accept(m);m.name="Guard";m.localVariables=null;m.visibleAnnotations=null;m.invisibleAnnotations=null;m.visibleTypeAnnotations=null;m.invisibleTypeAnnotations=null;for(var i=m.instructions.getFirst();i!=null;){var n=i.getNext();if(i instanceof LineNumberNode||i instanceof FrameNode)m.instructions.remove(i);i=n;}var w=new ClassWriter(0);w.visit(61,1,"FumetsuShape",null,"java/lang/Object",null);m.accept(w);w.visitEnd();return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(w.toByteArray()));}

 public static synchronized void before(ClassNode n) {
  READY.remove(n.name);
  try {
   if(n.name.equals(FumetsuAdapter.TARGET.replace('.','/'))) {
    var methods=n.methods.stream().filter(m->m.name.equals("m_6469_")&&m.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;F)Z")).toList();
    if(methods.size()!=1 || !hash(methods.get(0)).equals(HIT_HASH))throw new IllegalStateException("Unknown Fumetsu hurt shape");
   } else if(!n.name.equals(LIVING) && !n.name.equals(DATA))throw new IllegalStateException("Unexpected Fumetsu bridge target");
  }catch(Exception ex){throw new IllegalStateException("Fumetsu shape rejected: "+n.name,ex);}
 }
 private static final String HIT_HASH="2ac8a7a86cc4fb2126425956101da095fd29c6958e5352256abdaf1c864fbc9a";
 public static synchronized void after(ClassNode n) {
  // Mixin invokes preApply before merging ANY mixin into this target. Hyperlink's injected
  // callbacks therefore become available only at postApply. Validate all before changing one.
  List<String> suffixes=n.name.equals(LIVING)?List.of("$getHealthNovel"):n.name.equals(DATA)?List.of("$setMuteki","$getMuteki"):List.of();
  for(String suffix:suffixes){var list=n.methods.stream().filter(m->m.name.endsWith(suffix)).toList();
   try {String actual=list.size()==1?hash(list.get(0)):"count="+list.size();
    if(!actual.equals(GUARDS.get(suffix)))throw new IllegalStateException("Unknown Hyperlink Health guard "+suffix+" "+actual);
   }catch(java.security.GeneralSecurityException ex){throw new IllegalStateException(ex);}
   catch(Exception ex){throw new IllegalStateException("Health guard inspection failed",ex);}
  }
  int patched=0;
  for(var m:n.methods)for(var suffix:GUARDS.keySet())if(m.name.endsWith(suffix)) {
   int count=0;
   for(var i=m.instructions.getFirst();i!=null;){var next=i.getNext();
    if(i instanceof MethodInsnNode c) {
     boolean write=suffix.equals("$setMuteki") && c.owner.equals("com/sakurafuld/hyperdaimc/content/hyper/muteki/MutekiHandler") && c.name.equals("muteki") && c.desc.equals("(Lnet/minecraft/world/entity/LivingEntity;)Z");
     boolean read=!suffix.equals("$setMuteki") && c.owner.equals("com/sakurafuld/hyperdaimc/api/mixin/ILivingEntityMuteki") && c.name.equals("mutekiLastHealth") && c.desc.equals("()F");
     if(write||read) {
      m.instructions.insertBefore(c,new InsnNode(Opcodes.DUP));
      m.instructions.insert(c,new MethodInsnNode(Opcodes.INVOKESTATIC,"com/leva/foodhealing/compat/hyperlink/FumetsuAdapter",write?"healthProtection":"healthRead",write?"(Ljava/lang/Object;Z)Z":"(Ljava/lang/Object;F)F",false));m.maxStack++;count++;
     }
    } i=next;
   }
   if(count!=1)throw new IllegalStateException("Hyperlink Health guard call count "+count);patched++;
  }
  int expected=n.name.equals(LIVING)?1:n.name.equals(DATA)?2:0;
  if(patched!=expected)throw new IllegalStateException("Hyperlink Health guard patch count "+patched);
  READY.add(n.name);
 }
}
