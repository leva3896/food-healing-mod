package com.leva.foodhealing.compat.fantasyending;

import java.util.*;
import org.objectweb.asm.tree.ClassNode;

/** Additional LOW gate; never relaxes the existing high-HP fingerprint gate. */
public final class UomLowHpShape {
    public static final String UOM="com/mega/uom/common/entity/boss/uom/UomWither";
    public static final String GOAL="com/mega/uom/common/entity/goals/TimeStopSkillGoal";
    private static final Set<String> UOM_HASHES=Set.of(
            "7b0aa3e48661ad9398a5da3bfec7f6b0465f3680220e361c1a88dcb3a653d2c8",
            "a79d4d570ca06f6c9249b781c8c9c1cf446b45dcdf578fc4993373cfd473119f",
            "4c7b9afb9dad09777344a22da80b84cbdd07ae8b82e0874aee6e786a8fcd8914");
    private static final Set<String> GOAL_HASHES=Set.of("b551b3361460b7264a5a6460c9b80d6264eba0c90a56bf2471f55039ab5158b6");
    private static volatile boolean uomReady,goalReady;
    private UomLowHpShape(){}
    public static boolean ready(){return UomBridgeShape.ready() && uomReady && goalReady;}
    public static String fingerprint(ClassNode n) {
        return UomBridgeShape.fingerprint(n,n.name.equals(GOAL)?List.of("timeStop"):
                List.of("m_5448_","getBestTarget","m_21224_","m_8024_","m_6075_","trulyKill","m_7380_","m_7378_"));
    }
    public static boolean accepts(ClassNode n) {
        if(n.name.equals(UOM))return UOM_HASHES.contains(fingerprint(n)) && field(n,"timeStopSkillGoal","L"+GOAL+";");
        return n.name.equals(GOAL) && GOAL_HASHES.contains(fingerprint(n)) && field(n,"attackTime","I");
    }
    private static boolean field(ClassNode n,String name,String desc) {
        return n.fields.stream().filter(f->f.name.equals(name)&&f.desc.equals(desc)&&(f.access&1)!=0).count()==1;
    }
    public static void observe(ClassNode n) {
        if(n.name.equals(UOM))uomReady=accepts(n);
        if(n.name.equals(GOAL))goalReady=accepts(n);
    }
}
