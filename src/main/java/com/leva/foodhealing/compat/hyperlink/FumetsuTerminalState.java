package com.leva.foodhealing.compat.hyperlink;
import java.util.*;
/** Private policy candidate. No Minecraft calls or mutation; native adapters must supply verified observations. */
public final class FumetsuTerminalState {
 public enum Phase { INTENT, COMMITTED, FINALIZED, FAULT }
 public record Context(Object entity, UUID uuid, Object level, String dimension, Object server) {
  public Context { Objects.requireNonNull(entity);Objects.requireNonNull(uuid);Objects.requireNonNull(level);Objects.requireNonNull(dimension);Objects.requireNonNull(server); }
 }
 public record Native(float rawHealth, boolean dead, int deathTicks) {}
 public record Removal(boolean removed, String reason, boolean levelRegistered, boolean uuidRegistered,
                       boolean sectionRegistered, boolean ticking, boolean tracking) {
  boolean complete(){return removed&&"KILLED".equals(reason)&&!levelRegistered&&!uuidRegistered&&!sectionRegistered&&!ticking&&!tracking;}
 }
 /** Entity-owned continuation receipt; never contains player, connection, damage source or reusable attack permission. */
 public record Receipt(int version, UUID uuid, String dimension, long revision, int healthBits,
                       int deathTicks, boolean rewardsCompleted) {}
 public static final class Ticket {
  private final Context context;private Object hit;private Phase phase=Phase.INTENT;private Receipt lastSaved;private boolean restoredReceipt;
  private Ticket(Context context,Object hit){this.context=context;this.hit=hit;}
  public Phase phase(){return phase;}
  public boolean retainsHit(){return hit!=null;}
 }
 private record Key(UUID uuid,String dimension){}
 private static final class Entry {Ticket active;long revision;boolean finalized;Receipt suspended;}
 private final Object server;private final Thread owner=Thread.currentThread();private final Map<Key,Entry> entries=new HashMap<>();private boolean closed;
 public FumetsuTerminalState(Object server){this.server=Objects.requireNonNull(server);}
 private boolean environment(Context c){return !closed&&Thread.currentThread()==owner&&c!=null&&c.server==server;}
 private static Key key(Context c){return new Key(c.uuid,c.dimension);}
 private static boolean same(Context a,Context b){return a.entity==b.entity&&a.uuid.equals(b.uuid)&&a.level==b.level&&a.dimension.equals(b.dimension)&&a.server==b.server;}
 private Entry entry(Ticket t,Context c){if(t==null||!environment(c)||!same(t.context,c))return null;Entry e=entries.get(key(c));return e!=null&&e.active==t?e:null;}
 private static boolean zero(Native n){return n!=null&&Float.isFinite(n.rawHealth)&&n.rawHealth<=0f&&n.deathTicks>=0;}
 public Ticket begin(Context c,Object hit,boolean qualified,float healthBefore,float requested){
  if(!environment(c)||hit==null||!qualified||!Float.isFinite(healthBefore)||healthBefore<=0||!Float.isFinite(requested)||requested>0)return null;
  Entry e=entries.computeIfAbsent(key(c),k->new Entry());if(e.active!=null||e.finalized||e.suspended!=null)return null;
  Ticket t=new Ticket(c,hit);e.active=t;return t;
 }
 public boolean mayEnterNativeDeath(Ticket t,Context c,Object hit,boolean stillQualified){return entry(t,c)!=null&&t.phase==Phase.INTENT&&t.hit==hit&&stillQualified;}
 /** Must run after the *same* native die returned normally, never at Health0 or dead-flag assignment. */
 public boolean deathReturned(Ticket t,Context c,boolean cancelled,Native n){
  Entry e=entry(t,c);if(e==null||t.phase!=Phase.INTENT)return false;
  if(cancelled||n==null||!n.dead||!zero(n)){abort(t,c);return false;}
  t.phase=Phase.COMMITTED;t.hit=null;return true;
 }
 /** Exception after native death flag: no retry, receipt or terminal permission; caller must surface fatal diagnostic. */
 public void failed(Ticket t,Context c,boolean nativeDead){Entry e=entry(t,c);if(e==null)return;if(nativeDead){t.phase=Phase.FAULT;t.hit=null;t.lastSaved=null;}else abort(t,c);}
 public void abort(Ticket t,Context c){Entry e=entry(t,c);if(e!=null&&t.phase==Phase.INTENT){t.hit=null;e.active=null;}}
 public boolean terminal(Ticket t,Context c,Native n){return entry(t,c)!=null&&t.phase==Phase.COMMITTED&&zero(n)&&(n.dead||t.restoredReceipt);}
 /** Read-only terminal identity survives finalization; no mutation or death replay authority. */
 public boolean terminalKnown(Ticket t,Context c){
  if(t==null||!environment(c)||!same(t.context,c))return false;Entry e=entries.get(key(c));
  return e!=null&&((e.active==t&&(t.phase==Phase.COMMITTED||t.phase==Phase.FAULT))||(e.finalized&&t.phase==Phase.FINALIZED));
 }
 public boolean terminalView(Ticket t,Context c,Native n){return terminal(t,c,n)||(terminalKnown(t,c)&&(t.phase==Phase.FINALIZED||t.phase==Phase.FAULT));}
 public Receipt save(Ticket t,Context c,Native n){
  Entry e=entry(t,c);if(e==null||!terminal(t,c,n)||n.deathTicks>Short.MAX_VALUE)return null;
  Receipt r=new Receipt(1,c.uuid,c.dimension,++e.revision,Float.floatToRawIntBits(n.rawHealth),n.deathTicks,true);t.lastSaved=r;return r;
 }
 /** Legitimate chunk/world persistence boundary; only the exact latest successfully saved receipt can suspend. */
 public boolean suspend(Ticket t,Context c,Receipt r){Entry e=entry(t,c);if(e==null||t.phase!=Phase.COMMITTED||r==null||t.lastSaved!=r)return false;e.suspended=r;e.active=null;return true;}
 /** Restores continuation only. Caller must not call die/dropAllDeathLoot and must preserve native saved Health/DeathTime. */
 public Ticket restore(Context c,Receipt r,float savedRaw,int savedDeathTicks,boolean exactFumetsu,boolean soleUuidRegistration){
  if(!environment(c)||!exactFumetsu||!soleUuidRegistration||r==null||r.version!=1||!r.rewardsCompleted||r.revision<=0||!r.uuid.equals(c.uuid)||!r.dimension.equals(c.dimension)
   ||!Float.isFinite(savedRaw)||savedRaw>0||Float.floatToRawIntBits(savedRaw)!=r.healthBits||savedDeathTicks!=r.deathTicks||savedDeathTicks<0||savedDeathTicks>Short.MAX_VALUE)return null;
  Entry e=entries.computeIfAbsent(key(c),k->new Entry());if(e.finalized||e.active!=null)return null;
  if(e.revision!=0&&(e.suspended==null||!e.suspended.equals(r)||e.revision!=r.revision))return null;
  Ticket t=new Ticket(c,null);t.phase=Phase.COMMITTED;t.restoredReceipt=true;e.active=t;e.revision=r.revision;e.suspended=null;return t;
 }
 public boolean finalizeNative(Ticket t,Context c,Native n,Removal r){Entry e=entry(t,c);if(e==null||!terminal(t,c,n)||r==null||!r.complete())return false;t.phase=Phase.FINALIZED;t.hit=null;t.lastSaved=null;e.active=null;e.suspended=null;e.finalized=true;return true;}
 public void close(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong server thread");for(Entry e:entries.values())if(e.active!=null){e.active.hit=null;e.active.lastSaved=null;}entries.clear();closed=true;}
}
