package com.leva.foodhealing.compat.fantasyending;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import net.minecraftforge.fml.loading.FMLLoader;

/** Artifact identity only. No optional classes are resolved by this gate. */
public final class UomLoadGate {
    private static boolean initialized,supported,hyper;
    private UomLoadGate() { }
    public static synchronized void initialize(){
        if(initialized||FMLLoader.getLoadingModList()==null)return;
        initialized=true;
        if(!com.leva.foodhealing.compat.endinglibrary.TimeStopGate.supported())return;
        try {
            var matches=FMLLoader.getLoadingModList().getMods().stream().filter(m->m.getModId().equals("hyperdaimc")).toList();
            if(matches.isEmpty()){supported=true;return;}
            hyper=true;if(matches.size()!=1)return;
            var mod=matches.get(0);
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(mod.getOwningFile().getFile().getFilePath())));
            supported=acceptsHyper(mod.getVersion().toString(),hash);
        }catch(Exception unavailable){supported=false;}
    }
    public static boolean acceptsHyper(String version,String sha){
        // The R64 private dimension-selector variant; its native Health handlers are unchanged.
        return "1201.2.4".equals(version)&&"4305e362a26861ed456b0b8960eb3defde9751492df971905a161f855164cb1f".equals(sha);
    }
    public static boolean supported(){initialize();return supported;}
    public static boolean hyperPresent(){initialize();return hyper;}
}
