package com.leva.foodhealing.compat.hyperlink;

import com.leva.foodhealing.BreakRealm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

/** Nonlethal native-write permission only. No health assignment, death, or persistent authority. */
public final class FumetsuAdapter {
    public static final String TARGET = "com.sakurafuld.hyperdaimc.content.hyper.fumetsu.FumetsuEntity";
    private static final ThreadLocal<Frame> HIT = new ThreadLocal<>();
    private static final ThreadLocal<Access> ACCESS = new ThreadLocal<>();
    private static final ThreadLocal<Writer> WRITER = new ThreadLocal<>();
    private FumetsuAdapter() { }

    public static boolean eligible(Object target, Object source) {
        if (!FumetsuShape.ready() || !(target instanceof LivingEntity living)
                || !(source instanceof DamageSource damage) || !target.getClass().getName().equals(TARGET)
                || !"hyperdaimc:fumetsu".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(living.getType())))
                || !BreakRealm.eligible(living, damage)) return false;
        ServerPlayer player = BreakRealm.attacker(living, damage);
        return !(player instanceof FakePlayer) && player.isAlive()
                && player.connection != null
                && player.server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    public static final class Frame implements AutoCloseable {
        final Frame previous; final Object target, source, data, key; final boolean allowed;
        final Object level, player, direct, connection;
        boolean written, closed, invalidated;
        private Frame(Object target, Object source, Object data, Object key, float amount) {
            previous=HIT.get(); this.target=target; this.source=source; this.data=data; this.key=key;
            boolean nested=false;
            for(Frame f=previous;f!=null;f=f.previous) if(f.target==target) nested=true;
            allowed=!nested && Float.isFinite(amount) && amount>0 && amount<Float.MAX_VALUE && eligible(target,source);
            level=allowed?((LivingEntity)target).level():null;
            player=allowed?BreakRealm.attacker((LivingEntity)target,(DamageSource)source):null;
            direct=allowed?((DamageSource)source).getDirectEntity():null;
            connection=allowed?((ServerPlayer)player).connection:null;
            HIT.set(this);
        }
        @Override public void close() {
            if(closed || HIT.get()!=this) throw new IllegalStateException("Fumetsu hit scope order");
            try { if (FumetsuTerminalShape.ready()) FumetsuTerminalBridge.finishHit(this); }
            finally { closed=true; restore(HIT,previous); }
        }
    }
    public static Frame open(Object target,Object source,Object data,Object key,float amount) {
        return new Frame(target,source,data,key,amount);
    }
    private static boolean valid(Frame f,Object target) {
        if(f==null || f.closed || !f.allowed || f.target!=target || f.invalidated) return false;
        if(!eligible(target,f.source) || ((LivingEntity)target).level()!=f.level
                || BreakRealm.attacker((LivingEntity)target,(DamageSource)f.source)!=f.player || ((DamageSource)f.source).getDirectEntity()!=f.direct
                || ((ServerPlayer)f.player).connection!=f.connection) { f.invalidated=true; return false; }
        return true;
    }
    private static <T> void restore(ThreadLocal<T> local,T previous) {
        if(previous==null) local.remove(); else local.set(previous);
    }
    public static final class Access implements AutoCloseable {
        final Access previous; final Frame frame; final Object target; final boolean allowed;
        boolean closed;
        private Access(Frame frame,Object target,boolean allowed) {
            previous=ACCESS.get();this.frame=frame;this.target=target;this.allowed=allowed;ACCESS.set(this);
        }
        @Override public void close() {
            if(closed || ACCESS.get()!=this) throw new IllegalStateException("Fumetsu access scope order");
            closed=true;restore(ACCESS,previous);
        }
    }
    public static Access read(Object target) {
        Frame f=HIT.get();return f==null?null:new Access(f,target,valid(f,target));
    }
    public static final class Writer implements AutoCloseable {
        final Writer previous; final Frame frame; final Object target; final float requested;
        final boolean allowed; boolean claimed,closed;
        private Writer(Object target,Object source,float requested) {
            previous=WRITER.get();frame=HIT.get();this.target=target;this.requested=requested;
            allowed=valid(frame,target) && frame.source==source && !frame.written
                    && Float.isFinite(requested) && requested<Float.MAX_VALUE
                    && (requested>0 || FumetsuTerminalShape.ready() && FumetsuTerminalBridge.beginFromFrame(frame,requested));
            WRITER.set(this);
        }
        @Override public void close() {
            if(closed || WRITER.get()!=this) throw new IllegalStateException("Fumetsu writer scope order");
            closed=true;restore(WRITER,previous);
        }
    }
    public static Writer nativeWrite(Object target,Object source,float requested) {
        return HIT.get()==null?null:new Writer(target,source,requested);
    }
    public static Access dataWrite(Object data,Object key,Object value) {
        Frame f=HIT.get();Writer w=WRITER.get();
        if(f==null) return null;
        boolean allow=f!=null && w!=null && w.frame==f && w.allowed && !w.claimed && !f.written
                && f.data==data && f.key==key && value instanceof Float v
                && Float.floatToRawIntBits(v)==Float.floatToRawIntBits(w.requested<=0?0f:w.requested) && valid(f,w.target);
        if(allow) { w.claimed=true;f.written=true; }
        // Every nested data write masks a read/previous-write permit, including unrelated keys.
        return new Access(f,f==null?null:f.target,allow);
    }
    public static boolean bypass(Object target) {
        Access a=ACCESS.get();Frame f=HIT.get();
        return a!=null && a.allowed && a.frame==f && a.target==target && valid(f,target);
    }
    /** Called only at the three fingerprinted Hyperlink Health callbacks, never at death/removal guards. */
    public static boolean healthProtection(Object target,boolean nativeValue) {
        return nativeValue && !bypass(target);
    }
    /** Keep Hyperlink's read callback and all following hooks; replace only its protected value. */
    public static float healthRead(Object target,float nativeValue) {
        if(!bypass(target)) return nativeValue;
        Frame f=HIT.get();
        if(f.data instanceof FumetsuDataAccess access) {
            Object value=access.foodhealing$fumetsuRawValue(f.key);
            if(value instanceof Float raw && Float.isFinite(raw) && raw>0) return raw;
        }
        return nativeValue;
    }
}
