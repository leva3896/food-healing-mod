package com.leva.foodhealing.compat.draconicevolution;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Loader-only gate; no Draconic Evolution class resolves on absent/unsupported installations. */
public final class ChaosGuardianPlugin implements IMixinConfigPlugin {
    private Boolean supported;
    private static boolean exact(String id, String version, String hash) {
        var mods = FMLLoader.getLoadingModList().getMods().stream().filter(m -> m.getModId().equals(id)).toList();
        if (mods.size() != 1 || !mods.get(0).getVersion().toString().equals(version)) return false;
        try (var input = Files.newInputStream(mods.get(0).getOwningFile().getFile().getFilePath())) {
            var digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            for (int n; (n = input.read(buffer)) != -1;) digest.update(buffer, 0, n);
            return HexFormat.of().formatHex(digest.digest()).equals(hash);
        } catch (Exception unavailable) { return false; }
    }
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (FMLLoader.getLoadingModList() == null) return false;
        if (supported == null) supported = exact("draconicevolution", "3.1.2.621", "06ae009929799d7f912adcf83498b83328395bd53c90e4e03eb07d710b40441a")
                && exact("brandonscore", "3.2.1.302", "79eb172fea57b1fa6424fda1c773aefb13c4e11277b810bb4c7577ed8c5f8ca6")
                && exact("codechickenlib", "4.4.0.516", "9037fc4bc73e4cec717501fc362f660f46c2a1ac34674da2106b4605b3e4d8db");
        if (target.equals("com.brandon3055.draconicevolution.entity.guardian.GuardianProjectileEntity"))
            return supported && mixin.endsWith(".GuardianProjectileMixin");
        if (target.endsWith(".control.LaserBeamPhase")) return supported && mixin.endsWith(".ChargedLaserMixin");
        return supported && target.equals("com.brandon3055.draconicevolution.entity.guardian.DraconicGuardianEntity")
                && mixin.equals("com.leva.foodhealing.mixin.draconicevolution.ChaosGuardianCapMixin");
    }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { if (mixin.endsWith(".ChaosGuardianCapMixin")) ChaosGuardianShape.before(node); }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { if (mixin.endsWith(".ChargedLaserMixin")) ChargedLaserSite.apply(node); else if (mixin.endsWith(".ChaosGuardianCapMixin")) ChaosGuardianShape.after(node); }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
}
