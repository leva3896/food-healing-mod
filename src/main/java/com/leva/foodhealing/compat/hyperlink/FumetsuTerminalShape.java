package com.leva.foodhealing.compat.hyperlink;
import java.util.*;import org.objectweb.asm.*;import org.objectweb.asm.tree.*;import org.objectweb.asm.tree.analysis.*;
/** Exact known native terminal shapes. No resource/filesystem lookup or unknown-shape fallback. */
public final class FumetsuTerminalShape implements Opcodes {
 private FumetsuTerminalShape(){}
 private static final String HELPER="com/leva/foodhealing/compat/hyperlink/FumetsuTerminalBridge";
 private record Guard(String name,String desc,String hash){}
 private static final Map<String,List<Guard>> EXPECTED=Map.ofEntries(
  Map.entry("com/sakurafuld/hyperdaimc/content/hyper/fumetsu/FumetsuEntity",List.of(new Guard("m_6667_","(Lnet/minecraft/world/damagesource/DamageSource;)V","d3d70332ad943c650f175a579addf0fa2cf0aec646bc5bf3e295f009eaad45fb"),new Guard("m_6153_","()V","7e1180a7fa313e2e9a52db29b05a55ed230c4b6b30a63d2bf65b4e4264cbe83a"),new Guard("fumetsuTick","()V","71edb877d044566b4afccca2d9f55b659a62b837675910c9ad16374341b98aaa"),new Guard("onRemovedFromWorld","()V","de77bc15429538274a8d8cb1bc7a723a538b963f4645cd8df58923b164b1bf98"))),
  Map.entry("net/minecraft/world/entity/LivingEntity",List.of(new Guard("handler$gbg000$dieMuteki$LivingEntity","(Lnet/minecraft/world/damagesource/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","779f61d8b56e782ac90223addd2ed8a2a4a7f4a01a2c75b7a8825edfd6a0b29c"),new Guard("handler$gbn000$getHealthNovel","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","27806190d4b448c0e097f32db7b4dba0b73c6d5085524ff41671ede0927673c6"),new Guard("handler$gbn000$isDeadOrDyingNovel","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","daf40df1f1a9bb15003dacbaf84da07636ec3be45ebb5dcd6b80ce9b814a29ce"),new Guard("handler$gbn000$isAliveNovel","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","a12d0e549eba8cb8485b74298cabe51cadcf954df518a5074ad29da3cd1f06f5"),new Guard("m_6667_","(Lnet/minecraft/world/damagesource/DamageSource;)V","49a8143f588cbcb9b5474f6a55a5da118257137729bddefd86cfbeb821273533"))),
  Map.entry("net/minecraft/world/entity/Entity",List.of(new Guard("handler$gak000$setRemovedFumetsu","(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","8d5737f661636ff43e7e64f9558c9406dc03e063e5e49770e9af19933d9f9bb3"),new Guard("handler$gbl000$removeNovel","(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","1bbf495393df75f465e92f7c90c712aa8ace3cfbe121ca2051eea8c961d49fcd"),new Guard("handler$gbl000$setRemovedNovel","(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","1bbf495393df75f465e92f7c90c712aa8ace3cfbe121ca2051eea8c961d49fcd"),new Guard("handler$gbl000$getRemovalReasonNovel","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","b1af7b482cadecc829420a7f56f991582244585e9e9301e89ca808e6d8bcdb58"),new Guard("handler$gbl000$isRemovedNovel","(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","09f6d1d778a1eb717b58fb36f934400a2230d8c0ed5849970db169e8ae976a82"))),
  Map.entry("net/minecraft/world/level/entity/EntitySection",List.of(new Guard("handler$gal000$removeFumetsu","(Lnet/minecraft/world/level/entity/EntityAccess;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V","6a0a7ed7377b04353c183a9d8cadefbbc02e2c72f0c9c8e819302a38270eb44d"))),
  Map.entry("net/minecraft/world/level/entity/PersistentEntitySectionManager$Callback",List.of(new Guard("handler$gap000$onRemoveFumetsu$0","(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","5e2c119ac6eedd3cb7d22c6777814e5468d451463fbc79137d2e44d0b009b995"),new Guard("handler$gap000$onRemoveFumetsu$1","(Lnet/minecraft/world/entity/Entity$RemovalReason;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","7f6b550c86e3c69673db47a432eed1ffb19dbad340de9493abce19b111fd67cb"))),
  Map.entry("net/minecraft/server/level/ServerLevel$EntityCallbacks",List.of(new Guard("handler$gbb000$onTickingEndFumetsu","(Lnet/minecraft/world/entity/Entity;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","900597428c565cfb6fffa3661be87639d7604808d8e73390f7e9283f34937375"),new Guard("redirect$gbb000$onTrackingEndFumetsu$navi","(Ljava/util/Set;Ljava/lang/Object;)Z","a44dbcba485183ee54c6ab2cc6f8ac98f50c0bd02bb593097f3d0c5a4a8a226b"),new Guard("handler$gbb000$onTrackingEndFumetsu","(Lnet/minecraft/world/entity/Entity;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","a3a96cf9adc63515d4a58c0869943c1b96196f7de64929bf27168182ec720411"))),
  Map.entry("net/minecraft/server/level/ServerLevel",List.of(new Guard("tickNonPassengerFumetsu","(Lnet/minecraft/world/entity/Entity;)V","accd2d51c09f6f787530046bfbd1fd827ccd14f361fde09659bc9ec0d4ca33da"),new Guard("tickPassengerFumetsu","(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V","db2b319c43f060f9b8d13655cd4bfb1df78244468ad5e671474de63a3be63d5b"))),
  Map.entry("net/minecraft/world/level/entity/EntityLookup",List.of(new Guard("handler$gaj000$remove","(Lnet/minecraft/world/level/entity/EntityAccess;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","8dda9dd4f5a1da32698f6ab4ff97bfed742db076707fff4a6144a97f9209a9e7"))),
  Map.entry("net/minecraft/server/level/ChunkMap",List.of(new Guard("handler$gai000$removeEntityFumetsu$1","(Lnet/minecraft/world/entity/Entity;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V","94fcdeb58618082300189958dc4d0f664a1317fad6c21b3c638ccfb17881d43f"))));
 private static final Set<String> PREPARED=new HashSet<>(),READY=new HashSet<>();
 public static synchronized boolean ready(){return READY.equals(EXPECTED.keySet());}
 public static boolean targets(String internalName){return EXPECTED.containsKey(internalName);}
 public static synchronized void before(ClassNode n){
  if(!targets(n.name))throw new IllegalStateException("Unexpected terminaltarget "+n.name);
  if(n.name.endsWith("/FumetsuEntity")&&PREPARED.add(n.name)){try{apply(n);}catch(RuntimeException e){PREPARED.remove(n.name);throw e;}}
 }
 public static synchronized void after(ClassNode n){
  if(!targets(n.name))throw new IllegalStateException("Unexpected terminaltarget "+n.name);
  if(READY.contains(n.name))return;
  if(n.name.endsWith("/FumetsuEntity")){if(!PREPARED.contains(n.name))throw new IllegalStateException("Missing native precondition");}
  else apply(n);
  READY.add(n.name);
 }
 private static boolean matches(String actual,String frozen){int a=frozen.indexOf('$'),b=a<0?-1:frozen.indexOf('$',a+1);return actual.equals(frozen)||(b>0&&(frozen.startsWith("handler$")||frozen.startsWith("redirect$"))&&actual.endsWith(frozen.substring(b)));}
 // Exact observed FML postApply boundary, before MixinExtras applies the existing
 // Fabric onEntityKilledOther wrapper. The wrapper and all foreign hooks remain untouched.
 private static boolean accepted(ClassNode node,Guard guard,MethodNode method)throws Exception {
  String owner=node.name;String hash=stableHash(node,method);
  // Forge 47.4.20 + official Hyperlink alone: the native death method contains just
  // Hyperlink's cancellable callback followed by Forge's onLivingDeath and vanilla death.
  // The callback's descriptor and body are independently required by EXPECTED.
  if(owner.equals("net/minecraft/world/entity/LivingEntity") && guard.name().equals("m_6667_")
      && hash.equals("a32b8f6c9ed7beabfccb002c751332a55b4d69df21f204429b8ea1b27ddab918")) return true;
  // Official minimal pack: the passenger method has the verified profiler supplier,
  // one Entity tick hook, and the native recursive passenger iteration.
  if(owner.equals("net/minecraft/server/level/ServerLevel") && guard.name().equals("tickPassengerFumetsu")
      && hash.equals("3ebf4d711c521a810f11e3221c861ffbb637cc64404194fe3c9f781982d92725")) return true;
  // Minimal 1201.2.4: all 328 instructions, operands and branch destinations agree
  // with the original fumetsuTick from the supported official JAR.
  if(owner.equals("com/sakurafuld/hyperdaimc/content/hyper/fumetsu/FumetsuEntity")
      && guard.name().equals("fumetsuTick") && hash.equals("1452ed6dae751273d8d1adcb5397b097712bab230c95596b083d8c82cc93d08d")) return true;
  // The Phase13 pack without test observers changes only the Hyperlink handler salt.
  boolean ragnarokDeath=hash.equals("c12dbca05cf1bff6f6690e0db20c8f5bd6cc61500e7dd984d8ea59a9d794d457")
       ||hash.equals("eebb48453b6cb815cbbdbdd5a3095259d06c9f4b49d8c75f1ae69e15253660af");
  // S3's mixin list changes generated handler salts. Match against the Phase13
  // whole-method image after verifying both callback definitions on this class.
  if (owner.equals("net/minecraft/world/entity/LivingEntity") && guard.name().equals("m_6667_")
      && phase13DeathWithRenamedCallbacks(node, method)) return true;
  // Exact current UOM read-only observer composition: only generated handler
  // salts differ from the accepted native death body. Verify the additionally
  // renamed Fabric callback body too; never accept arbitrary observer injections.
  if(owner.equals("net/minecraft/world/entity/LivingEntity")&&guard.name().equals("m_6667_")
    &&(hash.equals("8238ec8404bbd095f4453c8b89005820c6d52435ff4e2d2a2aa9e6a830ce320e")
      // Exact 2026-11-14 Chaos XP readout composition, with identical native
      // instructions and independently verified Hyperlink/Fabric callback bodies.
      ||hash.equals("7cbdc9e3d6912a6bb6a29d816da3722b3e0bad81ea507b0bd66d010af317b36b")
      // Exact Turrets4.2.0/SBL1.15 composition: only Hyperlink handler salt
      // and max-stack metadata differ; callback bodies and native instruction order verified.
      ||hash.equals("99a4a5fbbab8f834c147000345b7e48c9d50286bb5228ac4ef33e5ff6969997e")
      // Exact TaCZ1.2.0/Turrets4.3 pack without incompatible GunsmithLib6:
      // only Hyperlink/Fabric handler salts differ; both callback bodies verified.
      ||hash.equals("fcf1c70a7af76acb5647122dc35f071ad0f596423de4e6ca52d8044d62a80f4d")
      // Exact Ragnarok8/GunsmithLib7.0.1 pack: only the two verified callback
      // names differ from the prior native body; no lifecycle behavior changes.
      ||ragnarokDeath)) {
   String callback=ragnarokDeath
       ?"handler$cjc000$notifyDeath":hash.equals("fcf1c70a7af76acb5647122dc35f071ad0f596423de4e6ca52d8044d62a80f4d")
       ?"handler$cgd000$notifyDeath":!hash.equals("8238ec8404bbd095f4453c8b89005820c6d52435ff4e2d2a2aa9e6a830ce320e")
       ?"handler$cin000$notifyDeath":"handler$ckg000$notifyDeath";
   var callbacks=node.methods.stream().filter(m->m.name.equals(callback)
    &&m.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")).toList();
   return callbacks.size()==1&&FumetsuShape.hash(callbacks.get(0)).equals("026c4b57f84c44e55f41dc1c22c4dfc54f732cee4dc15495409c262a469e21be");
  }
  boolean accepted=hash.equals(guard.hash())||(owner.equals("net/minecraft/world/entity/LivingEntity")
   &&guard.name().equals("m_6667_")&&guard.desc().equals("(Lnet/minecraft/world/damagesource/DamageSource;)V")
   &&(hash.equals("232af24fd0fed3f34a92f0c301deba13791b7fa06b5aed33318f39a5994c5847")
    // Exact 2026-11-14 Overflowing Bars 8.0.1 / Puzzles Lib 8.1.33 runtime:
    // only the existing Hyperlink handler salt differs. Its body is
    // independently checked above; no opcode, call order or foreign hook is removed.
    ||hash.equals("6af5624e09d6654b69fe96b7de9e82e1e8356872508157dd894c48efcbe79ada")))
   ||(owner.equals("com/sakurafuld/hyperdaimc/content/hyper/fumetsu/FumetsuEntity")&&guard.name().equals("fumetsuTick")&&guard.desc().equals("()V")&&hash.equals("a6ad400fc75a2306ee0d855946801a173bc22e61212e5601111fff33eaa73f35"));
  if(!accepted&&Boolean.getBoolean("foodhealing.fumetsu.shapeDiagnostic")){
   ClassWriter dump=new ClassWriter(0);dump.visit(61,1,owner,null,"java/lang/Object",null);method.accept(dump);dump.visitEnd();
   System.err.println("FHR_FUMETSU_EXACT_REJECT owner="+owner+" method="+method.name+" hash="+hash+" class="+Base64.getEncoder().encodeToString(dump.toByteArray()));
  }
  return accepted;
 }
 /** Compare only known Hyperlink profiler lambdas independent of Mixin session salt.
  * The actual class is never renamed; exact lambda body, descriptor and call target are required. */
 private static boolean phase13DeathWithRenamedCallbacks(ClassNode owner, MethodNode death) throws Exception {
  MethodNode copy = new MethodNode(ASM9, death.access, death.name, death.desc, null, null);
  death.accept(copy);
  int muteki = 0, notify = 0;
  for (var instruction : copy.instructions) {
   if (!(instruction instanceof MethodInsnNode call) || call.getOpcode() != INVOKESPECIAL
       || !owner.name.equals(call.owner)
       || !call.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V")) continue;
   String canonical, expected;
   if (call.name.matches("handler\\$[a-z]{3}[0-9]{3}\\$dieMuteki\\$LivingEntity")) {
    canonical = "handler$gcm000$dieMuteki$LivingEntity";
    expected = "779f61d8b56e782ac90223addd2ed8a2a4a7f4a01a2c75b7a8825edfd6a0b29c";
    muteki++;
   } else if (call.name.matches("handler\\$[a-z]{3}[0-9]{3}\\$notifyDeath")) {
    canonical = "handler$cjc000$notifyDeath";
    expected = "026c4b57f84c44e55f41dc1c22c4dfc54f732cee4dc15495409c262a469e21be";
    notify++;
   } else continue;
   var definitions = owner.methods.stream().filter(m -> m.name.equals(call.name) && m.desc.equals(call.desc)).toList();
   if (definitions.size() != 1 || !FumetsuShape.hash(definitions.get(0)).equals(expected)) return false;
   call.name = canonical;
  }
  return muteki == 1 && notify == 1
      && FumetsuShape.hash(copy).equals("eebb48453b6cb815cbbdbdd5a3095259d06c9f4b49d8c75f1ae69e15253660af");
 }
 private static String stableHash(ClassNode node,MethodNode method)throws Exception {
  if(!node.name.equals("net/minecraft/server/level/ServerLevel")||
    !(method.name.equals("tickNonPassengerFumetsu")||method.name.equals("tickPassengerFumetsu")))return FumetsuShape.hash(method);
  MethodNode copy=new MethodNode(ASM9,method.access,method.name,method.desc,null,null);method.accept(copy);
  String suffix=method.name.equals("tickNonPassengerFumetsu")?"$lambda$tickNonPassengerFumetsu$1$a":"$lambda$tickPassengerFumetsu$2$9";
  String minimalSuffix=method.name.equals("tickNonPassengerFumetsu")?"$lambda$tickNonPassengerFumetsu$1$1":"$lambda$tickPassengerFumetsu$2$0";
  int matched=0;
  for(var insn:copy.instructions)if(insn instanceof InvokeDynamicInsnNode dynamic){
   dynamic.bsmArgs=dynamic.bsmArgs.clone();
   for(int i=0;i<dynamic.bsmArgs.length;i++)if(dynamic.bsmArgs[i] instanceof Handle h&&h.getOwner().equals(node.name)&&(h.getName().endsWith(suffix)||h.getName().endsWith(minimalSuffix))){
    if(!h.getName().matches("md[0-9a-f]{6}"+java.util.regex.Pattern.quote(h.getName().endsWith(suffix)?suffix:minimalSuffix))||h.getTag()!=H_INVOKESTATIC||h.isInterface()||!h.getDesc().equals("(Lnet/minecraft/world/entity/Entity;)Ljava/lang/String;"))throw new IllegalStateException("Unknown Hyperlink tick lambda handle");
    var definitions=node.methods.stream().filter(m->m.name.equals(h.getName())&&m.desc.equals(h.getDesc())).toList();
    if(definitions.size()!=1||!FumetsuShape.hash(definitions.get(0)).equals("afd1310e4dedb76f0d5a134cf3498abf2b89eb39ca0d0d8594c5ab1a146dd548"))throw new IllegalStateException("Unknown Hyperlink tick lambda body");
    dynamic.bsmArgs[i]=new Handle(h.getTag(),h.getOwner(),"md33bf5f"+suffix,h.getDesc(),false);matched++;
   }
  }
  if(matched!=1)throw new IllegalStateException("Ambiguous Hyperlink tick lambda");
  return FumetsuShape.hash(copy);
 }
 private static void apply(ClassNode n){try{
  var selected=new ArrayList<MethodNode>();for(var g:EXPECTED.get(n.name)){var ms=n.methods.stream().filter(m->matches(m.name,g.name())&&m.desc.equals(g.desc())).toList();if(ms.size()!=1||!accepted(n,g,ms.get(0)))throw new IllegalStateException("Unknown terminalshape "+n.name+" "+g.name());selected.add(ms.get(0));}
  for(var m:selected){patch(n,m);verify(n,m);}
  FumetsuRegistrationShape.applyTarget(n);
 }catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException("Terminal shape rejected "+n.name,e);}}
 static int patch(ClassNode n,MethodNode m)throws Exception{
  if(m.name.equals("fumetsuTick")){
   InsnList x=new InsnList();LabelNode normal=new LabelNode(),finished=new LabelNode();x.add(new VarInsnNode(ALOAD,0));x.add(new MethodInsnNode(INVOKESTATIC,HELPER,"terminalKnown","(Ljava/lang/Object;)Z",false));x.add(new JumpInsnNode(IFEQ,normal));x.add(new VarInsnNode(ALOAD,0));x.add(new MethodInsnNode(INVOKESTATIC,HELPER,"committed","(Ljava/lang/Object;)Z",false));x.add(new JumpInsnNode(IFEQ,finished));x.add(new VarInsnNode(ALOAD,0));x.add(new MethodInsnNode(INVOKEVIRTUAL,n.name,"m_6153_","()V",false));x.add(finished);x.add(new InsnNode(RETURN));x.add(normal);m.instructions.insert(x);return 1;
  }
  if(m.name.equals("m_6667_")&&n.name.endsWith("/FumetsuEntity")){InsnList x=new InsnList();LabelNode proceed=new LabelNode();x.add(new VarInsnNode(ALOAD,0));x.add(new MethodInsnNode(INVOKESTATIC,HELPER,"terminalKnown","(Ljava/lang/Object;)Z",false));x.add(new JumpInsnNode(IFEQ,proceed));x.add(new InsnNode(RETURN));x.add(proceed);m.instructions.insert(x);}
  int count=0;
  for(var i=m.instructions.getFirst();i!=null;){var next=i.getNext();
   if(i instanceof MethodInsnNode c&&n.name.equals("net/minecraft/world/entity/LivingEntity")&&m.name.equals("m_6667_")&&c.owner.equals("net/minecraftforge/common/ForgeHooks")&&c.name.equals("onLivingDeath")&&c.desc.equals("(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)Z")){
    InsnList observe=new InsnList();observe.add(new VarInsnNode(ALOAD,0));observe.add(new InsnNode(SWAP));observe.add(new MethodInsnNode(INVOKESTATIC,HELPER,"observeDeathEvent","(Ljava/lang/Object;Z)Z",false));m.instructions.insert(c,observe);count++;
   }else if(i instanceof MethodInsnNode c&&c.owner.equals("com/sakurafuld/hyperdaimc/content/hyper/novel/NovelHandler")&&c.name.equals("novelized")&&c.desc.equals("(Lnet/minecraft/world/entity/Entity;)Z")){
    String name=m.name;boolean death=name.equals("m_6667_")||name.endsWith("$dieMuteki$LivingEntity")||name.endsWith("$getHealthNovel")||name.endsWith("$isAliveNovel")||name.endsWith("$isDeadOrDyingNovel");
    m.instructions.insertBefore(c,new InsnNode(DUP));m.instructions.insert(c,new MethodInsnNode(INVOKESTATIC,HELPER,(name.endsWith("$getHealthNovel")||name.endsWith("$isAliveNovel")||name.endsWith("$isDeadOrDyingNovel")||name.endsWith("$isRemovedNovel")||name.endsWith("$getRemovalReasonNovel"))?"permitView":death?"permitDeath":"permitTerminal","(Ljava/lang/Object;Z)Z",false));count++;
   }else if(i instanceof MethodInsnNode c&&c.name.equals("m_146867_")&&c.desc.equals("()V")&&(m.name.equals("tickNonPassengerFumetsu")||m.name.equals("tickPassengerFumetsu"))){
    InsnList before=new InsnList();LabelNode skip=new LabelNode(),done=new LabelNode();before.add(new InsnNode(DUP));before.add(new MethodInsnNode(INVOKESTATIC,HELPER,"terminalKnown","(Ljava/lang/Object;)Z",false));before.add(new JumpInsnNode(IFNE,skip));m.instructions.insertBefore(c,before);
    InsnList after=new InsnList();after.add(new JumpInsnNode(GOTO,done));after.add(skip);after.add(new InsnNode(POP));after.add(done);m.instructions.insert(c,after);count++;
   }i=next;
  }
  if(count!=1)throw new AssertionError("expected exact single call "+n.name+"."+m.name+" got "+count);m.maxStack+=2;return count;
 }
 static void verify(ClassNode n,MethodNode m)throws Exception{new Analyzer<BasicValue>(new BasicVerifier()).analyze(n.name,m);}
}
