package com.leva.foodhealing.compat.turrets;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.*;

public final class TurretMixinPlugin implements IMixinConfigPlugin {
    private static Boolean supported;
    private static boolean artifact(String id,String version,String sha){
        var mod=FMLLoader.getLoadingModList().getMods().stream().filter(m->m.getModId().equals(id)).findFirst();
        if(mod.isEmpty()||!version.equals(mod.get().getVersion().toString()))return false;
        try(var in=Files.newInputStream(mod.get().getOwningFile().getFile().getFilePath())){
            var md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)md.update(b,0,n);
            return sha.equals(HexFormat.of().formatHex(md.digest()));
        }catch(Exception e){return false;}
    }
    public static boolean matchedPair(){
        if(supported==null)supported=artifact("tacz_turrets","4.2.0","64abbdf50637b6af4b45e44dbc9007f87a9c18b446f670341cc63399da2ab085")
            &&artifact("tacz","1.1.8","34fd14c5b88b09f95b4f6759939370710d73352a6c910b3067e6f2c281043fef")
            || (artifact("tacz_turrets","4.3.0","642a307c35a2e51fb496c5ab4d10edc0275e7df6c4b37fa5a5ed8359f24473a8")
                || artifact("tacz_turrets","4.4.1","3fd688c9d8c65cf67c479403381d1c1f367e8aab2d390ba745bdfa9c6b36e147"))
            && com.leva.foodhealing.compat.Tacz120Shape.artifact();
        return supported;
    }
    public boolean shouldApplyMixin(String t,String m){
        // 1.2.0's guarded Boolean supplier is bound by TaczScript120Mixin.
        return matchedPair() && !(m.endsWith("TurretBulletSpawnMixin") && com.leva.foodhealing.compat.Tacz120Shape.artifact());
    }
    public void preApply(String t,ClassNode n,String m,IMixinInfo i){TurretShape.before(n,m);}
    public void postApply(String t,ClassNode n,String m,IMixinInfo i){TurretShape.after(n,m);}
    public void onLoad(String s){} public String getRefMapperConfig(){return null;}
    public void acceptTargets(Set<String>a,Set<String>b){} public List<String> getMixins(){return null;}
}
