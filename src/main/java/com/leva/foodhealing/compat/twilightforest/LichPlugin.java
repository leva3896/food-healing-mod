package com.leva.foodhealing.compat.twilightforest;

import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Loader-only gate; no Twilight Forest class resolves on absent/unsupported installations. */
public final class LichPlugin implements IMixinConfigPlugin {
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
        if (supported == null) supported = exact("twilightforest", "4.3.2508", "0bdc89263616d1b35c32ef82c5e9c14cbd20368e2fe8b468c72a28320be7a778");
        if (target.equals("twilightforest.entity.projectile.LichBomb"))
            return supported && mixin.endsWith(".LichBombMarker");
        if (target.equals("twilightforest.entity.projectile.LichBolt"))
            return supported && mixin.equals("com.leva.foodhealing.mixin.twilightforest.LichBoltContactMixin");
        return supported && target.equals("twilightforest.entity.boss.Lich")
                && mixin.equals("com.leva.foodhealing.mixin.twilightforest.LichShieldMixin");
    }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { if (target.equals("twilightforest.entity.boss.Lich")) LichShape.before(node); }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { if (target.equals("twilightforest.entity.boss.Lich")) LichShape.after(node); }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
}
