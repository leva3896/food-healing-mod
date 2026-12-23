package com.leva.foodhealing.combat;

import com.leva.foodhealing.SkillTuning;
import com.leva.foodhealing.Supremacy;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.lang.ref.WeakReference;
import java.util.function.Consumer;

/** Pure timing changes at the final native duration, after attachments and heat. */
public final class WeaponPace {
    private WeaponPace() {}
    public static long millis(long base,Entity user) {
        return Supremacy.active(user) ? Supremacy.millis(base) : base;
    }
    public static double seconds(double base,Entity user) {
        return base>0 && Supremacy.active(user) ? base*SkillTuning.ATTACK_DURATION : base;
    }
    public static float seconds(float base,Entity user) {
        return (float)seconds((double)base,user);
    }

    public static long remaining(long nativeDelay,long elapsed,Entity shooter) {
        if (nativeDelay<=0 || elapsed<0 || !Supremacy.active(shooter)) return nativeDelay;
        return burst(nativeDelay,elapsed);
    }
    // The audited burst branch subtracts elapsed time and its own 5 ms grace.
    // Move the deadline, preserving both grace and the "no gun" sentinel.
    public static long burst(long remaining,long elapsed) {
        if (remaining<=0 || elapsed<0 || elapsed>Long.MAX_VALUE-5-remaining) return remaining;
        return Math.max(0,Supremacy.millis(remaining+elapsed+5)-elapsed-5);
    }

    /** SlashBlade's motion clock is distinct from its held-charge and world clocks.
     * Track the weapon's own last-action identity so toggles never rewind a hit. */
    public interface Owner {
        BladeClock foodhealing$comboClock();
    }

    public static final class BladeClock {
        private WeakReference<Object> state = new WeakReference<>(null);
        private long start, raw, extra, skipped=-1, replay=-1, delivered=-1;
        private int residue;
        private boolean replaying;
        public long time(Object blade,long action,long now,boolean paid) {
            if (now<0 || now>Integer.MAX_VALUE) return now;
            if (state.get()!=blade || start!=action || now<raw) {
                state=new WeakReference<>(blade);
                start=action;
                raw=extra=residue=0;
                skipped=replay=delivered=-1;
            }
            if (replaying && replay>=0) return replay;
            if (raw==now) return now+extra;
            long dt=now-raw;
            raw=now;
            long steps=paid ? dt*(SkillTuning.ATTACK_FAST-SkillTuning.ATTACK_NORMAL) : 0;
            long bonus=(steps+residue)/SkillTuning.ATTACK_NORMAL;
            residue=(int)((steps+residue)%SkillTuning.ATTACK_NORMAL);
            extra+=bonus;
            skipped=dt==1 && bonus==1 ? now+extra-1 : -1;
            return now+extra;
        }
        public void deliver(LivingEntity actor,long elapsed,Consumer<LivingEntity> event) {
            if (!replaying && skipped>=0 && elapsed==skipped+1 && delivered!=elapsed) {
                delivered=elapsed;
                var old=state;
                long epoch=start;
                replay=skipped;
                replaying=true;
                try { event.accept(actor); }
                finally { replaying=false; replay=-1; }
                if (state!=old || start!=epoch || !actor.isAlive()) return;
            }
            event.accept(actor);
        }
    }

    public static long combo(long raw, Object blade, long start, LivingEntity actor) {
        if (actor instanceof Player && actor instanceof Owner user)
            return user.foodhealing$comboClock().time(blade,start,raw,Supremacy.active(actor));
        return raw;
    }
}
