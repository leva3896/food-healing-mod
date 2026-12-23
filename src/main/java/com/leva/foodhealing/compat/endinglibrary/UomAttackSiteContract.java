package com.leva.foodhealing.compat.endinglibrary;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import java.util.*;

/** Only the reviewed EL attack decision; no optional entity classes load here. */
public final class UomAttackSiteContract implements Opcodes {
    public static final String TARGET="com/mega/endinglib/common/eventhandler/CommonEventHandler$TimeStopEvents";
    public static final String EVENT="net/minecraftforge/event/entity/player/AttackEntityEvent";
    private static final String TIME="com/mega/endinglib/util/time/TimeStopUtils";
    private static volatile boolean ready;
    private UomAttackSiteContract() { }
    public static boolean ready(){return ready;}
    public static boolean profile(String mc,String forge){return "1.20.1".equals(mc)&&"47.4.20".equals(forge);}
    public static boolean supported(){
        var v=FMLLoader.versionInfo();
        return v!=null&&profile(v.mcVersion(),v.forgeVersion())&&TimeStopGate.supported();
    }
    public static void observe(ClassNode node){ready=accepts(node);}
    public static boolean accepts(ClassNode node){
        if(!TARGET.equals(node.name))return false;
        var matches=node.methods.stream().filter(m->m.name.equals("attack")).toList();
        if(matches.size()!=1)return false;
        MethodNode m=matches.get(0);
        if(m.access!=(ACC_PUBLIC|ACC_STATIC)||!m.desc.equals("(L"+EVENT+";)V")||!m.tryCatchBlocks.isEmpty())return false;
        List<AnnotationNode> annotations=new ArrayList<>();
        if(m.visibleAnnotations!=null)annotations.addAll(m.visibleAnnotations);
        if(m.invisibleAnnotations!=null)annotations.addAll(m.invisibleAnnotations);
        if(annotations.size()!=1)return false;
        var annotation=annotations.get(0);
        if(!annotation.desc.equals("Lnet/minecraftforge/eventbus/api/SubscribeEvent;")||annotation.values==null
                ||annotation.values.size()!=2||!annotation.values.get(0).equals("priority")
                ||!(annotation.values.get(1) instanceof String[] priority)||priority.length!=2
                ||!priority[0].equals("Lnet/minecraftforge/eventbus/api/EventPriority;")||!priority[1].equals("LOWEST"))return false;
        var a=new ArrayList<AbstractInsnNode>();
        for(var n:m.instructions)if(n.getOpcode()>=0)a.add(n);
        int[] ops={ALOAD,INVOKEVIRTUAL,INVOKEVIRTUAL,ASTORE,GETSTATIC,IFEQ,ALOAD,INVOKEVIRTUAL,INVOKESTATIC,IFNE,ALOAD,INVOKESTATIC,IFEQ,ALOAD,ICONST_1,INVOKEVIRTUAL,RETURN};
        if(a.size()!=ops.length)return false;
        for(int i=0;i<ops.length;i++)if(a.get(i).getOpcode()!=ops[i])return false;
        for(int i:new int[]{0,6,13})if(((VarInsnNode)a.get(i)).var!=0)return false;
        for(int i:new int[]{3,10})if(((VarInsnNode)a.get(i)).var!=1)return false;
        if(!call(a.get(1),EVENT,"getEntity","()Lnet/minecraft/world/entity/player/Player;")
                ||!call(a.get(7),EVENT,"getEntity","()Lnet/minecraft/world/entity/player/Player;"))return false;
        var level=(MethodInsnNode)a.get(2);
        if(!call(level,"net/minecraft/world/entity/player/Player",level.name,"()Lnet/minecraft/world/level/Level;")
                ||!(level.name.equals("m_9236_")||level.name.equals("level")))return false;
        var global=(FieldInsnNode)a.get(4);
        if(!global.owner.equals(TIME)||!global.name.equals("isTimeStop")||!global.desc.equals("Z"))return false;
        if(!call(a.get(8),TIME,"canMove","(Lnet/minecraft/world/entity/Entity;)Z")
                ||!call(a.get(11),TIME,"andSameDimension","(Lnet/minecraft/world/level/Level;)Z")
                ||!call(a.get(15),EVENT,"setCanceled","(Z)V"))return false;
        for(int i:new int[]{5,9,12}){
            AbstractInsnNode next=((JumpInsnNode)a.get(i)).label;
            while(next!=null&&next.getOpcode()<0)next=next.getNext();
            if(next!=a.get(16))return false;
        }
        return true;
    }
    private static boolean call(AbstractInsnNode n,String owner,String name,String desc){
        return n instanceof MethodInsnNode c&&!c.itf&&c.owner.equals(owner)&&c.name.equals(name)&&c.desc.equals(desc);
    }
}
