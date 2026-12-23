package com.leva.foodhealing.compat.endinglibrary;

import com.mega.endinglib.util.time.TimeStopEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;

/** A loaded source can prove its retirement, never ownership or permission.
 * Only the existing exact native decrement/END callbacks supply that proof.
 * The faulted authority generation remains denied until retirement and global
 * quiescence; a replacement generation still requires a NEW InitialStart.
 */
final class ResumeQuarantine {
    final AuthorityContext context;
    final TerminalWitness retired;
    final TerminalWitness witness = new TerminalWitness();
    final LivingEntity source;
    final ServerLevel level;
    final TerminalWitness.Identity identity;
    int remaining;
    boolean ended, invalid;

    private ResumeQuarantine(EntryDeserialize.Frame f) {
        context=f.context(); retired=context.engine; source=f.entity(); level=f.level();
        identity=TerminalWitnessBridge.identity(source); remaining=f.value();
        witness.bind(identity);
    }

    static void loaded(EntryDeserialize.Frame f, boolean identity, int post) {
        var c=f.context();
        if (c.quarantine!=null || !identity || f.kind()!=EntryDeserialize.Kind.POSITIVE
                || f.pre()!=0 || post!=f.value() || post<1 || post>180 || !f.inertBefore()
                || !f.entity().getClass().getName().equals("com.mega.uom.common.entity.boss.uom.UomWither")
                || !Ownership.UOM.equals(Ownership.type(f.entity())) || !faultOnly(c.engine)
                || !c.grants.isEmpty() || !c.engine.bindings.isEmpty() || !idle(c)
                || c.states.values().stream().anyMatch(s->!s.origins.isEmpty())) return;
        c.quarantine=new ResumeQuarantine(f);
    }

    static boolean faultOnly(TerminalWitness e) {
        return e.terminalFault && e.faultEvents==1
                && e.reason.equals("deserialize-provenance-loss:POSITIVE");
    }
    static boolean idle(AuthorityContext c) {
        return !c.closed && c.server.isSameThread() && c.calls.isEmpty()
                && c.initialFrame==null && c.deserializing.isEmpty()
                && c.engine.frames.isEmpty() && c.engine.witnesses.isEmpty() && c.engine.stack.isEmpty();
    }
    boolean same() {
        return !invalid && context.quarantine==this && context.engine==retired && faultOnly(retired)
                && !context.closed && context.server.isSameThread() && source.level()==level
                && AuthorityContext.of(level)==context && source.getServer()==context.server
                && level.getEntity(source.getUUID())==source && source.isAlive() && !source.isRemoved()
                && TerminalWitness.same(identity,TerminalWitnessBridge.identity(source));
    }
    // Scan identities directly: a UUID-keyed map would hide duplicate live sources.
    boolean exclusive(boolean quiet) {
        boolean seenLevel=false;
        for (var l:context.server.getAllLevels()) {
            if(l==level)seenLevel=true;
            if(quiet && Ownership.stopped(l))return false;
            for(Entity e:l.getAllEntities()) if(e instanceof LivingEntity x) {
                if(x!=source && x.getUUID().equals(identity.uuid()))return false;
                if(TimeStopEntityData.getTimeStopCount(x)>0 && (quiet || x!=source))return false;
            }
        }
        return seenLevel;
    }
    void fail(String why) { if(!invalid)witness.fault("quarantine:"+why); invalid=true; }
    static ResumeQuarantine of(LivingEntity e) {
        if(!(e.level() instanceof ServerLevel l))return null;
        var q=AuthorityContext.of(l).quarantine;
        return q!=null && q.source==e ? q:null;
    }
    static void mutation(LivingEntity e,int old,int value) {
        if(!(e.level() instanceof ServerLevel l))return;
        var q=AuthorityContext.of(l).quarantine;
        if(q==null || old==value)return;
        var f=q.witness.frames.get(e);
        if(e!=q.source || f==null || !f.setter || value!=old-1)q.fail("unobserved-count-mutation");
    }
    static void use(boolean enable,LivingEntity e) {
        if(!(e.level() instanceof ServerLevel l))return;
        var q=AuthorityContext.of(l).quarantine;
        if(q!=null && (enable || e!=q.source || !q.witness.pending(e)))q.fail("unobserved-use");
    }
    static void lifecycle(Entity e) {
        if(e.level() instanceof ServerLevel l) {
            var q=AuthorityContext.of(l).quarantine;
            if(q!=null && (e==q.source || e instanceof LivingEntity x && TimeStopEntityData.getTimeStopCount(x)>0))q.fail("source-left");
        }
    }
    void enter() {
        // The native living tick also calls this observer at count zero. No second END is minted.
        if(ended && same() && remaining==0 && TimeStopEntityData.getTimeStopCount(source)==0)return;
        // Capability load restores the count, not TimeStopUtils' global/dimension state.
        // This witness proves only the exact native decrement + END, even while inactive.
        // It never revives the loaded source or grants permission from its positive count.
        if(!same() || ended || !exclusive(false) || Ownership.global()!=Ownership.stopped(level)
                || TimeStopEntityData.getTimeStopCount(source)!=remaining || !idle(context)) {
            fail("entry-identity-state"); return;
        }
        witness.enter(identity,true,false,0);
    }
    void exit() {
        var f=witness.frames.get(source); if(f==null)return;
        boolean valid=same() && exclusive(false) && TimeStopEntityData.getTimeStopCount(source)==remaining-1;
        boolean terminal=valid && remaining==1 && !Ownership.global() && !Ownership.stopped(level)
                && context.calls.isEmpty() && exclusive(true);
        if(!valid)fail("exit-identity-state");
        ended=witness.exit(f,TerminalWitnessBridge.identity(source),terminal);
        if(!witness.terminalFault && valid)remaining--;
    }
    static void serverEnd(AuthorityContext c) {
        if(!c.server.isSameThread())return;
        var q=c.quarantine;if(q==null)return;
        q.witness.serverEnd();
        if(!q.same() || q.witness.terminalFault || !q.exclusive(false)) {q.fail("server-end-invalid");return;}
        if(!q.ended)return;
        if(q.remaining!=0 || q.witness.committed!=1 || q.witness.created!=1 || q.witness.consumed!=1
                || Ownership.global() || !q.exclusive(true) || !idle(c)
                || TimeStopEntityData.getTimeStopCount(q.source)!=0 || !c.grants.isEmpty()) {
            q.fail("retirement-not-quiet");return;
        }
        // Revoke old object identities BEFORE replacing authority. The old fault is never cleared.
        for(var s:new ArrayList<>(c.sessions.values()))SessionRegistry.revoke(s.player,"native-resume-retirement");
        if(!c.sessions.isEmpty() || !c.grants.isEmpty()) {q.fail("session-retirement");return;}
        c.retiredFault=java.util.Map.copyOf(q.retired.snapshot());
        c.states.clear();c.engine=new TerminalWitness();c.generation++;c.nextEpoch++;
        c.quarantine=null;
        for(var l:c.server.getAllLevels())Ownership.reconcile(l);
    }
}
