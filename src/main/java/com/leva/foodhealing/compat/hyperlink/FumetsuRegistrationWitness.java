package com.leva.foodhealing.compat.hyperlink;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.util.*;

/** Scoped read-only evidence from exact native removal callsites. Does not grant terminal authority. */
public final class FumetsuRegistrationWitness {
 private static final Set<String> KINDS=Set.of("section","uuid","tick","lookupUuid","lookupId","tracking");
 private static final MethodType QUERY=MethodType.methodType(boolean.class,Object.class,Object.class);
 private static final ThreadLocal<ArrayDeque<Frame>> ACTIVE=new ThreadLocal<>();
 private record Evidence(Object collection,Object key,MethodHandle query,boolean immediate) {
  boolean present(){try{return (boolean)query.invokeExact(collection,key);}catch(Throwable ex){throw new IllegalStateException("Native registry query failed",ex);}}
 }
 public record Snapshot(boolean levelRegistered,boolean uuidRegistered,boolean sectionRegistered,boolean ticking,boolean tracking) {
  public boolean absent(){return !levelRegistered&&!uuidRegistered&&!sectionRegistered&&!ticking&&!tracking;}
 }
 public static final class Frame implements AutoCloseable {
  private final Object target,contextIdentity;private final Thread thread=Thread.currentThread();
  private final Map<String,Evidence> evidence=new HashMap<>(),roots=new HashMap<>();private boolean closed;
  private Frame(Object target,Object contextIdentity){this.target=target;this.contextIdentity=contextIdentity;}
  private void active(){ArrayDeque<Frame> stack=ACTIVE.get();if(closed||Thread.currentThread()!=thread||stack==null||stack.peek()!=this)throw new IllegalStateException("Registry witness scope mismatch");}
  /** Call only after native setRemoved returned, after revalidating the same terminal binding/context. */
  public Snapshot snapshot(Object target,Object contextIdentity){active();if(this.target!=target||this.contextIdentity!=contextIdentity)throw new IllegalStateException("Registry witness identity mismatch");
   Set<String> present=new HashSet<>(evidence.keySet());present.addAll(roots.keySet());
   if(!present.equals(KINDS))throw new IllegalStateException("Incomplete native registration evidence: "+present);
   // Re-read the original collection/key after ALL callbacks returned. Earlier false observations alone are insufficient.
   boolean lookupUuid=present("lookupUuid"),lookupId=present("lookupId");
   return new Snapshot(lookupUuid||lookupId,present("uuid"),present("section"),present("tick"),present("tracking"));
  }
  private boolean present(String kind){Evidence a=roots.get(kind),b=evidence.get(kind);boolean first=a!=null&&a.present();boolean second=b!=null&&b.present();return first||second;}
  /** Read-only roots obtained from the same live Level before native removal. Never substitutes callback execution. */
  public void seed(Object target,Object contextIdentity,String kind,Object collection,Object key,MethodHandle query){
   active();if(this.target!=target||this.contextIdentity!=contextIdentity)throw new IllegalStateException("Registry root identity mismatch");
   if(!Set.of("tick","lookupUuid","lookupId","tracking").contains(kind)||collection==null||key==null||query==null||!query.type().equals(QUERY))throw new IllegalStateException("Invalid native registry root");
   Evidence root=new Evidence(collection,key,query,false);root.present();
   if(roots.putIfAbsent(kind,root)!=null)throw new IllegalStateException("Duplicate native registry root");
  }
  public Set<String> observedKinds(){active();return Set.copyOf(evidence.keySet());}
  @Override public void close(){if(closed)return;active();closed=true;evidence.clear();roots.clear();ArrayDeque<Frame> stack=ACTIVE.get();stack.pop();if(stack.isEmpty())ACTIVE.remove();}
 }
 /** Caller must already validate COMMITTED exact entity, current server thread, UUID, Level and generation. */
 public static Frame begin(Object target,Object contextIdentity){Objects.requireNonNull(target);Objects.requireNonNull(contextIdentity);ArrayDeque<Frame> stack=ACTIVE.get();if(stack==null){stack=new ArrayDeque<>();ACTIVE.set(stack);}Frame frame=new Frame(target,contextIdentity);stack.push(frame);return frame;}
 /** Inserted after unchanged native remove calls; unrelated entities or calls outside removal are ignored. */
 public static void observed(Object target,String kind,Object collection,Object key,MethodHandle query,boolean immediate){
  ArrayDeque<Frame> stack=ACTIVE.get();if(stack==null||stack.isEmpty())return;Frame frame=stack.peek();frame.active();if(frame.target!=target)return;
  if(!KINDS.contains(kind)||collection==null||query==null||!query.type().equals(QUERY))throw new IllegalStateException("Invalid exact registry evidence");
  if(frame.evidence.putIfAbsent(kind,new Evidence(collection,key,query,immediate))!=null)throw new IllegalStateException("Duplicate native registry evidence: "+kind);
 }
 private FumetsuRegistrationWitness(){}
}
