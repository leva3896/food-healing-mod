package com.leva.foodhealing.compat.fantasyending;

import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.List;
import java.util.Set;

public final class FantasyEndingMixinPlugin implements IMixinConfigPlugin {
    private Boolean pulseSupported;
    private static boolean verifiedPulseProvider() {
        var provider = FMLLoader.getLoadingModList().getMods().stream().filter(m -> m.getModId().equals("fantasy_ending")
                && m.getVersion().toString().equals("2.7.20")).findFirst();
        if (provider.isEmpty()) return false;
        try (var in = java.nio.file.Files.newInputStream(provider.get().getOwningFile().getFile().getFilePath())) {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) != -1;) digest.update(buffer,0,n);
            return java.util.HexFormat.of().formatHex(digest.digest()).equals("e32fd4ba2e48fcf2c84f71aa07155c63d6bfa2178bb840899307da0da5e5d141");
        } catch (Exception unavailable) { return false; }
    }

    @Override public boolean shouldApplyMixin(String target, String mixin) {
        boolean supported = FMLLoader.getLoadingModList().getMods().stream().anyMatch(m ->
                m.getModId().equals("fantasy_ending") && FantasyEndingVersions.supports(m.getVersion().toString()));
        if (mixin.endsWith(".UomFinalContactMixin") || mixin.endsWith(".UomPulseNumericMixin")) {
            if (pulseSupported == null) pulseSupported = verifiedPulseProvider();
            return pulseSupported;
        }
        boolean load=mixin.endsWith(".UomLoadMixin")||mixin.endsWith(".LivingUomLoadMixin")||mixin.endsWith(".UomLoadWriteMixin");
        if(load&&(!supported||!UomLoadGate.supported()))return false;
        if (supported && (load || mixin.endsWith(".UomNativeBridgeMixin") || mixin.endsWith(".UomNativeWriteMixin"))) {
            try {
                com.llamalad7.mixinextras.MixinExtrasBootstrap.init();
            } catch (LinkageError | RuntimeException unavailable) {
                org.apache.logging.log4j.LogManager.getLogger("foodhealing").warn(
                        "UOM native bridge disabled: existing MixinExtras provider unavailable", unavailable);
                return false;
            }
        }
        return supported;
    }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if(mixin.endsWith(".UomLoadMixin"))UomLoadShape.observeUom(node);
        if(mixin.endsWith(".LivingUomLoadMixin"))UomLoadShape.observeLivingBefore(node);
        if(mixin.endsWith(".UomNativeBridgeMixin") || mixin.endsWith(".UomLowHpGoalShapeMixin")) UomLowHpShape.observe(node);
        if (mixin.endsWith(".UomNativeBridgeMixin") || mixin.endsWith(".UomNativeWriteMixin")) {
            UomBridgeShape.observe(node);
            if (!UomBridgeShape.accepts(node))
                org.apache.logging.log4j.LogManager.getLogger("foodhealing").warn(
                        "UOM native bridge shape rejected: target={} fingerprint={}",
                        target, UomBridgeShape.fingerprint(node, target.endsWith("$UomEntityData")));
        }
    }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
        if(mixin.endsWith(".UomPulseNumericMixin")) UomPulseSite.apply(node);
        if(mixin.endsWith(".LivingUomLoadMixin"))UomLoadShape.observeLiving(node,UomLoadGate.hyperPresent());
    }
}
