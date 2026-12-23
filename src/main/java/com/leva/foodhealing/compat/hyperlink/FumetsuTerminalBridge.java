package com.leva.foodhealing.compat.hyperlink;
import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.registries.ForgeRegistries;

/** PRIVATE actual-API candidate. Contains no HP/death/removal mutator. Requires exact readonly accessor Mixins. */
public final class FumetsuTerminalBridge {
 public interface NativeAccess {
  boolean foodhealing$nativeDead();
  int foodhealing$nativeDeathTime();
 }
 public interface RemovalAccess { Entity.RemovalReason foodhealing$nativeRemovalReason(); }
 private static final Map<MinecraftServer,Generation> GENERATIONS=new IdentityHashMap<>();
 private static final class Generation {
  final FumetsuTerminalState state;final IdentityHashMap<Entity,Binding> bindings=new IdentityHashMap<>();
  final IdentityHashMap<Entity,FumetsuTerminalState.Receipt> pending=new IdentityHashMap<>();
  Generation(MinecraftServer server){state=new FumetsuTerminalState(server);}
 }
 private static final class Binding {
  final FumetsuTerminalState.Context context;final Generation generation;final FumetsuTerminalState.Ticket ticket;
  FumetsuAdapter.Frame frame;DeathCall death;FumetsuTerminalState.Receipt lastSaved;
  Binding(FumetsuTerminalState.Context c,Generation g,FumetsuTerminalState.Ticket t,FumetsuAdapter.Frame f){context=c;generation=g;ticket=t;frame=f;}
 }
 private FumetsuTerminalBridge(){}
 private static LivingEntity exact(Object target){
  if(!(target instanceof LivingEntity e)||!target.getClass().getName().equals(FumetsuAdapter.TARGET)
   ||!"hyperdaimc:fumetsu".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType())))
   ||!(e.level() instanceof ServerLevel)||!(e instanceof NativeAccess)||!(e instanceof RemovalAccess)||!(e instanceof FumetsuHealthAccess)
   ||!(e.getEntityData() instanceof FumetsuDataAccess))return null;
  MinecraftServer server=e.getServer();return server!=null&&server.isSameThread()?e:null;
 }
 private static FumetsuTerminalState.Context context(LivingEntity e){return new FumetsuTerminalState.Context(e,e.getUUID(),e.level(),e.level().dimension().location().toString(),e.getServer());}
 private static float raw(LivingEntity e){Object value=((FumetsuDataAccess)e.getEntityData()).foodhealing$fumetsuRawValue(((FumetsuHealthAccess)e).foodhealing$fumetsuHealthKey());return value instanceof Float f?f:Float.NaN;}
 private static FumetsuTerminalState.Native sample(LivingEntity e){NativeAccess n=(NativeAccess)e;return new FumetsuTerminalState.Native(raw(e),n.foodhealing$nativeDead(),n.foodhealing$nativeDeathTime());}
 private static boolean boundNow(Binding b,LivingEntity e){return b.context.entity()==e&&b.context.uuid().equals(e.getUUID())&&b.context.level()==e.level()&&b.context.server()==e.getServer()&&b.context.dimension().equals(context(e).dimension());}
 private static Binding binding(LivingEntity e){Generation g=GENERATIONS.get(e.getServer());return g==null?null:g.bindings.get(e);}
 private static boolean qualified(FumetsuAdapter.Frame f,LivingEntity e){
  return f!=null&&f.allowed&&!f.closed&&!f.invalidated&&f.target==e&&f.level==e.level()
   &&f.source instanceof DamageSource d&&f.player==com.leva.foodhealing.BreakRealm.attacker(e,d)&&f.direct==d.getDirectEntity()
   &&f.player instanceof ServerPlayer p&&f.connection==p.connection&&FumetsuAdapter.eligible(e,d);
 }
 /** Invoke from the existing validated native writer before its clamped zero write; never from commands/ticks. */
 public static boolean beginFromFrame(FumetsuAdapter.Frame frame,float requested){
  if(!FumetsuTerminalShape.ready())return false;
  LivingEntity e=frame==null?null:exact(frame.target);if(e==null||((NativeAccess)e).foodhealing$nativeDead()||((NativeAccess)e).foodhealing$nativeDeathTime()!=0||!qualified(frame,e)||frame.written||!Float.isFinite(requested)||requested>0)return false;
  Generation g=GENERATIONS.computeIfAbsent(e.getServer(),Generation::new);if(g.bindings.containsKey(e)||g.pending.containsKey(e))return false;
  var c=context(e);var ticket=g.state.begin(c,frame,true,raw(e),requested);if(ticket==null)return false;
  g.bindings.put(e,new Binding(c,g,ticket,frame));return true;
 }
 /** No authority grant: records the original Forge return value for one active native call. */
 static final class DeathProof {
  private boolean seen,cancelled;
  void observe(boolean original){if(seen)throw new IllegalStateException("Duplicate native death Event");seen=true;cancelled=original;}
  boolean accepted(){return seen&&!cancelled;}
 }
 public static final class DeathCall implements AutoCloseable {
  private final Binding binding;private final LivingEntity entity;private boolean returned,closed;private final DeathProof proof=new DeathProof();
  private DeathCall(Binding b,LivingEntity e){binding=b;entity=e;}
  /** Must execute after original die returns, including an Event-cancelled normal return. */
  public void returned(){if(closed||returned)throw new IllegalStateException("DeathCall order");returned=true;
   if(!boundNow(binding,entity)){binding.generation.state.failed(binding.ticket,binding.context,((NativeAccess)entity).foodhealing$nativeDead());binding.frame=null;throw new IllegalStateException("Fumetsu identity changed during native death");}

   if(!proof.accepted()&&((NativeAccess)entity).foodhealing$nativeDead()){
    binding.generation.state.failed(binding.ticket,binding.context,true);binding.frame=null;throw new IllegalStateException("Fumetsu native death without accepted Forge death Event; quarantined");
   }
   if(binding.generation.state.deathReturned(binding.ticket,context(entity),!proof.accepted(),sample(entity)))binding.frame=null;
   else {binding.frame=null;binding.generation.bindings.remove(entity);}
  }
  @Override public void close(){if(closed)return;closed=true;
   if(!returned){binding.generation.state.failed(binding.ticket,binding.context,((NativeAccess)entity).foodhealing$nativeDead());binding.frame=null;
    if(binding.ticket.phase()!=FumetsuTerminalState.Phase.FAULT)binding.generation.bindings.remove(entity);}
   binding.death=null;
  }
 }
 /** The wrapper must skip original die entirely when terminalKnown(target) is true. */
 public static DeathCall enterNativeDeath(Object target,Object source){
  LivingEntity e=exact(target);if(e==null)return null;Binding b=binding(e);if(b==null||b.death!=null||b.frame==null||b.frame.source!=source||!qualified(b.frame,e)||!Float.isFinite(raw(e))||raw(e)>0
   ||!b.generation.state.mayEnterNativeDeath(b.ticket,context(e),b.frame,true))return null;
  DeathCall call=new DeathCall(b,e);b.death=call;return call;
 }
 /** Exact AFTER hook on the one ForgeHooks.onLivingDeath call; return value never altered. */
 public static boolean observeDeathEvent(Object target,boolean cancelled){
  LivingEntity e=exact(target);if(e==null)return cancelled;Binding b=binding(e);
  if(b!=null&&b.death!=null){b.death.proof.observe(cancelled);}
  return cancelled;
 }
 public static boolean permitDeath(Object target,boolean nativeNovel){
  LivingEntity e=exact(target);if(e==null)return nativeNovel;Binding b=binding(e);if(b==null)return nativeNovel;
  if(b.generation.state.terminalKnown(b.ticket,context(e))||b.ticket.phase()==FumetsuTerminalState.Phase.FAULT)return false;
  return nativeNovel||b.death!=null&&b.frame!=null&&qualified(b.frame,e)&&b.generation.state.mayEnterNativeDeath(b.ticket,context(e),b.frame,true);
 }
 public static boolean permitTerminal(Object target,boolean nativeNovel){return nativeNovel||committed(target);}
 public static boolean committed(Object target){LivingEntity e=exact(target);if(e==null)return false;Binding b=binding(e);return b!=null&&b.generation.state.terminal(b.ticket,context(e),sample(e));}
 public static boolean terminalKnown(Object target){LivingEntity e=exact(target);if(e==null)return false;Binding b=binding(e);return b!=null&&b.generation.state.terminalKnown(b.ticket,context(e));}
 public static boolean permitView(Object target,boolean nativeNovel){
  LivingEntity e=exact(target);if(e==null)return nativeNovel;Binding b=binding(e);if(b==null)return nativeNovel;
  boolean intent=b.frame!=null&&qualified(b.frame,e)&&Float.isFinite(raw(e))&&raw(e)<=0&&b.generation.state.mayEnterNativeDeath(b.ticket,context(e),b.frame,true);
  return nativeNovel||intent||b.generation.state.terminalView(b.ticket,context(e),sample(e));
 }
 /** Called in hit finally. INTENT cannot outlive its hit; committed receipt contains no frame. */
 public static void finishHit(FumetsuAdapter.Frame frame){LivingEntity e=frame==null?null:exact(frame.target);if(e==null)return;Binding b=binding(e);if(b==null||b.frame!=frame)return;
  if(b.death!=null)throw new IllegalStateException("Native die scope still open");
  b.generation.state.abort(b.ticket,context(e));b.frame=null;if(b.ticket.phase()==FumetsuTerminalState.Phase.INTENT)b.generation.bindings.remove(e);
 }
 /** At native save TAIL; normal/intent never produce receipt, fault explicitly refuses save. */
 public static void save(Object target,CompoundTag tag){LivingEntity e=exact(target);if(e==null)return;Binding b=binding(e);if(b==null)return;
  if(b.ticket.phase()==FumetsuTerminalState.Phase.FAULT)throw new IllegalStateException("Fumetsu partial native death; unsafe save refused");
  if(b.ticket.phase()==FumetsuTerminalState.Phase.INTENT)throw new IllegalStateException("Fumetsu in-flight lethal intent; save refused");
  if(b.ticket.phase()==FumetsuTerminalState.Phase.FINALIZED)return;
  var receipt=b.generation.state.save(b.ticket,context(e),sample(e));if(receipt==null)throw new IllegalStateException("Committed native state inconsistent");FumetsuReceiptCodec.write(tag,receipt);b.lastSaved=receipt;
 }
 /** Native load HEAD only validates the owned tag. Registration must finish before granting continuation. */
 public static void load(Object target,CompoundTag tag){LivingEntity e=exact(target);if(e==null)return;
  var receipt=FumetsuReceiptCodec.readOrReject(tag,e.getUUID(),context(e).dimension());if(receipt==null)return;
  Generation g=GENERATIONS.computeIfAbsent(e.getServer(),Generation::new);if(g.bindings.containsKey(e)||g.pending.putIfAbsent(e,receipt)!=null)throw new IllegalStateException("Duplicate terminal load");
 }
 /** At first dedicated tick after normal Level registration, before any revival/heal instruction. */
 public static void finishLoad(Object target){LivingEntity e=exact(target);if(e==null)return;Generation g=GENERATIONS.get(e.getServer());if(g==null)return;var receipt=g.pending.get(e);if(receipt==null)return;
  ServerLevel level=(ServerLevel)e.level();if(level.getEntity(e.getUUID())!=e)throw new IllegalStateException("Terminal UUID registration mismatch");
  var ticket=g.state.restore(context(e),receipt,raw(e),((NativeAccess)e).foodhealing$nativeDeathTime(),true,true);if(ticket==null)throw new IllegalStateException("Native terminal load mismatch");
  g.bindings.put(e,new Binding(context(e),g,ticket,null));g.pending.remove(e);
 }
 public static final class RemovalCall implements AutoCloseable {
  private final LivingEntity entity;private final Binding binding;private final FumetsuRegistrationWitness.Frame witness;private final FumetsuRegistrationRoots roots;
  private boolean returned,closed;
  private RemovalCall(LivingEntity e,Binding b){entity=e;binding=b;witness=FumetsuRegistrationWitness.begin(e,b);try{roots=FumetsuRegistrationRoots.capture(e,witness,b);}catch(RuntimeException failure){witness.close();b.generation.state.failed(b.ticket,b.context,true);throw failure;}}
  public void returned(){if(closed||returned)throw new IllegalStateException("RemovalCall order");
   if(FumetsuTerminalBridge.binding(entity)!=binding||!binding.generation.state.terminal(binding.ticket,context(entity),sample(entity)))throw new IllegalStateException("Terminal binding changed during removal");
   roots.verify();
   Entity.RemovalReason reason=((RemovalAccess)entity).foodhealing$nativeRemovalReason();
   if(reason!=null){var snapshot=witness.snapshot(entity,binding);
    var actual=new FumetsuTerminalState.Removal(true,reason.name(),snapshot.levelRegistered(),snapshot.uuidRegistered(),snapshot.sectionRegistered(),snapshot.ticking(),snapshot.tracking());
    completeRemoval(entity,binding,reason,actual);
   }
   returned=true;
  }
  @Override public void close(){if(closed)return;closed=true;try{
   if(!returned)binding.generation.state.failed(binding.ticket,binding.context,true);
  }finally{witness.close();}}
 }
 public static RemovalCall enterRemoval(Object target){LivingEntity e=exact(target);if(e==null)return null;Binding b=binding(e);
  return b!=null&&b.generation.state.terminal(b.ticket,context(e),sample(e))?new RemovalCall(e,b):null;
 }
 private static void completeRemoval(LivingEntity e,Binding b,Entity.RemovalReason reason,FumetsuTerminalState.Removal actual){
  if(reason==Entity.RemovalReason.UNLOADED_TO_CHUNK){
   boolean absent=actual.removed()&&"UNLOADED_TO_CHUNK".equals(actual.reason())&&!actual.levelRegistered()&&!actual.uuidRegistered()&&!actual.sectionRegistered()&&!actual.ticking()&&!actual.tracking();
   if(!absent||b.lastSaved==null||!b.generation.state.suspend(b.ticket,context(e),b.lastSaved))throw new IllegalStateException("Incomplete or unsaved terminal unload");
   b.generation.bindings.remove(e);return;
  }
  if(!b.generation.state.finalizeNative(b.ticket,context(e),sample(e),actual))throw new IllegalStateException("Incomplete Fumetsu native removal");
 }
 public static void serverStopped(MinecraftServer server){if(!server.isSameThread())throw new IllegalStateException("Wrong shutdown thread");Generation g=GENERATIONS.remove(server);if(g!=null){g.state.close();g.bindings.clear();g.pending.clear();}}
}
