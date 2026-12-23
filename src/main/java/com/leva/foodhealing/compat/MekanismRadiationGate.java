package com.leva.foodhealing.compat;

import com.leva.foodhealing.compat.flight.MekanismFlightGate;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.*;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Loader metadata and archive identity only; never links optional gameplay types. */
public final class MekanismRadiationGate {
    private MekanismRadiationGate() { }
    private static final class Identity {
        static final boolean EXACT = resolve();
        static boolean resolve() {
            var mod = FMLLoader.getLoadingModList().getMods().stream()
                    .filter(m -> m.getModId().equals("mekanism")).findFirst();
            if (mod.isEmpty() || !MekanismFlightGate.VERSION.equals(mod.get().getVersion().toString())) return false;
            try (var in = Files.newInputStream(mod.get().getOwningFile().getFile().getFilePath())) {
                var digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) != -1;) digest.update(buffer, 0, n);
                return MekanismFlightGate.SHA256.equals(HexFormat.of().withUpperCase().formatHex(digest.digest()));
            } catch (Exception unavailable) { return false; }
        }
    }
    public static boolean exact() { return Identity.EXACT; }

    public static void verifyShape(ClassNode node) {
        var methods = node.methods.stream().filter(m -> m.name.equals("update")
                && m.desc.equals("(Lnet/minecraft/world/entity/LivingEntity;)V")).toList();
        if (methods.size() != 1) throw new IllegalStateException("Unsupported Mekanism radiation update descriptor");
        int damage = 0, exhaustion = 0, severity = 0;
        for (var instruction : methods.get(0).instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (call.owner.equals("net/minecraft/world/entity/LivingEntity")
                    && (call.name.equals("m_6469_") || call.name.equals("hurt"))
                    && call.desc.equals("(Lnet/minecraft/world/damagesource/DamageSource;F)Z")) damage++;
            if (call.owner.equals("net/minecraft/world/food/FoodData")
                    && (call.name.equals("m_38703_") || call.name.equals("addExhaustion"))
                    && call.desc.equals("(F)V")) exhaustion++;
            if (call.owner.equals("mekanism/common/lib/radiation/RadiationManager$RadiationScale")
                    && call.name.equals("getScaledDoseSeverity") && call.desc.equals("(D)D")) severity++;
        }
        if (damage != 2 || exhaustion != 1 || severity != 1)
            throw new IllegalStateException("Unsupported loaded Mekanism radiation side-effect shape");
    }
}
