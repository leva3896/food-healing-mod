package com.leva.foodhealing.compat.hyperlink;
import java.lang.invoke.*;
import java.util.*;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.*;

/** Read-only identity-bound native roots. No registry mutations or callback invocation. */
public final class FumetsuRegistrationRoots {
 public interface LevelAccess { PersistentEntitySectionManager<?> foodhealing$terminalManager(); }
 public interface ManagerAccess { EntityLookup<?> foodhealing$terminalLookup(); }
 public interface WrapperAccess { EntityLookup<?> foodhealing$terminalDelegate(); }
 public interface LookupAccess { Map<?,?> foodhealing$terminalUuids(); Int2ObjectMap<?> foodhealing$terminalIds(); }
 public interface TrackingAccess { Int2ObjectMap<?> foodhealing$terminalTracking(); }
 private static final MethodHandle MAP,INT,TICK;
 static {try{var l=MethodHandles.lookup();var t=MethodType.methodType(boolean.class,Object.class,Object.class);MAP=l.findStatic(FumetsuRegistrationRoots.class,"map",t);INT=l.findStatic(FumetsuRegistrationRoots.class,"ints",t);TICK=l.findStatic(FumetsuRegistrationRoots.class,"tick",t);}catch(ReflectiveOperationException ex){throw new ExceptionInInitializerError(ex);}}
 private static boolean map(Object root,Object key){return ((Map<?,?>)root).containsKey(key);}
 private static boolean ints(Object root,Object key){return ((Int2ObjectMap<?>)root).containsKey((Integer)key);}
 private static boolean tick(Object root,Object key){try{return (boolean)root.getClass().getMethod("contains",Entity.class).invoke(root,key);}catch(ReflectiveOperationException ex){throw new IllegalStateException("Exact Fumetsu tick query failed",ex);}}
 private static Object ticks(ServerLevel level){try{Object value=level.getClass().getMethod("fumetsuTickList").invoke(level);if(value==null||!value.getClass().getName().equals("com.sakurafuld.hyperdaimc.api.mixin.FumetsuTickList"))throw new IllegalStateException("Unexpected Fumetsu tick root");return value;}catch(ReflectiveOperationException ex){throw new IllegalStateException("Native tick root unavailable",ex);}}
 private final Entity entity;private final UUID uuid;private final int id;private final ServerLevel level;
 private final Object server,manager,lookup,chunk,ticks;private final List<Object> lookupChain;private final Map<?,?> uuids;private final Int2ObjectMap<?> ids,tracking;
 private static boolean containsIdentity(List<Object> chain,Object cursor){for(Object entry:chain)if(entry==cursor)return true;return false;}
 private static List<Object> lookupChain(Object manager){
  Object cursor=((ManagerAccess)manager).foodhealing$terminalLookup();List<Object> chain=new ArrayList<>();
  while(cursor!=null){if(chain.size()>=8||containsIdentity(chain,cursor))throw new IllegalStateException("Cyclic/deep native lookup chain");chain.add(cursor);
   if(cursor.getClass().getName().equals("com.sakurafuld.hyperdaimc.api.mixin.EntityLookupWrapper")){cursor=((WrapperAccess)cursor).foodhealing$terminalDelegate();}
   else {if(cursor.getClass()!=EntityLookup.class)throw new IllegalStateException("Unknown native lookup implementation");return chain;}
  }throw new IllegalStateException("Missing native lookup delegate");
 }
 private FumetsuRegistrationRoots(Entity e){
  entity=e;uuid=e.getUUID();id=e.getId();level=(ServerLevel)e.level();server=e.getServer();
  manager=((LevelAccess)level).foodhealing$terminalManager();lookupChain=lookupChain(manager);lookup=lookupChain.get(lookupChain.size()-1);
  chunk=level.getChunkSource().chunkMap;ticks=ticks(level);
  uuids=Objects.requireNonNull(((LookupAccess)lookup).foodhealing$terminalUuids());ids=Objects.requireNonNull(((LookupAccess)lookup).foodhealing$terminalIds());tracking=Objects.requireNonNull(((TrackingAccess)chunk).foodhealing$terminalTracking());
  Object byUuid=uuids.get(uuid),byId=ids.get(id);if((byUuid!=null&&byUuid!=e)||(byId!=null&&byId!=e))throw new IllegalStateException("Fumetsu UUID/ID collision");
  verify();
 }
 public static FumetsuRegistrationRoots capture(Entity entity,FumetsuRegistrationWitness.Frame frame,Object binding){
  var roots=new FumetsuRegistrationRoots(entity);
  frame.seed(entity,binding,"tick",roots.ticks,entity,TICK);frame.seed(entity,binding,"lookupUuid",roots.uuids,roots.uuid,MAP);frame.seed(entity,binding,"lookupId",roots.ids,roots.id,INT);frame.seed(entity,binding,"tracking",roots.tracking,roots.id,INT);return roots;
 }
 public void verify(){
  if(entity.level()!=level||entity.getServer()!=server||!entity.getServer().isSameThread()||!uuid.equals(entity.getUUID())||id!=entity.getId()
   ||((LevelAccess)level).foodhealing$terminalManager()!=manager||!sameChain(lookupChain(manager))||level.getChunkSource().chunkMap!=chunk||ticks(level)!=ticks
   ||((LookupAccess)lookup).foodhealing$terminalUuids()!=uuids||((LookupAccess)lookup).foodhealing$terminalIds()!=ids||((TrackingAccess)chunk).foodhealing$terminalTracking()!=tracking)throw new IllegalStateException("Fumetsu registration root identity changed");
 }
 private boolean sameChain(List<Object> now){if(now.size()!=lookupChain.size())return false;for(int i=0;i<now.size();i++)if(now.get(i)!=lookupChain.get(i))return false;return true;}
}
