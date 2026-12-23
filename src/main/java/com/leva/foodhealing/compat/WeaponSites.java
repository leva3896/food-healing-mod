package com.leva.foodhealing.compat;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.*;
import java.util.*;
import static org.objectweb.asm.Opcodes.*;

/** Actor-aware final duration hooks. No replacement of a shot, damage callback,
 * cooldown reset, ammo decision, gun heat, charge stage, animation asset or reload. */
final class WeaponSites {
    private static final String PACE="com/leva/foodhealing/combat/WeaponPace";
    private static final String VIEW="com/leva/foodhealing/client/AttackPlayback";
    private static final String ACTOR="Lnet/minecraft/world/entity/Entity;";
    private static final String LIVING="Lnet/minecraft/world/entity/LivingEntity;";
    private static final String ANIM="dev/kosmx/playerAnim/api/layered/IAnimation";
    private WeaponSites() {}

    private static boolean present(String name) {
        return FMLLoader.getLoadingModList().getMods().stream().anyMatch(m -> name.equals(m.getModId()));
    }
    static boolean enabled(String mixin) {
        if (mixin.endsWith("NeutronImpact"))
            return FMLLoader.getLoadingModList().getMods().stream().anyMatch(m ->
                    "avaritia".equals(m.getModId()) && "1.3.9.8".equals(m.getVersion().toString()));
        if (mixin.endsWith("MoonwormImpact"))
            return FMLLoader.getLoadingModList().getMods().stream().anyMatch(m ->
                    "twilightforest".equals(m.getModId()) && "4.3.2508".equals(m.getVersion().toString()));
        if (mixin.contains("Blade")) {
            if (mixin.endsWith("BladeRender") && !present("playeranimator")) return false;
            return FMLLoader.getLoadingModList().getMods().stream().anyMatch(m ->
                    "slashblade".equals(m.getModId()) && "1.9.65".equals(m.getVersion().toString()));
        }
        if (mixin.endsWith("GunThird") && !present("playeranimator")) return false;
        return FMLLoader.getLoadingModList().getMods().stream().anyMatch(m -> "tacz".equals(m.getModId())
                && (m.getVersion().toString().equals(TaczAmmoCompatibility.RELEASE_118_VERSION)
                    || m.getVersion().toString().equals(TaczAmmoCompatibility.HOTFIX_120_VERSION) && Tacz120Shape.artifact()));
    }

    private static AbstractInsnNode nextOp(AbstractInsnNode n) {
        do n=n.getNext(); while (n!=null && n.getOpcode()<0);
        return n;
    }
    private static AbstractInsnNode priorOp(AbstractInsnNode n) {
        do n=n.getPrevious(); while (n!=null && n.getOpcode()<0);
        return n;
    }
    private static MethodInsnNode call(String owner,String name,String desc) {
        return new MethodInsnNode(INVOKESTATIC,owner,name,desc,false);
    }
    private static boolean actor(ClassNode node,InsnList out,String field) {
        if (field==null) { out.add(new VarInsnNode(ALOAD,1));return true; }
        for (var f:node.fields) if(f.name.equals(field) && (f.desc.equals(LIVING)
                || f.desc.equals("Lnet/minecraft/client/player/LocalPlayer;"))) {
            out.add(new VarInsnNode(ALOAD,0));
            out.add(new FieldInsnNode(GETFIELD,node.name,f.name,f.desc));
            return true;
        }
        return false;
    }
    private static void timed(ClassNode n,MethodNode method,AbstractInsnNode x,String type,String field,boolean before) {
        InsnList hook=new InsnList();
        if (!actor(n,hook,field)) return;
        hook.add(call(PACE,type.equals("J")?"millis":"seconds","("+type+ACTOR+")"+type));
        if(before)method.instructions.insertBefore(x,hook);else method.instructions.insert(x,hook);
        method.maxStack+=2;
    }
    private static void render(MethodNode method,AbstractInsnNode x,int slot,String api) {
        var add=new InsnList();
        add.add(new VarInsnNode(ALOAD,slot));
        add.add(call(VIEW,api,"(Ljava/lang/Object;"+ACTOR+")Ljava/lang/Object;"));
        add.add(new TypeInsnNode(CHECKCAST,ANIM));
        method.instructions.insert(x,add);
        method.maxStack+=2;
    }
    static void apply(ClassNode n) {
        String name=n.name.substring(n.name.lastIndexOf('/')+1);
        for(var m:n.methods) {
            var ops=m.instructions.toArray();
            boolean instance=(m.access & ACC_STATIC)==0;
            for (var x:ops) {
                if (x.getOpcode()==LRETURN && instance) {
                    if (name.equals("GunData") && m.name.equals("getShootInterval")
                            && m.desc.equals("("+LIVING+"Lcom/tacz/guns/api/item/gun/FireMode;Lnet/minecraft/world/item/ItemStack;)J"))
                        timed(n,m,x,"J",null,true);
                    if (name.equals("ISlashBladeState") && m.name.equals("getElapsedTime") && m.desc.equals("("+LIVING+")J")) {
                        var out=new InsnList();
                        out.add(new VarInsnNode(ALOAD,0));
                        out.add(new VarInsnNode(ALOAD,0));
                        out.add(new MethodInsnNode(INVOKEINTERFACE,n.name,"getLastActionTime","()J",true));
                        out.add(new VarInsnNode(ALOAD,1));
                        out.add(call(PACE,"combo","(JLjava/lang/Object;J"+LIVING+")J"));
                        m.instructions.insertBefore(x,out);
                        m.maxStack+=5;
                    }
                }
                if (name.equals("LivingEntityMelee") && instance && m.name.equals("getTotalCooldownTime")
                        && m.desc.endsWith(";F)J") && x.getOpcode()==FADD)
                    timed(n,m,x,"F","shooter",false);
                if (!(x instanceof MethodInsnNode invoke)) continue;
                if (name.equals("LivingEntityShoot") && instance && m.name.equals("getShootCoolDown") && m.desc.equals("(J)J")
                        && invoke.owner.equals("java/lang/Long") && invoke.name.equals("longValue") && invoke.desc.equals("()J")
                        && nextOp(invoke)!=null && nextOp(invoke).getOpcode()==LRETURN) {
                    // Only the burst lambda captures one elapsed long as its entire environment.
                    var v=priorOp(invoke); int left=9;
                    while (left-->0 && v!=null && v.getOpcode()!=INVOKEDYNAMIC) v=priorOp(v);
                    if (!(v instanceof InvokeDynamicInsnNode dynamic)
                            || !dynamic.desc.equals("(J)Ljava/util/function/Function;")
                            || !(priorOp(v) instanceof VarInsnNode time) || time.getOpcode()!=LLOAD) continue;
                    var out=new InsnList();
                    out.add(new VarInsnNode(LLOAD,time.var));
                    if (!actor(n,out,"shooter")) continue;
                    out.add(call(PACE,"remaining","(JJ"+ACTOR+")J"));
                    m.instructions.insert(x,out);m.maxStack+=4;
                }
                if (invoke.owner.endsWith("/GunData") && invoke.name.equals("getBurstShootInterval")
                        && invoke.desc.equals("()J") && instance) {
                    if (name.equals("LocalPlayerShoot") && m.name.equals("doShoot")) timed(n,m,x,"J","player",false);
                    if (name.equals("ModernKineticGunScriptAPI") && m.name.equals("shootOnce")) timed(n,m,x,"J","shooter",false);
                }
                if (invoke.owner.endsWith("/BurstData") && invoke.name.equals("getMinInterval")
                        && invoke.desc.equals("()D") && instance) {
                    if (name.equals("LocalPlayerShoot") && m.name.equals("getCoolDown")) timed(n,m,x,"D","player",false);
                    if (name.equals("ModernKineticGunScriptAPI") && m.name.equals("getShootInterval")) timed(n,m,x,"D","shooter",false);
                    if (name.equals("GunAnimationStateContext") && m.name.startsWith("lambda$getShootInterval")
                            && m.desc.startsWith("("+ACTOR)) timed(n,m,x,"D",null,false);
                }
                if (name.equals("LivingEntityMelee") && instance && (m.name.equals("melee") || m.name.startsWith("lambda$melee$"))
                        && invoke.owner.endsWith("MeleeData") && invoke.name.equals("getPrepTime") && invoke.desc.equals("()F"))
                    timed(n,m,x,"F","shooter",false);
                if (name.equals("AnimationController") && instance && m.name.equals("run")
                        && m.desc.startsWith("(ILjava/lang/String;") && invoke.name.equals("<init>")
                        && invoke.owner.endsWith("/ObjectAnimationRunner") && nextOp(x) instanceof VarInsnNode store && store.getOpcode()==ASTORE) {
                    var out=new InsnList();out.add(new InsnNode(DUP));out.add(new VarInsnNode(ALOAD,2));
                    out.add(call(VIEW,"start","(Ljava/lang/Object;Ljava/lang/String;)V"));
                    m.instructions.insert(x,out);m.maxStack+=3;
                }
                if (name.equals("AnimationManager") && !instance && m.name.equals("playOnceAnimation")
                        && m.desc.endsWith(";Ljava/lang/String;)V") && invoke.owner.equals("java/util/Optional")
                        && invoke.name.equals("ifPresent")) {
                    var out=new InsnList();out.add(new VarInsnNode(ALOAD,3));
                    out.add(call(VIEW,"once","(Ljava/util/function/Consumer;Ljava/lang/String;)Ljava/util/function/Consumer;"));
                    m.instructions.insertBefore(x,out);m.maxStack+=2;
                }
                if (name.equals("AnimationManager") && !instance && m.name.startsWith("lambda$playOnceAnimation")
                        && m.desc.startsWith("(Lnet/minecraft/client/player/AbstractClientPlayer;")
                        && invoke.name.equals("<init>") && invoke.owner.endsWith("/KeyframeAnimationPlayer"))
                    render(m,x,0,"gun");
                if (name.equals("PlayerAnimationOverrider") && instance && m.name.equals("onBladeAnimationStart")
                        && invoke.name.equals("getClone") && invoke.owner.endsWith("/VmdAnimation")
                        && x.getNext() instanceof MethodInsnNode following && following.name.equals("addAnimLayer")
                        && Arrays.stream(ops).anyMatch(op -> op instanceof VarInsnNode slot && slot.getOpcode()==ASTORE && slot.var==2))
                    render(m,x,2,"animate");
            }
        }
    }
}
