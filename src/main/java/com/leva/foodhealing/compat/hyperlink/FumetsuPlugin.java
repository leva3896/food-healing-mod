package com.leva.foodhealing.compat.hyperlink;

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
public final class FumetsuPlugin implements IMixinConfigPlugin {
    private Boolean supported;
    private final Set<String> oldPrepared=new java.util.HashSet<>(),oldApplied=new java.util.HashSet<>();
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
        if (supported == null) supported = exact("hyperdaimc", "1201.2.4", "4305e362a26861ed456b0b8960eb3defde9751492df971905a161f855164cb1f")
                || exact("hyperdaimc", "1201.2.4", "78ba875924b9d028ddfcdaaa9c40784b9d361058dac23e17611aaf45606ff600");
        if (mixin.endsWith(".FumetsuSkullContactMixin")) return supported && target.equals("com.sakurafuld.hyperdaimc.content.hyper.fumetsu.skull.FumetsuSkull");
        if(mixin.endsWith(".FumetsuVanillaWriterMixin")) return supported && target.equals("net.minecraft.world.entity.LivingEntity")
                && !new com.leva.foodhealing.compat.TrialMonolithMixinPlugin().shouldApplyMixin(target,"TrialBreakRealmWriteMixin");
        if(supported && mixin.endsWith(".FumetsuWrapperRootsMixin") && target.equals("com.sakurafuld.hyperdaimc.api.mixin.EntityLookupWrapper"))return true;
        if(supported && mixin.endsWith(".FumetsuManagerRootsMixin") && target.equals("net.minecraft.world.level.entity.PersistentEntitySectionManager"))return true;
        if(supported && mixin.contains(".hyperlink.terminal.") && FumetsuTerminalShape.targets(target.replace('.','/')))return true;
        return supported && ((target.equals(FumetsuAdapter.TARGET) && mixin.endsWith(".FumetsuHitMixin"))
            || (target.equals("net.minecraft.world.entity.LivingEntity") && mixin.endsWith(".FumetsuLivingMixin"))
            || (target.equals("net.minecraft.network.syncher.SynchedEntityData") && mixin.endsWith(".FumetsuDataMixin")));
    }
    private static boolean oldTarget(String n){return n.equals(FumetsuAdapter.TARGET.replace('.','/'))||n.equals("net/minecraft/world/entity/LivingEntity")||n.equals("net/minecraft/network/syncher/SynchedEntityData");}
    @Override public void preApply(String target,ClassNode node,String mixin,IMixinInfo info){
        if(oldTarget(node.name)&&oldPrepared.add(node.name))FumetsuShape.before(node);
        if(FumetsuTerminalShape.targets(node.name))FumetsuTerminalShape.before(node);
    }
    @Override public void postApply(String target,ClassNode node,String mixin,IMixinInfo info){
        if (mixin.endsWith(".FumetsuSkullContactMixin")) SkullCandidateSite.apply(node);
        FumetsuRegistrationShape.bindRoots(node,mixin);
        if(oldTarget(node.name)&&oldApplied.add(node.name))FumetsuShape.after(node);
        if(FumetsuTerminalShape.targets(node.name))FumetsuTerminalShape.after(node);
    }
    @Override public void onLoad(String name) { }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
}
